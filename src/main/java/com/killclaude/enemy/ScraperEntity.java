package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.physics.Push;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * Scraper: a low plough that locks a line and runs it to the end (docs/ENEMIES.md §4). Its friends in the way fly aside and are
 * hurt, and a wall at the end leaves it dazed. Step off late, with a wall or a crowd behind you. The Hall Monitor's lesson, small.
 */
public class ScraperEntity extends KcEnemyEntity {
    public static final double MAX_HP = 45;
    public static final double MOVE_SPEED = 0.3;
    public static final float RAM_DAMAGE = 4f;
    public static final float FRIEND_DAMAGE = 8f;
    public static final double LENGTH = 14;
    public static final ResourceLocation ATTACK = KcIds.id("scraper_ram");
    public static final int DAZED_TICKS = 40;

    private static final double RAM_SPEED = 0.7;
    /** Crates and barrels in its way fly ahead of it. */
    private static final double SHOVE = 7, SHOVE_REACH = 1.8;
    private static final double HALF_WIDTH = 0.8;
    private static final double RANGE = 11, SHORTEST = 3;
    private static final double MAX_DY = 1.5;
    private static final int SKID_TICKS = 16;
    private static final int REPATH = 8;
    private static final RawAnimation ANIM_DAZED = RawAnimation.begin().thenLoop("dazed");

    private final Set<UUID> struck = new HashSet<>();
    private Vec3 from = Vec3.ZERO;
    private boolean blocked;
    private int readyAt;
    private int repathIn;

    public ScraperEntity(EntityType<? extends ScraperEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected String attackName() {
        return "ram";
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
        return state == EnemyState.STUNNED ? ANIM_DAZED : super.stateAnimation(state);
    }

    @Override
    public int telegraphDuration() {
        return EnemyTimings.SCRAPER_RAM_TELEGRAPH;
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
                if (ticks % 5 == 1) playEnemySound(SoundEvents.GRINDSTONE_USE, 0.5f, 0.7f + ticks * 0.03f);
                if (ticks < telegraphDuration()) return;
                this.struck.clear();
                this.from = position();
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_ram");
            }
            case ATTACK -> ram(ticks);
            case RECOVER -> {
                brake();
                if (ticks >= SKID_TICKS) rest();
            }
            case STUNNED -> {
                brake();
                if (ticks >= DAZED_TICKS) rest();
            }
            default -> setEnemyState(EnemyState.IDLE);
        }
    }

    private void rest() {
        this.readyAt = this.tickCount + 20 + this.random.nextInt(20);
        setEnemyState(EnemyState.MOVE);
    }

    private void approach() {
        Player player = this.target;
        if (player == null) {
            setEnemyState(EnemyState.IDLE);
            return;
        }
        double dx = player.getX() - getX(), dz = player.getZ() - getZ(), away = Math.hypot(dx, dz);
        if (this.tickCount >= this.readyAt && away < RANGE && Math.abs(player.getY() - getY()) < MAX_DY && onGround() && hasLineOfSight(player)) {
            float yaw = away < 0.01 ? getYRot() : yawOf(dx, dz);
            double length = clearWay(dirOfYaw(yaw));
            // Room for a run, and it reaches you: otherwise it looks for a better place.
            if (length >= SHORTEST && length >= away - 1) {
                getNavigation().stop();
                lockTelegraph(yaw, (float) length, getY());
                faceYaw(yaw);
                setEnemyState(EnemyState.TELEGRAPH);
                triggerAction("telegraph_ram");
                playEnemySound(SoundEvents.RAVAGER_AMBIENT, 0.6f, 1.7f);
                return;
            }
        }
        if (--this.repathIn <= 0) {
            this.repathIn = REPATH;
            // Right on top of you it can't run: it backs off to the side it stands on.
            if (away < SHORTEST && away > 0.01) getNavigation().moveTo(getX() - dx / away * 4, getY(), getZ() - dz / away * 4, 1.0);
            else if (away > RANGE - 3 || !hasLineOfSight(player)) getNavigation().moveTo(player, 1.0);
            else getNavigation().stop();
        }
        if (getNavigation().isDone()) faceYaw(yawOf(dx, dz));
    }

    /** How far it can run that way before a wall or an edge, at most {@link #LENGTH}. */
    private double clearWay(Vec3 dir) {
        this.blocked = false;
        double y = getY();
        for (double s = 0.5; s <= LENGTH; s += 0.5) {
            Vec3 at = position().add(dir.scale(s));
            double floor = findFloorY(at.x, y + maxUpStep() + 0.1, at.z, 1.8);
            if (Double.isNaN(floor)) return Math.max(0, s - 0.5);
            y = floor;
            AABB box = getDimensions(getPose()).makeBoundingBox(at.x, y + 0.05, at.z).deflate(0.1, 0, 0.1);
            if (!level().noBlockCollision(this, box)) {
                this.blocked = true;
                return s;
            }
        }
        return LENGTH;
    }

    private void ram(int ticks) {
        Vec3 dir = dirOfYaw(aimYaw());
        faceYaw(aimYaw());
        double gone = position().subtract(this.from).horizontalDistance();
        strike(dir);
        if (level() instanceof ServerLevel server) Push.cone(server, position().add(0, 0.5, 0), dir, SHOVE_REACH, 60, SHOVE, null);
        boolean stopped = ticks > 2 && this.horizontalCollision;
        if (stopped && gone > 0.5) {
            crash();
            return;
        }
        // At an edge it stops in time; at a wall it doesn't.
        if (gone >= telegraphLength() - (this.blocked ? 0 : RAM_SPEED) || stopped || ticks > 40) {
            if (this.blocked && gone >= telegraphLength() - RAM_SPEED) crash();
            else setEnemyState(EnemyState.RECOVER);
            return;
        }
        setDeltaMovement(dir.x * RAM_SPEED, getDeltaMovement().y, dir.z * RAM_SPEED);
        if (level() instanceof ServerLevel server && ticks % 2 == 0) server.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.1, getZ(), 2, 0.4, 0.05, 0.4, 0.02);
        if (ticks % 4 == 1) playEnemySound(SoundEvents.RAVAGER_STEP, 0.8f, 1.4f);
    }

    /** Everything on its blade, friend or not. Off the line, so that nobody is carried along. */
    private void strike(Vec3 dir) {
        for (LivingEntity near : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().expandTowards(dir.scale(RAM_SPEED + 0.6)).inflate(0.4), e -> e != this && e.isAlive())) {
            boolean player = near instanceof Player;
            if (player ? !isValidTarget((Player) near) : !(near instanceof KcEnemyEntity)) continue;
            if (this.struck.contains(near.getUUID())) continue;
            Vec3 to = near.position().subtract(position());
            double ahead = to.x * dir.x + to.z * dir.z, side = to.x * dir.z - to.z * dir.x;
            if (ahead < -0.4 || ahead > RAM_SPEED + 0.9 || Math.abs(side) > HALF_WIDTH + (player ? 0.15 : near.getBbWidth() * 0.5)) continue;
            this.struck.add(near.getUUID());
            Vec3 off = new Vec3(dir.z, 0, -dir.x).scale(side < 0 ? -0.5 : 0.5).add(dir.scale(0.35));
            boolean light = near instanceof KcEnemy enemy && enemy.isLaunchable();
            DamageEvent hit = DamageEvent.of(this, near, ATTACK, DamageEvent.Kind.MELEE, player ? RAM_DAMAGE : FRIEND_DAMAGE)
                    .knockback(player || light ? off.add(0, light ? 0.55 : 0.35, 0) : off.scale(0.3));
            Combat.api().damage(player ? hit : hit.noCrit().proc(0, 1));
        }
    }

    private void crash() {
        setDeltaMovement(dirOfYaw(aimYaw()).scale(-0.25).add(0, 0.2, 0));
        setEnemyState(EnemyState.STUNNED);
        playEnemySound(SoundEvents.ANVIL_LAND, 0.6f, 1.5f);
        if (level() instanceof ServerLevel server) {
            Vec3 nose = getBoundingBox().getCenter().add(dirOfYaw(aimYaw()).scale(0.8));
            server.sendParticles(ParticleTypes.CRIT, nose.x, nose.y, nose.z, 14, 0.3, 0.3, 0.3, 0.3);
        }
    }

    private void brake() {
        Vec3 v = getDeltaMovement();
        setDeltaMovement(v.x * 0.6, v.y, v.z * 0.6);
    }
}
