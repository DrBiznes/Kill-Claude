package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.ProjectilePatterns;
import com.killclaude.items.tool.HookEntity;
import com.killclaude.items.tool.HookMotion;
import com.killclaude.items.tool.HookTarget;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Stargazer, Line of Sight's boss (docs/BOSSES.md §3): out of reach until the Hookshot brings it down. By the
 * eye while it strains, then by the handle on its back, then by the one on top from the air.
 */
public class StargazerEntity extends BossEntity implements HookTarget {
    public static final double HP_PER_ROUND = 110;

    static final int STARE_TELEGRAPH = 24;      // 1.2 s
    static final int DROP_TELEGRAPH = 18;       // 0.9 s
    static final int BLACKOUT_TELEGRAPH = 30;   // 1.5 s
    private static final int STARE_VOLLEYS = 5, STARE_INTERVAL = 4;
    private static final float STARE_DAMAGE = 2.4f, DROP_DAMAGE = 3f;
    private static final int OPEN_TICKS = 60, RECOVER_TICKS = 25, STUN_TICKS = 140;
    /** After a round: time for the floor to go before it does anything. */
    private static final int ROUND_PAUSE = 100;
    private static final int BLACKOUT_TICKS = 100;
    private static final int TUG_TICKS = 6;
    private static final double REACH = 3.6;

    enum Attack { STARE, DROP, BLACKOUT }

    /** What a player should do about it now. */
    public enum Advice {
        WAIT, FRONT, EYE, BEHIND, BACK, UP, TOP;

        /** It can be hooked at this moment, from where they are. */
        public boolean isNow() {
            return this == EYE || this == BACK || this == TOP;
        }

        public Component text() {
            return Component.translatable("killclaude.boss.stargazer.do." + name().toLowerCase(Locale.ROOT));
        }
    }

    /** What to do is only written over it once a round has gone on this long. */
    private static final int ADVICE_AFTER = 160;

    /** The room it fights in, in world coordinates. */
    public interface Arena {
        /** Middle of the floor, at foot height. */
        Vec3 centre();

        /** How far the floor still goes in this round. */
        double floorRadius(int round);

        /** The anchors players can swing on. None: it stays low enough to jump over. */
        List<BlockPos> anchors();

        void setAnchor(BlockPos at, boolean live);
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(StargazerEntity.class, EntityDataSerializers.BYTE);

    private @Nullable Arena arena;
    private double orbit;
    private int attackIn = 50;
    private int attacks;
    private @Nullable BlockPos dimming;
    /** Anchors it has put out, and when each comes back. */
    private final Map<BlockPos, Integer> dark = new HashMap<>();
    private @Nullable ServerPlayer puller;
    private boolean riding;
    private Vec3 landing = Vec3.ZERO;
    /** Client: when this round, or the last time it was down, was over. */
    private int shutSince;

    public StargazerEntity(EntityType<? extends StargazerEntity> type, Level level) {
        super(type, level);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
    }

    /** The anchors of its room, lit or not. */
    public List<BlockPos> anchors() {
        return arena().anchors();
    }

    /** Spawned without a room, it takes the floor under it. */
    private Arena arena() {
        if (this.arena == null) {
            Vec3 here = new Vec3(getX(), floorBelow(), getZ());
            this.arena = new Arena() {
                @Override
                public Vec3 centre() {
                    return here;
                }

                @Override
                public double floorRadius(int round) {
                    return 12;
                }

                @Override
                public List<BlockPos> anchors() {
                    return List.of();
                }

                @Override
                public void setAnchor(BlockPos at, boolean live) {}
            };
        }
        return this.arena;
    }

    // ---------------------------------------------------------------- the fight

    @Override
    protected void startRound(int round) {
        this.attackIn = ROUND_PAUSE;
        enter(EnemyState.MOVE);
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        offerGrip(state);
        switch (state) {
            case IDLE -> {
                if (this.target != null) enter(EnemyState.MOVE);
            }
            case MOVE -> {
                hover();
                if (this.target == null) return;
                turnTo(yawOf(this.target.getX() - getX(), this.target.getZ() - getZ()), 3);
                if (ticks >= this.attackIn) attack(this.target);
            }
            case TELEGRAPH -> {
                if (attackKind() == Attack.BLACKOUT && this.dimming != null && ticks % 2 == 0) {
                    particles(ParticleTypes.ELECTRIC_SPARK, Vec3.atCenterOf(this.dimming), 6, 0.45);
                    if (ticks % 6 == 0) soundAt(this.dimming, 0.6f + ticks * 0.03f);
                }
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + (attackKind() == Attack.DROP ? "drop" : "stare"));
            }
            case ATTACK -> tickAttack(ticks);
            case OPEN -> {
                if (ticks >= OPEN_TICKS) next(45);
            }
            case RECOVER -> {
                if (ticks >= RECOVER_TICKS) next(45);
            }
            case YANKED -> tickYanked(ticks);
            case STUNNED -> {
                if (ticks >= STUN_TICKS) {
                    playEnemySound(SoundEvents.BEACON_DEACTIVATE, 1f, 1.4f);
                    next(60);
                }
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    private void next(int attackIn) {
        this.attackIn = attackIn;
        enter(EnemyState.MOVE);
    }

    /** Circles: over the floor, and in the last round out over the drop. */
    private void hover() {
        boolean out = round() == 3;
        this.orbit += out ? 0.011 : 0.013;
        double radius = arena().anchors().isEmpty() ? 5 : out ? 11 : 3.5;
        double height = arena().anchors().isEmpty() ? 3 : out ? 6 : 7.5;
        glide(arena().centre().add(Math.cos(this.orbit) * radius, height, Math.sin(this.orbit) * radius), 0.35);
    }

    private Attack attackKind() {
        return Attack.values()[this.entityData.get(DATA_ATTACK)];
    }

    private void attack(Player player) {
        this.attacks++;
        this.dimming = round() == 3 ? hangingFrom() : null;
        Attack kind = this.dimming != null ? Attack.BLACKOUT : round() == 2 && this.attacks % 2 == 0 ? Attack.DROP : Attack.STARE;
        // Nobody on the floor to stare at, and nobody hanging long enough: wait.
        if (kind == Attack.STARE && player.getY() > arena().centre().y + 4) {
            this.attackIn = this.stateTicks + 10;
            return;
        }
        this.entityData.set(DATA_ATTACK, (byte) kind.ordinal());
        double dx = player.getX() - getX(), dz = player.getZ() - getZ();
        float yaw = dx * dx + dz * dz < 0.01 ? getYRot() : yawOf(dx, dz);
        lockTelegraph(yaw, (float) Mth.clamp(Math.sqrt(dx * dx + dz * dz) + 6, 8, 20), arena().centre().y);
        faceYaw(yaw);
        setEnemyState(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + (kind == Attack.DROP ? "drop" : "stare"));
        playEnemySound(SoundEvents.RESPAWN_ANCHOR_CHARGE, 1.4f, kind == Attack.DROP ? 0.7f : 1.3f);
    }

    /** The anchor someone is hanging from, or null. */
    private @Nullable BlockPos hangingFrom() {
        for (Player player : level().players()) {
            if (!isValidTarget(player) || player.onGround()) continue;
            for (BlockPos anchor : arena().anchors()) {
                if (Vec3.atCenterOf(anchor).distanceToSqr(player.getEyePosition()) < 3.5 * 3.5) return anchor;
            }
        }
        return null;
    }

    private void tickAttack(int ticks) {
        switch (attackKind()) {
            case STARE -> {
                if ((ticks - 1) % STARE_INTERVAL == 0) stare((ticks - 1) / STARE_INTERVAL);
                if (ticks < STARE_VOLLEYS * STARE_INTERVAL) return;
                if (round() == 1) {
                    enter(EnemyState.OPEN);
                    playEnemySound(SoundEvents.BELL_RESONATE, 1.4f, 1.6f);
                } else {
                    enter(EnemyState.RECOVER);
                }
            }
            case DROP -> {
                if (ticks == 3) drop();
                if (ticks >= 10) enter(EnemyState.RECOVER);
            }
            case BLACKOUT -> {
                BlockPos at = this.dimming;
                if (ticks == 1 && at != null) {
                    arena().setAnchor(at, false);
                    this.dark.put(at, tickCount + BLACKOUT_TICKS);
                    particles(ParticleTypes.LARGE_SMOKE, Vec3.atCenterOf(at), 14, 0.4);
                    soundAt(at, 0.5f);
                }
                if (ticks >= 10) enter(EnemyState.RECOVER);
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (getEnemyState() == EnemyState.STUNNED || getEnemyState() == EnemyState.BREAKING || getEnemyState() == EnemyState.SPAWNING) this.shutSince = tickCount;
            return;
        }
        // The way up to the last handle.
        if (round() == 3 && offering(getEnemyState()) && tickCount % 6 == 0) {
            for (BlockPos anchor : arena().anchors()) if (!this.dark.containsKey(anchor)) particles(ParticleTypes.GLOW, Vec3.atCenterOf(anchor), 2, 0.5);
        }
        if (this.dark.isEmpty()) return;
        this.dark.entrySet().removeIf(entry -> {
            if (tickCount < entry.getValue() && !isFreed()) return false;
            arena().setAnchor(entry.getKey(), true);
            soundAt(entry.getKey(), 1.6f);
            return true;
        });
    }

    /** Volley by volley the shots land further along the line that was painted. */
    private void stare(int volley) {
        if (!(level() instanceof ServerLevel server) || volley >= STARE_VOLLEYS) return;
        Vec3 along = dirOfYaw(aimYaw()), eye = eye();
        double at = telegraphLength() * (volley + 0.5) / STARE_VOLLEYS;
        for (int i = -1; i <= 1; i++) {
            Vec3 to = new Vec3(getX(), telegraphFloorY() + 0.5, getZ()).add(along.scale(Math.max(1.2, at + i * 1.1)));
            Vec3 way = to.subtract(eye);
            EnemyProjectiles.spawn(server, this, eye, way, 12, ProjectileColor.ORANGE, STARE_DAMAGE, KcIds.ATK_STARGAZER_STARE, Mth.ceil(way.length() / 0.6) + 2);
        }
        playEnemySound(SoundEvents.SHULKER_SHOOT, 1.2f, 1.2f);
    }

    private void drop() {
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 from = new Vec3(getX(), telegraphFloorY() + 0.2, getZ());
        for (Vec3 way : ProjectilePatterns.ring(18, getYRot())) {
            EnemyProjectiles.spawn(server, this, from.add(way.scale(1.2)), way, 8, ProjectileColor.BLUE, DROP_DAMAGE, KcIds.ATK_STARGAZER_DROP, 40, true);
        }
        particles(ParticleTypes.GUST, from, 2, 0.5);
        playEnemySound(SoundEvents.MACE_SMASH_GROUND, 1.4f, 0.8f);
    }

    // ---------------------------------------------------------------- the hook

    /** Null while there is nothing to do but hit it. Works on both sides. */
    public @Nullable Advice advice(Player player) {
        EnemyState state = getEnemyState();
        boolean shut = switch (state) {
            case MOVE, TELEGRAPH, ATTACK, OPEN, RECOVER -> true;
            default -> false;
        };
        if (!shut) return null;
        boolean placed = wellPlaced(player);
        return switch (round()) {
            case 1 -> state != EnemyState.OPEN ? Advice.WAIT : placed ? Advice.EYE : Advice.FRONT;
            case 2 -> placed ? Advice.BACK : Advice.BEHIND;
            default -> placed ? Advice.TOP : Advice.UP;
        };
    }

    /** Client: they have been at this round for a while, so it is written out. */
    public boolean spellsItOut() {
        return tickCount - this.shutSince > ADVICE_AFTER;
    }

    /** Client: how much of the time its eye is open has gone, 0 to 1. */
    public float openFor(float partialTick) {
        return Mth.clamp(clientTelegraphTicks(partialTick) / OPEN_TICKS, 0, 1);
    }

    private Vec3 eye() {
        return position().add(0, 1.3, 0).add(dirOfYaw(getYRot()).scale(1.3));
    }

    /** Where to hook it now. */
    private Vec3 grip() {
        return switch (round()) {
            case 1 -> eye();
            case 2 -> position().add(0, 1.3, 0).subtract(dirOfYaw(getYRot()).scale(1.6));
            default -> position().add(0, 2.9, 0);
        };
    }

    /** Whether it can be hooked at all right now, from the right place. */
    private boolean offering(EnemyState state) {
        return switch (state) {
            case OPEN -> true;
            case MOVE, TELEGRAPH, ATTACK, RECOVER -> round() > 1;
            default -> false;
        };
    }

    private void offerGrip(EnemyState state) {
        if (offering(state) && tickCount % 4 == 0) particles(round() == 1 ? ParticleTypes.FLAME : ParticleTypes.WAX_ON, grip(), 2, 0.2);
    }

    /** Is this player where this round wants them? */
    boolean wellPlaced(Player player) {
        Vec3 to = player.position().subtract(position());
        double facing = Mth.degreesDifferenceAbs(yawOf(to.x, to.z), getYRot());
        return switch (round()) {
            case 1 -> facing < 100;
            case 2 -> facing > 105;
            // Level with it will do: they fall while the hook is on its way.
            default -> !player.onGround() && player.getY() > getY() - 0.5;
        };
    }

    @Override
    public boolean canHook(Player player) {
        EnemyState state = getEnemyState();
        return state == EnemyState.STUNNED || offering(state) && wellPlaced(player);
    }

    @Override
    public boolean comesToYou() {
        return round() < 3 && !isDown();
    }

    @Override
    public Vec3 aimPoint() {
        return isDown() ? getBoundingBox().getCenter() : grip();
    }

    @Override
    public Answer hooked(ServerPlayer player, boolean marked) {
        EnemyState state = getEnemyState();
        // Down: a quick way over to it.
        if (state == EnemyState.STUNNED) return Answer.REEL;
        boolean busy = switch (state) {
            case MOVE, TELEGRAPH, ATTACK, OPEN, RECOVER -> false;
            default -> true;
        };
        if (busy || !marked && !canHook(player)) {
            if (!isFreed() && state != EnemyState.YANKED) {
                clink();
                particles(ParticleTypes.WAX_ON, grip(), 12, 0.3);
                Advice advice = advice(player);
                if (advice != null && !advice.isNow()) player.displayClientMessage(advice.text(), true);
            }
            return Answer.SLIP;
        }
        yank(player);
        return round() == 3 ? Answer.REEL : Answer.HOLD;
    }

    /** The grip of this round. In the last it is just over the handle, so whoever rides it down ends up on the lid. */
    @Override
    public Vec3 hookPoint() {
        return round() == 3 ? position().add(0, 3.9, 0) : aimPoint();
    }

    @Override
    public boolean holdsHook() {
        return getEnemyState() == EnemyState.YANKED || isDown();
    }

    private void yank(@Nullable ServerPlayer player) {
        this.puller = player;
        this.riding = false;
        Vec3 centre = arena().centre();
        if (round() == 3 || player == null) {
            this.landing = centre;
        } else {
            // In front of whoever pulled, and on the floor that is left.
            Vec3 out = new Vec3(getX() - player.getX(), 0, getZ() - player.getZ());
            Vec3 at = player.position().add(out.lengthSqr() < 0.01 ? new Vec3(REACH, 0, 0) : out.normalize().scale(REACH)).subtract(centre);
            double far = Math.hypot(at.x, at.z), most = arena().floorRadius(round()) - 2;
            this.landing = centre.add(new Vec3(at.x, 0, at.z).scale(far > most ? most / far : 1));
        }
        enter(EnemyState.YANKED);
        playEnemySound(SoundEvents.CHAIN_BREAK, 1.6f, 0.7f);
    }

    private void tickYanked(int ticks) {
        if (round() == 3 && !this.riding && this.puller != null) {
            // It holds until they arrive. Letting go on the way loses it.
            if (HookEntity.holds(this.puller, this) && ticks < 50) {
                if (HookMotion.chest(this.puller).distanceTo(hookPoint()) < HookMotion.HANG_DISTANCE + 0.6) {
                    this.riding = true;
                    playEnemySound(SoundEvents.IRON_GOLEM_HURT, 1.5f, 0.8f);
                }
                return;
            }
            this.puller = null;
            next(30);
            return;
        }
        if (round() < 3 && ticks <= TUG_TICKS) return;
        if (!rush(this.landing, 0.95)) return;
        this.puller = null;
        shove(0);
        enter(EnemyState.STUNNED);
        particles(ParticleTypes.CLOUD, position(), 30, 1.2);
        playEnemySound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.6f, 0.9f);
    }

    @Override
    public void forceDown() {
        EnemyState state = getEnemyState();
        switch (state) {
            case IDLE, MOVE, TELEGRAPH, ATTACK, RECOVER, OPEN -> yank(null);
            default -> {}
        }
    }

    // ---------------------------------------------------------------- odds and ends

    private void particles(ParticleOptions kind, Vec3 at, int count, double spread) {
        if (level() instanceof ServerLevel server) server.sendParticles(kind, at.x, at.y, at.z, count, spread, spread, spread, 0.02);
    }

    private void soundAt(BlockPos at, float pitch) {
        level().playSound(null, at, SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 0.9f, pitch);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
    }

    @Override
    public int firstHintAfter() {
        return 140;
    }

    @Override
    protected String attackName() {
        return "stare";
    }

    @Override
    protected List<String> attackNames() {
        return List.of("stare", "drop");
    }

    @Override
    public int telegraphDuration() {
        return switch (attackKind()) {
            case STARE -> STARE_TELEGRAPH;
            case DROP -> DROP_TELEGRAPH;
            case BLACKOUT -> BLACKOUT_TELEGRAPH;
        };
    }

    @Override
    public TelegraphShape telegraphShape() {
        return switch (attackKind()) {
            case STARE -> TelegraphShape.LINE;
            case DROP -> TelegraphShape.RING;
            case BLACKOUT -> TelegraphShape.NONE;
        };
    }
}
