package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.mod.Modifiers;
import com.killclaude.items.Tokens;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Fork: hops up to you and snaps twice at the white wedge in front of it, first with its left jaw and then with its right
 * (docs/ENEMIES.md §4). Dying, it becomes two halves with one jaw each, and those become nothing.
 */
public class ForkEntity extends KcEnemyEntity {
    public static final double MAX_HP = 36, HALF_HP = 14;
    public static final double MOVE_SPEED = 0.3, HALF_SPEED = 0.34;
    public static final float SNAP_DAMAGE = 2.4f, HALF_DAMAGE = 1.6f;
    public static final ResourceLocation ATTACK = KcIds.id("fork_snap");

    private static final float REACH = 2.7f, HALF_REACH = 2.1f;
    /** Half the angle in front of it. Each jaw of a whole one bites its own side and a little over the middle. */
    private static final float ANGLE = 55;
    private static final double OVER = 8;
    /** Feet this high are over its jaws. */
    private static final double TALL = 0.95;
    private static final int LEFT_TICK = 2, RIGHT_TICK = 8, ATTACK_TICKS = 12, HALF_TICKS = 6;
    private static final int REST_TICKS = 18, REST_MORE = 10;
    private static final int REPATH = 5;

    private final List<LivingEntity> halves = new ArrayList<>();
    private int restTicks = REST_TICKS;
    private int repathIn;

    public ForkEntity(EntityType<? extends ForkEntity> type, Level level) {
        super(type, level);
    }

    public boolean isHalf() {
        return getType() == EnemyEntities.FORK_HALF.get();
    }

    private float reach() {
        return isHalf() ? HALF_REACH : REACH;
    }

    @Override
    protected String attackName() {
        return "snap";
    }

    @Override
    protected boolean usesMoveAnim() {
        return true;
    }

    @Override
    public int telegraphDuration() {
        return EnemyTimings.FORK_SNAP_TELEGRAPH;
    }

    @Override
    public TelegraphShape telegraphShape() {
        return TelegraphShape.FAN;
    }

    @Override
    public float telegraphHalfWidth() {
        return ANGLE;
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
                stand();
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_snap");
            }
            case ATTACK -> {
                stand();
                if (ticks == LEFT_TICK) snap(isHalf() ? 0 : -1);
                if (ticks == RIGHT_TICK && !isHalf()) snap(1);
                if (ticks < (isHalf() ? HALF_TICKS : ATTACK_TICKS)) return;
                this.restTicks = REST_TICKS + this.random.nextInt(REST_MORE);
                setEnemyState(EnemyState.RECOVER);
            }
            case RECOVER -> {
                getNavigation().stop();
                if (ticks >= this.restTicks) setEnemyState(EnemyState.MOVE);
            }
            default -> setEnemyState(EnemyState.IDLE);
        }
    }

    private void stand() {
        getNavigation().stop();
        faceYaw(aimYaw());
        Vec3 v = getDeltaMovement();
        setDeltaMovement(v.x * 0.5, v.y, v.z * 0.5);
    }

    private void approach() {
        Player player = this.target;
        if (player == null) {
            setEnemyState(EnemyState.IDLE);
            return;
        }
        double dx = player.getX() - getX(), dz = player.getZ() - getZ(), away = Math.hypot(dx, dz);
        if (away < reach() - 0.6 && Math.abs(player.getY() - getY()) < 1.2 && onGround() && hasLineOfSight(player)) {
            getNavigation().stop();
            lockTelegraph(away < 0.01 ? getYRot() : yawOf(dx, dz), reach(), getY());
            setEnemyState(EnemyState.TELEGRAPH);
            triggerAction("telegraph_snap");
            playEnemySound(SoundEvents.PISTON_EXTEND, 0.5f, isHalf() ? 1.9f : 1.5f);
        } else if (away < 4 && hasLineOfSight(player)) {
            // The navigator stops within a block of its goal, just out of reach.
            getNavigation().stop();
            getMoveControl().setWantedPosition(player.getX(), player.getY(), player.getZ(), 1.0);
        } else if (--this.repathIn <= 0) {
            this.repathIn = REPATH;
            getNavigation().moveTo(player, 1.0);
        }
    }

    /** @param side -1 for its left jaw, 1 for its right, 0 for the only one */
    private void snap(int side) {
        playEnemySound(SoundEvents.TURTLE_EGG_CRACK, 1f, side > 0 ? 0.9f : 1.1f);
        for (Player player : level().players()) {
            if (!isValidTarget(player)) continue;
            Vec3 to = player.position().subtract(position());
            if (to.horizontalDistance() > reach() + 0.15 || to.y > TALL || to.y < -player.getBbHeight()) continue;
            double off = to.horizontalDistance() < 0.3 ? 0 : Mth.wrapDegrees(yawOf(to.x, to.z) - aimYaw());
            // Minecraft's yaw grows to the right.
            if (Math.abs(off) > ANGLE + 3 || side != 0 && off * side < -OVER) continue;
            Vec3 dir = dirOfYaw(aimYaw());
            Combat.api().damage(DamageEvent.of(this, player, ATTACK, DamageEvent.Kind.MELEE, isHalf() ? HALF_DAMAGE : SNAP_DAMAGE)
                    .knockback(new Vec3(dir.x * 0.25, 0.1, dir.z * 0.25)));
        }
    }

    // ---------------------------------------------------------------- two of it

    @Override
    public List<LivingEntity> heirs() {
        return this.halves;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (isHalf() || !this.halves.isEmpty() || !(level() instanceof ServerLevel server)) return;
        // As much tougher as the fight made the whole one. What a modifier added stays with it.
        double tougher = getTags().contains(Modifiers.STRONG) ? 1 : getMaxHealth() / MAX_HP;
        Vec3 dir = dirOfYaw(getYRot());
        for (int side = -1; side <= 1; side += 2) {
            ForkEntity half = EnemyEntities.FORK_HALF.get().create(server);
            if (half == null) continue;
            Vec3 out = new Vec3(-dir.z, 0, dir.x).scale(side);
            half.moveTo(getX() + out.x * 0.3, getY() + 0.1, getZ() + out.z * 0.3, getYRot(), 0);
            half.setDeltaMovement(out.x * 0.35, 0.3, out.z * 0.35);
            for (String tag : getTags()) if (!tag.equals(Modifiers.STRONG)) half.addTag(tag);
            var health = half.getAttribute(Attributes.MAX_HEALTH);
            if (health != null) health.setBaseValue(HALF_HP * tougher);
            half.setHealth(half.getMaxHealth());
            half.setNoAi(isNoAi());
            // A third each for the whole one and its halves. It drops its own after this.
            Tokens.share(this, half, side < 0 ? 1 / 3.0 : 0.5);
            if (server.addFreshEntity(half)) this.halves.add(half);
        }
        server.sendParticles(ParticleTypes.CRIT, getX(), getY() + 0.5, getZ(), 18, 0.1, 0.35, 0.1, 0.4);
        playEnemySound(SoundEvents.WOOD_BREAK, 1f, 1.4f);
    }
}
