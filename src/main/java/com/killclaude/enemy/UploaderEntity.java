package com.killclaude.enemy;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Uploader: stays far off and lobs a parcel onto the floor under you, over any cover (docs/ENEMIES.md §4). The circle shows
 * where it comes down for as long as it flies. Keep moving, then go and get it: up close it only runs.
 */
public class UploaderEntity extends KcEnemyEntity {
    public static final double MAX_HP = 30;
    public static final double MOVE_SPEED = 0.24;

    private static final double NEAR = 8, FAR = 16, RANGE = 22;
    private static final int THROW_TICK = 2, THROW_TICKS = 10;
    private static final double MOUTH = 1.6;
    private static final int REST = 50, REST_MORE = 30;
    private static final int REPATH = 10;

    private int readyAt = 20;
    private int repathIn;

    public UploaderEntity(EntityType<? extends UploaderEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected String attackName() {
        return "lob";
    }

    @Override
    protected boolean usesMoveAnim() {
        return true;
    }

    @Override
    public int telegraphDuration() {
        return EnemyTimings.UPLOADER_LOB_TELEGRAPH;
    }

    @Override
    protected void tickState(EnemyState state, int ticks) {
        Player player = this.target;
        switch (state) {
            case IDLE -> {
                getNavigation().stop();
                if (player != null) setEnemyState(EnemyState.MOVE);
            }
            case MOVE -> keepAway();
            case TELEGRAPH -> {
                getNavigation().stop();
                if (player != null) faceYaw(yawOf(player.getX() - getX(), player.getZ() - getZ()));
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_lob");
            }
            case ATTACK -> {
                if (ticks == THROW_TICK && player != null && level() instanceof ServerLevel server) {
                    ParcelEntity.lob(server, this, position().add(0, MOUTH, 0), under(player));
                    playEnemySound(SoundEvents.DISPENSER_LAUNCH, 0.9f, 0.7f);
                }
                if (ticks < THROW_TICKS) return;
                this.readyAt = this.tickCount + REST + this.random.nextInt(REST_MORE);
                setEnemyState(EnemyState.MOVE);
            }
            default -> setEnemyState(EnemyState.IDLE);
        }
    }

    private void keepAway() {
        Player player = this.target;
        if (player == null) {
            setEnemyState(EnemyState.IDLE);
            return;
        }
        double dx = player.getX() - getX(), dz = player.getZ() - getZ(), away = Math.hypot(dx, dz);
        if (this.tickCount >= this.readyAt && away < RANGE && onGround()) {
            getNavigation().stop();
            setEnemyState(EnemyState.TELEGRAPH);
            triggerAction("telegraph_lob");
            playEnemySound(SoundEvents.BARREL_OPEN, 0.8f, 1.2f);
            return;
        }
        if (--this.repathIn <= 0) {
            this.repathIn = REPATH;
            if (away < NEAR && away > 0.01) getNavigation().moveTo(getX() - dx / away * 6, getY(), getZ() - dz / away * 6, 1.0);
            else if (away > FAR) getNavigation().moveTo(player, 1.0);
            else getNavigation().stop();
        }
        if (getNavigation().isDone()) faceYaw(yawOf(dx, dz));
    }

    /** The floor under them, also while they jump. */
    private Vec3 under(Player player) {
        double y = findFloorY(player.getX(), player.getY() + 0.3, player.getZ(), 5);
        return new Vec3(player.getX(), Double.isNaN(y) ? player.getY() : y, player.getZ());
    }
}
