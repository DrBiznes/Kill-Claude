package com.killclaude.enemy;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Guardrail: hurts nobody. It sees where you are going and raises a low wall there (docs/ENEMIES.md §4). Go round it, jump over it
 * twice, or stay behind it: the others can't shoot through it.
 */
public class GuardrailEntity extends KcEnemyEntity {
    public static final double MAX_HP = 60;
    public static final double MOVE_SPEED = 0.17;

    private static final float LENGTH = 5, SHORTEST = 2.6f;
    /** Room for somebody to pass by the end of a wall. */
    private static final double PASSAGE = 1.1;
    private static final double AHEAD = 3.2, RANGE = 18, FAR = 10, NEAR = 5;
    private static final double WALKING = 0.06;
    private static final int EVERY = 150, AGAIN = 10, ATTACK_TICKS = 12, REPATH = 10;

    private @Nullable Player watched;
    private Vec3 lastSeen = Vec3.ZERO;
    private Vec3 pace = Vec3.ZERO;
    private int readyAt = 40;
    private int repathIn;

    public GuardrailEntity(EntityType<? extends GuardrailEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected String attackName() {
        return "raise";
    }

    @Override
    protected boolean usesMoveAnim() {
        return true;
    }

    @Override
    public int telegraphDuration() {
        return EnemyTimings.GUARDRAIL_RAISE_TELEGRAPH;
    }

    @Override
    protected void tickState(EnemyState state, int ticks) {
        watch();
        switch (state) {
            case IDLE -> {
                getNavigation().stop();
                if (this.target != null) setEnemyState(EnemyState.MOVE);
            }
            case MOVE -> walk();
            case TELEGRAPH -> {
                getNavigation().stop();
                faceYaw(aimYaw());
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_raise");
            }
            case ATTACK -> {
                if (ticks < ATTACK_TICKS) return;
                this.readyAt = this.tickCount + EVERY;
                setEnemyState(EnemyState.MOVE);
            }
            default -> setEnemyState(EnemyState.IDLE);
        }
    }

    /** The server isn't told how a player moves, only where they are. */
    private void watch() {
        Player player = this.target;
        if (player == null) {
            this.watched = null;
            return;
        }
        Vec3 now = player.position(), step = now.subtract(this.lastSeen).multiply(1, 0, 1);
        this.pace = player != this.watched || step.length() > 2 ? Vec3.ZERO : this.pace.lerp(step, 0.25);
        this.watched = player;
        this.lastSeen = now;
    }

    private void walk() {
        Player player = this.target;
        if (player == null) {
            setEnemyState(EnemyState.IDLE);
            return;
        }
        double dx = player.getX() - getX(), dz = player.getZ() - getZ(), away = Math.hypot(dx, dz);
        boolean sees = hasLineOfSight(player);
        if (this.tickCount >= this.readyAt && away < RANGE && sees && onGround()) {
            this.readyAt = this.tickCount + AGAIN;
            if (raise(player)) return;
        }
        if (--this.repathIn <= 0) {
            this.repathIn = REPATH;
            if (away > FAR || !sees) getNavigation().moveTo(player, 1.0);
            else if (away < NEAR && away > 0.01) getNavigation().moveTo(getX() - dx / away * 5, getY(), getZ() - dz / away * 5, 1.0);
            else getNavigation().stop();
        }
        if (getNavigation().isDone()) faceYaw(yawOf(dx, dz));
    }

    /** Across the way they are going, or between the two of you if they stand. */
    private boolean raise(Player player) {
        if (!(level() instanceof ServerLevel server)) return false;
        Vec3 way = this.pace.length() > WALKING ? this.pace : position().subtract(player.position()).multiply(1, 0, 1);
        if (way.lengthSqr() < 1.0e-4) return false;
        way = way.normalize();
        boolean alongX = Math.abs(way.z) > Math.abs(way.x);
        double floor = findFloorY(player.getX() + way.x * AHEAD, player.getY() + 1, player.getZ() + way.z * AHEAD, 3);
        if (Double.isNaN(floor)) return false;
        Vec3 middle = new Vec3(player.getX() + way.x * AHEAD, floor, player.getZ() + way.z * AHEAD);
        // Never two near each other: that could close somebody in.
        if (!server.getEntitiesOfClass(BarrierEntity.class, new AABB(middle, middle).inflate(8)).isEmpty()) return false;
        float length = LENGTH;
        while (length >= SHORTEST && !fits(middle, length, alongX)) length -= 0.6f;
        if (length < SHORTEST || BarrierEntity.place(server, this, middle, length, alongX) == null) return false;
        getNavigation().stop();
        lockTelegraph(yawOf(middle.x - getX(), middle.z - getZ()), 0, floor);
        setEnemyState(EnemyState.TELEGRAPH);
        triggerAction("telegraph_raise");
        playEnemySound(SoundEvents.PISTON_EXTEND, 1f, 0.6f);
        return true;
    }

    /** It touches nothing, there is a floor under both ends, and somebody can pass by one of them at least. */
    private boolean fits(Vec3 middle, float length, boolean alongX) {
        if (!level().noBlockCollision(null, BarrierEntity.space(middle.add(0, 0.05, 0), length, alongX))) return false;
        boolean passage = false;
        for (int end = -1; end <= 1; end += 2) {
            double out = end * length * 0.5, past = end * (length * 0.5 + PASSAGE * 0.5);
            double floor = findFloorY(middle.x + (alongX ? out : 0), middle.y + 0.5, middle.z + (alongX ? 0 : out), 1);
            if (Double.isNaN(floor) || Mth.abs((float) (floor - middle.y)) > 0.3) return false;
            Vec3 beside = middle.add(alongX ? past : 0, 0.55, alongX ? 0 : past);
            double ground = findFloorY(beside.x, beside.y, beside.z, 1.6);
            passage |= !Double.isNaN(ground) && level().noBlockCollision(null, AABB.ofSize(beside.add(0, 0.7, 0), PASSAGE * 0.9, 1.3, PASSAGE * 0.9));
        }
        return passage;
    }
}
