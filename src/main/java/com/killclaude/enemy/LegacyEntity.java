package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.ProjectileColor;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Legacy: a huge old machine that comes slowly and never stops coming (docs/ENEMIES.md §4). Both fists hit the floor round it
 * and a low blue wave runs out. One jump clears both, and then its fists are stuck. Whoever of its friends stands there is flat.
 */
public class LegacyEntity extends KcEnemyEntity {
    public static final double MAX_HP = 170;
    public static final double MOVE_SPEED = 0.15;
    public static final float SLAM_DAMAGE = 5f, WAVE_DAMAGE = 2.4f;
    public static final float FRIEND_DAMAGE = 30f;
    public static final float RADIUS = 4;
    public static final ResourceLocation SLAM = KcIds.id("legacy_slam"), WAVE = KcIds.id("legacy_wave");
    /** From the fists landing to the first of them coming free. */
    public static final int SLAM_TICK = 3, FREE_TICK = 33;

    private static final double REACH = 3.4;
    private static final int SLAM_TICKS = 40;
    private static final int REST = 30;
    private static final int SHOTS = 24;
    private static final double WAVE_SPEED = 7;
    private static final int WAVE_TICKS = 26;
    /** Feet this far off the floor are over it. */
    private static final double OVER = 0.45;
    private static final int REPATH = 10;

    private int readyAt;
    private int repathIn;

    public LegacyEntity(EntityType<? extends LegacyEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected String attackName() {
        return "slam";
    }

    @Override
    protected boolean usesMoveAnim() {
        return true;
    }

    @Override
    public int telegraphDuration() {
        return EnemyTimings.LEGACY_SLAM_TELEGRAPH;
    }

    /** All the way round. */
    @Override
    public TelegraphShape telegraphShape() {
        return TelegraphShape.FAN;
    }

    @Override
    public float telegraphHalfWidth() {
        return 180;
    }

    @Override
    public float maxUpStep() {
        return 1.1f;
    }

    @Override
    protected void tickState(EnemyState state, int ticks) {
        switch (state) {
            case IDLE -> {
                getNavigation().stop();
                if (this.target != null) setEnemyState(EnemyState.MOVE);
            }
            case MOVE -> approach();
            case TELEGRAPH -> {
                getNavigation().stop();
                faceYaw(aimYaw());
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_slam");
            }
            case ATTACK -> {
                faceYaw(aimYaw());
                if (ticks == SLAM_TICK) slam();
                if (ticks < SLAM_TICKS) return;
                this.readyAt = this.tickCount + REST;
                setEnemyState(EnemyState.MOVE);
            }
            default -> setEnemyState(EnemyState.IDLE);
        }
    }

    private void approach() {
        Player player = this.target;
        if (player == null) {
            setEnemyState(EnemyState.IDLE);
            return;
        }
        double dx = player.getX() - getX(), dz = player.getZ() - getZ(), away = Math.hypot(dx, dz);
        if (this.tickCount >= this.readyAt && away < REACH && Math.abs(player.getY() - getY()) < 3 && onGround()) {
            getNavigation().stop();
            float yaw = away < 0.01 ? getYRot() : yawOf(dx, dz);
            lockTelegraph(yaw, RADIUS, getY());
            faceYaw(yaw);
            setEnemyState(EnemyState.TELEGRAPH);
            triggerAction("telegraph_slam");
            playEnemySound(SoundEvents.IRON_GOLEM_REPAIR, 1.2f, 0.5f);
            return;
        }
        if (this.tickCount % 14 == 0 && !getNavigation().isDone()) playEnemySound(SoundEvents.IRON_GOLEM_STEP, 1f, 0.6f);
        if (--this.repathIn <= 0) {
            this.repathIn = REPATH;
            if (away > REACH - 0.4) getNavigation().moveTo(player, 1.0);
            else getNavigation().stop();
        }
        if (getNavigation().isDone()) faceYaw(yawOf(dx, dz));
    }

    private void slam() {
        if (!(level() instanceof ServerLevel server)) return;
        double floor = telegraphFloorY();
        for (LivingEntity near : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RADIUS, 1, RADIUS), e -> e != this && e.isAlive())) {
            boolean player = near instanceof Player;
            if (player ? !isValidTarget((Player) near) : !(near instanceof KcEnemyEntity)) continue;
            Vec3 off = near.position().subtract(position());
            double height = near.getY() - floor;
            if (off.horizontalDistance() > RADIUS + 0.15 || height > OVER || height < -1) continue;
            Vec3 out = off.horizontalDistance() < 0.01 ? dirOfYaw(aimYaw()) : new Vec3(off.x, 0, off.z).normalize();
            boolean light = near instanceof KcEnemy enemy && enemy.isLaunchable();
            DamageEvent hit = DamageEvent.of(this, near, SLAM, DamageEvent.Kind.AREA, player ? SLAM_DAMAGE : FRIEND_DAMAGE)
                    .knockback(player || light ? out.scale(0.6).add(0, 0.45, 0) : Vec3.ZERO);
            Combat.api().damage(player ? hit : hit.noCrit().proc(0, 1));
        }
        // It starts under the slam's rim: one jump is over both.
        Vec3 from = new Vec3(getX(), floor + 0.2, getZ());
        for (Vec3 way : ProjectilePatterns.ring(SHOTS, aimYaw())) {
            EnemyProjectiles.spawn(server, this, from.add(way.scale(RADIUS - 1)), way, WAVE_SPEED, ProjectileColor.BLUE, WAVE_DAMAGE, WAVE, WAVE_TICKS, true);
        }
        server.sendParticles(ParticleTypes.POOF, getX(), floor + 0.1, getZ(), 40, RADIUS * 0.5, 0.05, RADIUS * 0.5, 0.05);
        playEnemySound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.4f, 0.7f);
    }
}
