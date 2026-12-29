package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.EnemyState;
import com.killclaude.rooms.hook.WeightTarget;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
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

/**
 * The Sweeper, boss of Garbage Collection (docs/BOSSES.md). It can't leave anything lying about, so it trots under whatever is about
 * to fall near it. Only a weight on its lid opens it: one in round 1, two soon after each other in round 2, three in round 3.
 */
public class SweeperEntity extends BossEntity implements WeightTarget {
    public static final double HP_PER_ROUND = 140;
    /** A dent stays this long. A weight takes two to three seconds from the hook to the lid. */
    public static final int DENT_TICKS = 220;

    private static final int STUN_TICKS = 140, ROUND_PAUSE = 60, RATTLED_TICKS = 14, SKID_TICKS = 16;
    private static final float SWEEP_DAMAGE = 4f, BAG_DAMAGE = 4f, CHARGE_DAMAGE = 5f;
    private static final double SWEEP_REACH = 4.8, SWEEP_NEAR = 3.8, CHARGE_WIDTH = 1.5, CHARGE_SPEED = 0.75;
    private static final float SWEEP_HALF_ANGLE = 80;
    private static final int CONTACT = 3;
    private static final double[] WALK = {0.12, 0.14, 0.16};
    /**
     * It only minds what comes down near it, and it trots there: a weight dropped while it is on the other side of the floor lands
     * on nothing (james, playtest of 2026-12-28: "it snaps to it so it doesn't feel like you actually accomplished it").
     */
    private static final double TIDY_NEAR = 7, TIDY_SPEED = 0.3;

    /** With the same names as its animations. */
    private enum Attack {
        SWEEP(14), WHISTLE(18), CHARGE(22);

        final int telegraph;

        Attack(int telegraph) {
            this.telegraph = telegraph;
        }

        String anim() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** The room it fights in, in world coordinates. */
    public interface Arena {
        /** Middle of the floor, at foot height. */
        Vec3 centre();

        /** How far from the middle it can go in this round. */
        double radius(int round);

        /** The spots on the floor under weights that are cracking or falling. */
        List<Vec3> comingDown();
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(SweeperEntity.class, EntityDataSerializers.BYTE);

    private final Lobs bags = new Lobs(this, KcIds.id("sweeper_bag"), BAG_DAMAGE);
    private final Set<UUID> struck = new HashSet<>();
    private @Nullable Arena arena;
    private @Nullable Attack last;
    private Vec3 chargeTo = Vec3.ZERO;
    private int attackIn = 40;
    private int dents;
    private int dentedUntil;

    public SweeperEntity(EntityType<? extends SweeperEntity> type, Level level) {
        super(type, level);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
    }

    /** Spawned without a room, it has a circle round it and nothing over it. */
    private Arena arena() {
        if (arena == null) {
            Vec3 here = new Vec3(getX(), floorBelow(), getZ());
            arena = new Arena() {
                @Override
                public Vec3 centre() {
                    return here;
                }

                @Override
                public double radius(int round) {
                    return 10;
                }

                @Override
                public List<Vec3> comingDown() {
                    return List.of();
                }
            };
        }
        return arena;
    }

    /** Weights that still have to follow, soon, to open it. */
    public int weightsLeft() {
        return round() - (tickCount < dentedUntil ? dents : 0);
    }

    @Override
    public void onWeight(Vec3 at, @Nullable ServerPlayer by) {
        switch (getEnemyState()) {
            case IDLE, MOVE, TELEGRAPH, ATTACK, RECOVER -> {
                if (tickCount >= dentedUntil) dents = 0;
                dents++;
                dentedUntil = tickCount + DENT_TICKS;
                if (dents >= round()) {
                    forceDown();
                    return;
                }
                playEnemySound(SoundEvents.ANVIL_LAND, 1.4f, 0.8f + 0.2f * dents);
                attackIn = RATTLED_TICKS;
                enter(EnemyState.RECOVER);
            }
            default -> {}
        }
    }

    @Override
    public void forceDown() {
        switch (getEnemyState()) {
            case IDLE, MOVE, TELEGRAPH, ATTACK, RECOVER -> {
                dents = 0;
                dentedUntil = 0;
                playEnemySound(SoundEvents.BELL_BLOCK, 1.6f, 0.6f);
                shove(0);
                enter(EnemyState.STUNNED);
            }
            default -> {}
        }
    }

    // ---------------------------------------------------------------- the fight

    @Override
    protected void startRound(int round) {
        last = null;
        dents = 0;
        dentedUntil = 0;
        next(ROUND_PAUSE);
    }

    private void next(int in) {
        attackIn = in;
        enter(EnemyState.MOVE);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server) || !isAlive()) return;
        if (isFreed() || getEnemyState() == EnemyState.BREAKING) bags.clear();
        bags.tick(server);
        // A dented lid lets out dust, more for every dent.
        if (tickCount < dentedUntil && tickCount % 4 == 0) server.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY(1), getZ(), 2 * dents, 0.4, 0.1, 0.4, 0.02);
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        switch (state) {
            case MOVE -> {
                Vec3 mess = arena().comingDown().stream().filter(m -> Math.hypot(m.x - getX(), m.z - getZ()) <= TIDY_NEAR).min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
                if (mess != null) {
                    tidy(mess);
                    return;
                }
                if (target == null) return;
                walk(target);
                if (ticks >= attackIn) begin(choose(target), target);
            }
            case TELEGRAPH -> {
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackKind().anim());
                struck.clear();
            }
            case ATTACK -> attack(ticks);
            case RECOVER -> {
                if (ticks >= attackIn) next(20);
            }
            case STUNNED -> {
                if (ticks >= STUN_TICKS) next(20);
            }
            case IDLE -> {
                if (target != null) next(30);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    /** Right under it, with the broom up. */
    private void tidy(Vec3 mess) {
        Vec3 way = mess.subtract(position()).multiply(1, 0, 1);
        if (way.lengthSqr() > 0.05) turnTo(yawOf(way.x, way.z), 25);
        rush(inside(mess), TIDY_SPEED);
        if (tickCount % 10 == 0) playEnemySound(SoundEvents.BRUSH_SAND, 1.6f, 1.2f);
    }

    private Vec3 inside(Vec3 at) {
        Vec3 centre = arena().centre(), out = at.subtract(centre);
        double keep = Math.min(1, arena().radius(round()) / Math.max(Math.hypot(out.x, out.z), 0.01));
        return new Vec3(centre.x + out.x * keep, centre.y, centre.z + out.z * keep);
    }

    private void walk(Player player) {
        Vec3 to = player.position().subtract(position()).multiply(1, 0, 1);
        double left = to.length();
        if (left < 0.01) return;
        turnTo(yawOf(to.x, to.z), 7);
        if (left < 2.8) return;
        Vec3 at = inside(position().add(to.scale(Math.min(WALK[round() - 1], left - 2.7) / left)));
        setPos(at.x, at.y, at.z);
    }

    private Attack choose(Player player) {
        double away = Math.hypot(player.getX() - getX(), player.getZ() - getZ());
        if (away < SWEEP_NEAR && last != Attack.SWEEP) return Attack.SWEEP;
        return last == Attack.WHISTLE ? Attack.CHARGE : Attack.WHISTLE;
    }

    private void begin(Attack kind, Player player) {
        last = kind;
        entityData.set(DATA_ATTACK, (byte) kind.ordinal());
        double dx = player.getX() - getX(), dz = player.getZ() - getZ();
        float yaw = dx * dx + dz * dz < 0.01 ? getYRot() : yawOf(dx, dz);
        float length = 0;
        if (kind == Attack.SWEEP) length = (float) SWEEP_REACH;
        if (kind == Attack.CHARGE) {
            // Past the player and on, as far as there is floor.
            Vec3 way = dirOfYaw(yaw), end = position();
            for (double d = 0; d < Math.hypot(dx, dz) + 7; d += 0.5) {
                Vec3 at = position().add(way.scale(d));
                if (at.distanceTo(inside(at)) > 0.1) break;
                end = at;
            }
            chargeTo = end;
            length = (float) end.distanceTo(position()) + 1.5f;
        }
        lockTelegraph(yaw, length, arena().centre().y);
        faceYaw(yaw);
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + kind.anim());
        playEnemySound(switch (kind) {
            case SWEEP -> SoundEvents.BRUSH_GRAVEL;
            case WHISTLE -> SoundEvents.CROSSBOW_LOADING_START.value();
            case CHARGE -> SoundEvents.NOTE_BLOCK_FLUTE.value();
        }, 1.6f, 0.8f);
    }

    private void attack(int ticks) {
        switch (attackKind()) {
            case SWEEP -> {
                if (ticks == CONTACT) sweep();
                if (ticks >= 12) next(25);
            }
            case WHISTLE -> {
                if (ticks == CONTACT) bags.throwAt(foes(), round(), arena().centre(), arena().radius(round()));
                if (ticks >= 12) next(40);
            }
            case CHARGE -> {
                boolean there = rush(chargeTo, CHARGE_SPEED);
                for (ServerPlayer player : foes()) {
                    Vec3 to = player.position().subtract(position());
                    if (Math.hypot(to.x, to.z) > CHARGE_WIDTH + 0.4 || to.y > 2.6 || to.y < -2 || !struck.add(player.getUUID())) continue;
                    Combat.api().damage(DamageEvent.of(this, player, KcIds.id("sweeper_charge"), DamageEvent.Kind.MELEE, CHARGE_DAMAGE).knockback(dirOfYaw(aimYaw()).scale(1.0).add(0, 0.4, 0)));
                }
                if (!there && ticks < 60) return;
                attackIn = SKID_TICKS;
                enter(EnemyState.RECOVER);
            }
        }
    }

    private void sweep() {
        for (ServerPlayer player : foes()) {
            Vec3 to = player.position().subtract(position());
            double away = Math.hypot(to.x, to.z);
            if (away > SWEEP_REACH || to.y > 2.6 || to.y < -2) continue;
            if (away > 1 && Mth.degreesDifferenceAbs(yawOf(to.x, to.z), aimYaw()) > SWEEP_HALF_ANGLE) continue;
            Vec3 out = away < 0.01 ? dirOfYaw(aimYaw()) : new Vec3(to.x / away, 0, to.z / away);
            Combat.api().damage(DamageEvent.of(this, player, KcIds.id("sweeper_sweep"), DamageEvent.Kind.MELEE, SWEEP_DAMAGE).knockback(out.scale(0.9).add(0, 0.3, 0)));
        }
        playEnemySound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, 0.6f);
    }

    // ---------------------------------------------------------------- synced, animated

    private Attack attackKind() {
        return Attack.values()[entityData.get(DATA_ATTACK)];
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
    }

    @Override
    protected String attackName() {
        return "sweep";
    }

    @Override
    protected List<String> attackNames() {
        return List.of("sweep", "whistle", "charge");
    }

    @Override
    protected boolean usesMoveAnim() {
        return true;
    }

    @Override
    public int telegraphDuration() {
        return attackKind().telegraph;
    }

    @Override
    public TelegraphShape telegraphShape() {
        return switch (attackKind()) {
            case SWEEP -> TelegraphShape.FAN;
            case CHARGE -> TelegraphShape.LINE;
            // The circles on the floor say it.
            case WHISTLE -> TelegraphShape.NONE;
        };
    }

    @Override
    public float telegraphHalfWidth() {
        return attackKind() == Attack.SWEEP ? SWEEP_HALF_ANGLE : (float) CHARGE_WIDTH;
    }
}
