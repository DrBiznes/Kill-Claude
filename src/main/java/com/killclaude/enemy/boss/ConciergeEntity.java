package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.FloorMarks;
import com.killclaude.rooms.hook.WeightTarget;
import com.killclaude.sound.KcSounds;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The Concierge, The Ice Hotel's boss (docs/layers/cold_storage/README.md §4b): a tall brass bell on a luggage trolley, very polite, with a
 * gray steel hood bolted over it. The hood takes everything but a chandelier: one on its head sticks it for 6 s.
 *
 * <ul>
 *   <li>Round 1, the lobby: it rolls after whoever it is serving, and under whatever hangs in between.</li>
 *   <li>Round 2, the cellar: it stops at the rim. Only a rush takes it under, and there it stands for a moment.</li>
 *   <li>Round 3, the ice cave: it slides past where it wants to stop.</li>
 * </ul>
 */
public class ConciergeEntity extends BossEntity implements FloorMarks, WeightTarget {
    public static final double HP_PER_ROUND = 135;

    private static final int STUN_TICKS = 120, ROUND_PAUSE = 50;
    private static final double ROLL = 0.17, RUSH = 0.85, FALL = 0.8, RING_SPEED = 0.42, RING_REACH = 15, SPREAD = 3;
    /** How far from a chandelier's middle it stops from round 2 on. */
    private static final double RIM = 4.4;
    private static final float SERVICE_DAMAGE = 2.4f, EXPRESS_DAMAGE = 4;
    private static final DustParticleOptions RING = new DustParticleOptions(new Vector3f(1f, 0.62f, 0.12f), 1.6f);

    enum Attack {
        LUGGAGE("luggage", 16), SERVICE("service", 20), EXPRESS("express", 20);

        final String anim;
        final int telegraph;

        Attack(String anim, int telegraph) {
            this.anim = anim;
            this.telegraph = telegraph;
        }
    }

    /** What it needs to know of the hotel, in world coordinates. */
    public interface Arena {
        /** The middle of the floor a round is fought on, at foot height. */
        Vec3 centre(int round);

        /** How far it may go from there along x and z. */
        double halfX();

        double halfZ();

        /** Whether it fits there: no pillar, no tower. */
        boolean isFree(Vec3 at);

        /** What hangs over this round's floor now: the middle of each, at any height. */
        List<Vec3> hanging();

        /** The floor of the round before goes, and the lamps of this one come down. */
        void begin(int round);
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(ConciergeEntity.class, EntityDataSerializers.BYTE);

    private @Nullable Arena arena;
    private int attackIn = 50;
    private int restFor;
    private int actions;
    private Vec3 slide = Vec3.ZERO;
    private Vec3 rushTo = Vec3.ZERO;
    private final Set<UUID> struck = new HashSet<>();
    /** A ring of sound on its way out: where from, and for how many ticks already. */
    private Vec3 ringFrom = Vec3.ZERO;
    private int ringAge = -1;

    public ConciergeEntity(EntityType<? extends ConciergeEntity> type, Level level) {
        super(type, level);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
    }

    /** Without a hotel round it, in the lab, it fights where it stands. */
    private Arena arena() {
        if (arena == null) {
            Vec3 here = new Vec3(getX(), floorBelow(), getZ());
            arena = new Arena() {
                @Override
                public Vec3 centre(int round) {
                    return here;
                }

                @Override
                public double halfX() {
                    return 12;
                }

                @Override
                public double halfZ() {
                    return 12;
                }

                @Override
                public boolean isFree(Vec3 at) {
                    return true;
                }

                @Override
                public List<Vec3> hanging() {
                    return List.of();
                }

                @Override
                public void begin(int round) {}
            };
        }
        return arena;
    }

    // ---- Rounds ---------------------------------------------------------------------------------------

    @Override
    protected void startRound(int round) {
        actions = 0;
        ringAge = -1;
        slide = Vec3.ZERO;
        arena().begin(round);
        next(ROUND_PAUSE);
    }

    @Override
    public void forceDown() {
        if (isDown() || isFreed() || getEnemyState() == EnemyState.BREAKING) return;
        slide = Vec3.ZERO;
        enter(EnemyState.STUNNED);
    }

    @Override
    public void onWeight(Vec3 at, @Nullable ServerPlayer by) {
        EnemyState state = getEnemyState();
        if (state == EnemyState.SPAWNING || state == EnemyState.STUNNED || state == EnemyState.BREAKING || isFreed()) return;
        playEnemySound(SoundEvents.BELL_BLOCK, 3f, 0.6f);
        playEnemySound(SoundEvents.ANVIL_LAND, 1.4f, 0.8f);
        forceDown();
    }

    // ---- What it does ---------------------------------------------------------------------------------

    private void next(int in) {
        attackIn = in;
        enter(EnemyState.MOVE);
    }

    private void rest(int ticks) {
        restFor = ticks;
        enter(EnemyState.RECOVER);
    }

    private Attack attackKind() {
        Attack[] all = Attack.values();
        int i = entityData.get(DATA_ATTACK);
        return i >= 0 && i < all.length ? all[i] : Attack.LUGGAGE;
    }

    @Override
    public int telegraphDuration() {
        return attackKind().telegraph;
    }

    @Override
    protected String attackName() {
        return attackKind().anim;
    }

    @Override
    protected List<String> attackNames() {
        return List.of("luggage", "service", "express");
    }

    @Override
    protected boolean attackAnimLoops() {
        return attackKind() == Attack.EXPRESS;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server) || !isAlive()) return;
        double floor = arena().centre(round()).y;
        // It goes down with the floor, together with everybody else.
        if (!isFreed() && getY() > floor) setPos(getX(), Math.max(floor, getY() - FALL), getZ());
        if (ringAge >= 0) ring(server);
        lockTelegraph(aimYaw(), telegraphLength(), floor);
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        switch (state) {
            case IDLE -> {
                if (target != null) next(attackIn);
            }
            case MOVE -> {
                if (target == null) return;
                roll(target);
                if (ticks >= attackIn && getY() - arena().centre(round()).y < 0.1) begin(choose(target), target);
            }
            case TELEGRAPH -> {
                glideOn();
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackKind().anim);
                struck.clear();
            }
            case ATTACK -> {
                switch (attackKind()) {
                    case LUGGAGE -> {
                        if (ticks == 2) luggage();
                        if (ticks >= 12) rest(20);
                    }
                    case SERVICE -> {
                        if (ticks == 1) {
                            ringFrom = new Vec3(getX(), arena().centre(round()).y, getZ());
                            ringAge = 0;
                            playEnemySound(SoundEvents.BELL_BLOCK, 2.5f, 1.2f);
                        }
                        if (ticks >= 12) rest(26);
                    }
                    case EXPRESS -> express(ticks);
                }
            }
            case RECOVER -> {
                glideOn();
                if (ticks >= restFor) next(new int[] {44, 36, 30}[round() - 1]);
            }
            case STUNNED -> {
                if (ticks >= STUN_TICKS) next(30);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    /** After whoever it is serving, up to arm's length. On clear ice it answers late. */
    private void roll(Player guest) {
        Vec3 to = guest.position().subtract(position()).multiply(1, 0, 1);
        double far = to.length();
        Vec3 want = far < 2.8 ? Vec3.ZERO : to.scale(ROLL / far);
        slide = round() == ROUNDS ? slide.lerp(want.scale(1.35), 0.06) : want;
        if (far > 0.1) turnTo(yawOf(to.x, to.z), 8);
        roll(slide, round() >= 2 && round() < ROUNDS);
    }

    private void glideOn() {
        if (round() < ROUNDS) return;
        slide = slide.scale(0.95);
        roll(slide, false);
    }

    /** @param wary whether it minds what hangs up there */
    private void roll(Vec3 step, boolean wary) {
        // Along a wall or a pillar if straight on is shut.
        for (Vec3 way : List.of(step, new Vec3(step.x, 0, 0), new Vec3(0, 0, step.z))) {
            Vec3 at = inside(position().add(way));
            if (!arena().isFree(at) || wary && nearer(at)) continue;
            setPos(at.x, at.y, at.z);
            return;
        }
        slide = Vec3.ZERO;
    }

    /** Whether that would take it further under a chandelier. */
    private boolean nearer(Vec3 at) {
        for (Vec3 lamp : arena().hanging()) {
            double then = Math.hypot(at.x - lamp.x, at.z - lamp.z);
            if (then < RIM && then < Math.hypot(getX() - lamp.x, getZ() - lamp.z)) return true;
        }
        return false;
    }

    private Vec3 inside(Vec3 at) {
        Vec3 c = arena().centre(round());
        return new Vec3(Mth.clamp(at.x, c.x - arena().halfX(), c.x + arena().halfX()), at.y, Mth.clamp(at.z, c.z - arena().halfZ(), c.z + arena().halfZ()));
    }

    /** In turn, so that everybody gets to know them. A guest right in front of it is never run over from standing. */
    private Attack choose(Player guest) {
        Attack out = new Attack[] {Attack.LUGGAGE, Attack.EXPRESS, Attack.SERVICE}[actions++ % 3];
        return out == Attack.EXPRESS && distanceTo(guest) < 3.5 ? Attack.SERVICE : out;
    }

    private void begin(Attack attack, Player guest) {
        entityData.set(DATA_ATTACK, (byte) attack.ordinal());
        Vec3 to = guest.position().subtract(position());
        float yaw = yawOf(to.x, to.z);
        faceYaw(yaw);
        float length = switch (attack) {
            case LUGGAGE -> 20;
            case SERVICE -> (float) RING_REACH;
            case EXPRESS -> {
                // A little past where they stand, so it ends up behind the spot and not in front of it.
                rushTo = way(dirOfYaw(yaw), to.horizontalDistance() + 2.5);
                yield (float) rushTo.subtract(position()).horizontalDistance() + 1;
            }
        };
        lockTelegraph(yaw, length, arena().centre(round()).y);
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + attack.anim);
        playEnemySound((switch (attack) {
            case LUGGAGE -> KcSounds.WARN_THROW;
            case SERVICE -> KcSounds.WARN_BLAST;
            case EXPRESS -> KcSounds.WARN_LINE;
        }).value(), 1.5f, 1f);
    }

    /** As far as it gets that way. */
    private Vec3 way(Vec3 dir, double far) {
        Vec3 at = position();
        for (double gone = 0; gone < far; gone += 0.5) {
            Vec3 next = at.add(dir.scale(0.5));
            if (!inside(next).closerThan(next, 0.01) || !arena().isFree(next)) break;
            at = next;
        }
        return at;
    }

    private void luggage() {
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 dir = dirOfYaw(aimYaw()), side = new Vec3(-dir.z, 0, dir.x);
        double floor = arena().centre(round()).y;
        for (int i = -1; i <= 1; i++) SuitcaseEntity.slide(server, this, new Vec3(getX(), floor, getZ()).add(side.scale(i * SPREAD)).add(dir.scale(1.2)), dir);
        playEnemySound(SoundEvents.WOODEN_TRAPDOOR_OPEN, 1.5f, 0.7f);
    }

    private void express(int ticks) {
        boolean there = rush(new Vec3(rushTo.x, getY(), rushTo.z), RUSH);
        if (ticks % 4 == 0) playEnemySound(SoundEvents.MINECART_RIDING, 0.7f, 1.6f);
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(0.35, 0, 0.35), this::canHit)) {
            if (!struck.add(player.getUUID())) continue;
            Vec3 dir = dirOfYaw(aimYaw());
            Combat.api().damage(DamageEvent.of(this, player, KcIds.id("concierge_express"), DamageEvent.Kind.MELEE, EXPRESS_DAMAGE).knockback(dir.scale(0.9).add(0, 0.35, 0)));
        }
        if (!there && ticks < 60) return;
        slide = round() == ROUNDS ? dirOfYaw(aimYaw()).scale(0.3) : Vec3.ZERO;
        playEnemySound(SoundEvents.CHAIN_PLACE, 1.4f, 0.6f);
        rest(round() == 1 ? 30 : 42);
    }

    /** The sound of its bell along the floor: whoever is in the air when it comes by hears nothing. */
    private void ring(ServerLevel server) {
        double out = 1 + ringAge * RING_SPEED;
        if (out > RING_REACH) {
            ringAge = -1;
            return;
        }
        if (ringAge == 0) struck.clear();
        if (ringAge++ % 2 == 0) {
            int dots = (int) (out * 7);
            for (int i = 0; i < dots; i++) {
                double a = i * 2 * Math.PI / dots;
                server.sendParticles(RING, ringFrom.x + Math.cos(a) * out, ringFrom.y + 0.15, ringFrom.z + Math.sin(a) * out, 1, 0, 0, 0, 0);
            }
        }
        for (Player player : server.players()) {
            if (!canHit(player) || struck.contains(player.getUUID())) continue;
            Vec3 to = player.position().subtract(ringFrom);
            if (Math.abs(to.horizontalDistance() - out) > 0.5 || to.y > 0.45 || to.y < -1) continue;
            struck.add(player.getUUID());
            Combat.api().damage(DamageEvent.of(this, player, KcIds.id("concierge_service"), DamageEvent.Kind.AREA, SERVICE_DAMAGE).knockback(new Vec3(to.x, 0, to.z).normalize().scale(0.4).add(0, 0.3, 0)));
        }
    }

    // ---- Warnings and what is synced ------------------------------------------------------------------

    @Override
    public List<Mark> floorMarks(float partialTick) {
        if (getEnemyState() != EnemyState.TELEGRAPH) return List.of();
        Attack kind = attackKind();
        float progress = telegraphProgress(partialTick), y = telegraphFloorY(), yaw = aimYaw(), length = telegraphLength();
        boolean flash = FloorMarks.flashes(kind.telegraph - clientTelegraphTicks(partialTick));
        Vec3 here = new Vec3(getX(), y, getZ());
        return switch (kind) {
            case LUGGAGE -> {
                Vec3 dir = dirOfYaw(yaw), side = new Vec3(-dir.z, 0, dir.x).scale(SPREAD);
                yield List.of(Mark.line(here.subtract(side), yaw, length, 0.55f, progress, flash, 0), Mark.line(here, yaw, length, 0.55f, progress, flash, 0),
                        Mark.line(here.add(side), yaw, length, 0.55f, progress, flash, 0));
            }
            case SERVICE -> List.of(Mark.disc(here, 2.2f, progress, flash, 0));
            case EXPRESS -> List.of(Mark.line(here, yaw, length, 1.4f, progress, flash, 0));
        };
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
    }
}
