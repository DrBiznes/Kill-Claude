package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.combat.ProjectileColor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Spinner: stationary turret, teaches "find the gap". When a player is within {@value #TRIGGER_RANGE}
 * blocks: telegraph_spiral (white floor ring) -> an {@value #ATTACK_TICKS}-tick two-armed orange
 * spiral -> rest, then again with the rotation reversed.
 *
 * Geometry (see docs/m1/enemies.md): shots fly flat at floor + {@value #SHOT_HEIGHT}. Neighbouring shots
 * of one arm are ~2.1 blocks apart at 8 blocks out, so the arm can be walked through; the hit box top
 * is at floor + 1.175, which a double jump clears and a single jump does not reliably.
 */
public class SpinnerEntity extends KcEnemyEntity {
    public static final double MAX_HP = 80;
    public static final float SPIRAL_DAMAGE = 2.0f;
    public static final double SPIRAL_SPEED = 7; // blocks/s

    static final double TRIGGER_RANGE = 24;
    static final int ATTACK_TICKS = 80;
    private static final int REST_TICKS = 40;
    private static final int ARMS = 2;
    private static final int VOLLEY_INTERVAL = 3;
    private static final float DEGREES_PER_VOLLEY = 13f;
    private static final int SHOT_LIFETIME = 55; // ~36 live shots per Spinner, under the 40-per-player cap (director call)
    static final double SHOT_HEIGHT = 0.9;
    /** Shots appear just outside the body. */
    private static final double MUZZLE_RADIUS = 0.7;

    private float spiralAngle;
    private int direction = 1;

    public SpinnerEntity(EntityType<? extends SpinnerEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected String attackName() {
        return "spiral";
    }

    @Override
    protected boolean attackAnimLoops() {
        return true;
    }

    @Override
    public int telegraphDuration() {
        return EnemyTimings.SPINNER_SPIRAL_TELEGRAPH;
    }

    @Override
    public TelegraphShape telegraphShape() {
        return TelegraphShape.RING;
    }

    // ---------------------------------------------------------------- immovable

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }

    @Override
    public void aiStep() {
        // Any impulse added since the last tick (knockback, launch) is dropped before it can move the turret.
        // Gravity is kept so a Spinner spawned in the air settles on the floor.
        Vec3 v = getDeltaMovement();
        setDeltaMovement(0, Math.min(v.y, 0), 0);
        super.aiStep();
    }

    // ---------------------------------------------------------------- state machine

    @Override
    protected void tickState(EnemyState state, int ticks) {
        switch (state) {
            case IDLE -> {
                if (this.target != null && distanceToSqr(this.target) <= TRIGGER_RANGE * TRIGGER_RANGE) {
                    lockTelegraph(getYRot(), 0f, floorBelow());
                    setEnemyState(EnemyState.TELEGRAPH);
                    triggerAction("telegraph_spiral");
                    playEnemySound(SoundEvents.BEACON_ACTIVATE, 0.7f, 1.6f);
                }
            }
            case TELEGRAPH -> {
                if (ticks >= EnemyTimings.SPINNER_SPIRAL_TELEGRAPH) {
                    setEnemyState(EnemyState.ATTACK);
                    triggerAction("attack_spiral");
                }
            }
            case ATTACK -> {
                if ((ticks - 1) % VOLLEY_INTERVAL == 0) fireVolley();
                if (ticks >= ATTACK_TICKS) {
                    stopTriggeredAnim(CTRL_ACTION, "attack_spiral");
                    this.direction = -this.direction;
                    setEnemyState(EnemyState.RECOVER);
                }
            }
            case RECOVER -> {
                if (ticks >= REST_TICKS) setEnemyState(EnemyState.IDLE);
            }
            default -> setEnemyState(EnemyState.IDLE);
        }
    }

    private void fireVolley() {
        if (!(level() instanceof ServerLevel server)) return;
        double y = telegraphFloorY() + SHOT_HEIGHT;
        for (Vec3 dir : ProjectilePatterns.ring(ARMS, this.spiralAngle)) {
            Vec3 origin = new Vec3(getX() + dir.x * MUZZLE_RADIUS, y, getZ() + dir.z * MUZZLE_RADIUS);
            EnemyProjectiles.spawn(server, this, origin, dir, SPIRAL_SPEED, ProjectileColor.ORANGE, SPIRAL_DAMAGE,
                    KcIds.ATK_SPINNER_SPIRAL, SHOT_LIFETIME);
        }
        this.spiralAngle = (this.spiralAngle + DEGREES_PER_VOLLEY * this.direction) % 360f;
        if ((this.stateTicks - 1) % (VOLLEY_INTERVAL * 2) == 0) playEnemySound(SoundEvents.SHULKER_SHOOT, 0.35f, 1.9f);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("KcSpinDirection", this.direction);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.direction = tag.getInt("KcSpinDirection") < 0 ? -1 : 1;
    }
}
