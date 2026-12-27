package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi;
import com.killclaude.combat.DamageEvent;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * Drift, from Cold Storage: a tin penguin that drops on its belly and slides along a line, off a wall once (docs/ENEMIES.md §4).
 * Then it lies there. Whoever hits it on its way sends it into its friends.
 */
public class DriftEntity extends KcEnemyEntity {
    public static final double MAX_HP = 14;
    public static final double MOVE_SPEED = 0.2;
    public static final float SLIDE_DAMAGE = 2.4f;
    public static final double LENGTH = 12;
    public static final ResourceLocation ATTACK = KcIds.id("drift_slide");
    public static final int LYING_TICKS = 30;

    private static final double SPEED = 0.6, TURNED_SPEED = 0.85;
    private static final double HALF_WIDTH = 0.5, RANGE = 9, SHORTEST = 2.5, MAX_DY = 1.5;
    private static final int REST = 24, REST_MORE = 24, REPATH = 8;
    private static final RawAnimation LYING = RawAnimation.begin().thenLoop("lying");

    private @Nullable Slide slide;
    private int readyAt, repathIn;

    public DriftEntity(EntityType<? extends DriftEntity> type, Level level) {
        super(type, level);
        this.readyAt = this.random.nextInt(REST);
    }

    static void init() {
        Combat.api().registerTrigger(CombatApi.TriggerType.ON_DAMAGE_TAKEN, ctx -> {
            if (!(ctx.owner() instanceof DriftEntity drift) || drift.slide == null || ctx.damage() == null || ctx.damage().cancelled) return;
            DamageEvent hit = ctx.damage();
            if (!(hit.attacker instanceof Player by) || hit.kind == DamageEvent.Kind.STATUS) return;
            Vec3 way = drift.position().subtract(by.position()).multiply(1, 0, 1);
            drift.slide = new Slide(drift, way.lengthSqr() < 0.01 ? drift.slide.dir().scale(-1) : way, TURNED_SPEED, LENGTH, 1, true, by);
            drift.playEnemySound(SoundEvents.ANVIL_LAND, 0.4f, 1.8f);
        });
    }

    @Override
    public boolean slidesByItself() {
        return this.slide != null && isAlive();
    }

    @Override
    protected String attackName() {
        return "slide";
    }

    @Override
    protected boolean attackAnimLoops() {
        return true;
    }

    @Override
    protected boolean usesMoveAnim() {
        return true;
    }

    @Override
    protected @Nullable RawAnimation stateAnimation(EnemyState state) {
        return state == EnemyState.STUNNED ? LYING : super.stateAnimation(state);
    }

    @Override
    public int telegraphDuration() {
        return EnemyTimings.DRIFT_SLIDE_TELEGRAPH;
    }

    @Override
    public TelegraphShape telegraphShape() {
        return TelegraphShape.LINE;
    }

    @Override
    public float telegraphHalfWidth() {
        return (float) HALF_WIDTH;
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
                brake();
                faceYaw(aimYaw());
                if (ticks < telegraphDuration()) return;
                this.slide = new Slide(this, dirOfYaw(aimYaw()), SPEED, LENGTH, 1, false, null);
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_slide");
                playEnemySound(SoundEvents.PLAYER_HURT_FREEZE, 0.6f, 1.5f);
            }
            case ATTACK -> slide();
            case STUNNED -> {
                brake();
                if (ticks < LYING_TICKS) return;
                this.readyAt = this.tickCount + REST + this.random.nextInt(REST_MORE);
                setEnemyState(EnemyState.MOVE);
            }
            default -> setEnemyState(EnemyState.IDLE);
        }
    }

    private void slide() {
        if (this.slide == null || !onGround() && getDeltaMovement().y < -0.6) {
            lie();
            return;
        }
        Slide.Step step = this.slide.step(this, ATTACK);
        if (step == Slide.Step.BUMPED || step == Slide.Step.DONE) {
            lie();
            return;
        }
        if (step == Slide.Step.BOUNCED) playEnemySound(SoundEvents.COPPER_HIT, 0.9f, 1.3f);
        Vec3 dir = this.slide.dir();
        faceYaw(yawOf(dir.x, dir.z));
        // Sent off by a player, it hurts its friends and no player.
        if (!this.slide.sent) strike(dir);
        if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.1, getZ(), 1, 0.2, 0.05, 0.2, 0.01);
    }

    private void strike(Vec3 dir) {
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().expandTowards(dir.scale(SPEED)).inflate(0.1))) {
            if (!isValidTarget(player) || !this.slide.strikes(player.getUUID())) continue;
            Vec3 to = player.position().subtract(position());
            double side = to.x * dir.z - to.z * dir.x;
            // Off its line, so that nobody is carried along.
            Vec3 off = new Vec3(dir.z, 0, -dir.x).scale(side < 0 ? -0.35 : 0.35);
            Combat.api().damage(DamageEvent.of(this, player, ATTACK, DamageEvent.Kind.MELEE, SLIDE_DAMAGE).knockback(off.add(0, 0.3, 0)));
        }
    }

    private void lie() {
        this.slide = null;
        stopTriggeredAnim(CTRL_ACTION, "attack_slide");
        setEnemyState(EnemyState.STUNNED);
        playEnemySound(SoundEvents.COPPER_FALL, 0.8f, 1.2f);
    }

    private void approach() {
        Player player = this.target;
        if (player == null) {
            setEnemyState(EnemyState.IDLE);
            return;
        }
        double dx = player.getX() - getX(), dz = player.getZ() - getZ(), away = Math.hypot(dx, dz);
        if (this.tickCount >= this.readyAt && away < RANGE && away > 0.01 && Math.abs(player.getY() - getY()) < MAX_DY && onGround() && hasLineOfSight(player)) {
            float yaw = yawOf(dx, dz);
            double length = clearWay(dirOfYaw(yaw));
            if (length >= SHORTEST && length >= away - 0.5) {
                lockTelegraph(yaw, (float) length, getY());
                faceYaw(yaw);
                setEnemyState(EnemyState.TELEGRAPH);
                triggerAction("telegraph_slide");
                playEnemySound(SoundEvents.COPPER_STEP, 1f, 1.7f);
                return;
            }
        }
        if (--this.repathIn <= 0) {
            this.repathIn = REPATH;
            if (away < SHORTEST && away > 0.01) getNavigation().moveTo(getX() - dx / away * 4, getY(), getZ() - dz / away * 4, 1.0);
            else if (away > RANGE - 3 || !hasLineOfSight(player)) getNavigation().moveTo(player, 1.0);
            else getNavigation().stop();
        }
        if (getNavigation().isDone()) faceYaw(yawOf(dx, dz));
    }

    /** As far as the line is drawn: to a wall, off which it comes back, or an edge. On ice it can't stop there, and goes over. */
    private double clearWay(Vec3 dir) {
        double y = getY();
        for (double s = 0.5; s <= LENGTH; s += 0.5) {
            Vec3 at = position().add(dir.scale(s));
            double floor = findFloorY(at.x, y + maxUpStep() + 0.1, at.z, 1.8);
            if (Double.isNaN(floor)) return s - 0.5;
            y = floor;
            if (!level().noBlockCollision(this, getDimensions(getPose()).makeBoundingBox(at.x, y + 0.05, at.z).deflate(0.1, 0, 0.1))) return s;
        }
        return LENGTH;
    }

    private void brake() {
        Vec3 v = getDeltaMovement();
        setDeltaMovement(v.x * 0.6, v.y, v.z * 0.6);
    }
}
