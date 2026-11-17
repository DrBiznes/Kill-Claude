package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Token: small swarmer, teaches area damage. Scuttles to a personal slot around the target so a
 * swarm arrives as a loose arc rather than one stacked blob, then bites.
 *
 * Bite: within {@value #BITE_TRIGGER_RANGE} blocks -> stop, lock direction, telegraph_bite for
 * {@link EnemyTimings#TOKEN_BITE_TELEGRAPH} ticks -> short lunge along the locked direction. The lunge
 * hits whoever it actually touches during its first {@value #LUNGE_HIT_TICKS} ticks, so stepping back,
 * sidestepping or being airborne above it all dodge.
 */
public class TokenEntity extends KcEnemyEntity {
    public static final double MAX_HP = 12;
    /** Mob ground speed is about 44 * attr^2 blocks/s: 0.34 -> ~5.1 b/s (player walk 4.3, sprint 5.6). */
    public static final double MOVE_SPEED = 0.34;
    public static final float BITE_DAMAGE = 1.6f;

    static final double BITE_TRIGGER_RANGE = 1.8;
    private static final double BITE_TRIGGER_MAX_DY = 1.2;
    /** Horizontal distance between Token and player centres that counts as a bite. */
    private static final double BITE_HIT_RADIUS = 0.75;
    /** Player feet this far above the Token's feet are out of reach (a timed jump clears it). */
    private static final double BITE_HIT_MAX_DY = 0.8;
    /** Blocks/tick at lunge start; with air drag the Token covers ~1.2 blocks in the 3 hit ticks (reach ~2.0 from the origin). */
    private static final double LUNGE_SPEED = 0.45;
    private static final double LUNGE_HOP = 0.1;
    static final int LUNGE_HIT_TICKS = 3;
    private static final int ATTACK_TICKS = 6;
    private static final int RECOVER_TICKS = 15;
    private static final int RECOVER_JITTER = 6;
    private static final int REPATH_INTERVAL = 5;
    /** Distance from the target at which a Token wants to stand. */
    private static final double SLOT_RADIUS = 1.3;
    /** Inside this distance a Token steers straight at its slot instead of pathfinding. */
    private static final double DIRECT_STEER_RANGE = 4.0;

    private boolean biteLanded;
    private int recoverTicks = RECOVER_TICKS;
    private int repathIn;

    public TokenEntity(EntityType<? extends TokenEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected String attackName() {
        return "bite";
    }

    @Override
    protected boolean usesMoveAnim() {
        return true;
    }

    @Override
    public int telegraphDuration() {
        return EnemyTimings.TOKEN_BITE_TELEGRAPH;
    }

    @Override
    public boolean isLaunchable() {
        return true;
    }

    @Override
    protected void tickState(EnemyState state, int ticks) {
        switch (state) {
            case IDLE -> {
                getNavigation().stop();
                if (this.target != null) {
                    this.repathIn = 0;
                    setEnemyState(EnemyState.MOVE);
                }
            }
            case MOVE -> tickMove();
            case TELEGRAPH -> {
                holdStill();
                faceYaw(aimYaw());
                if (ticks >= EnemyTimings.TOKEN_BITE_TELEGRAPH) startLunge();
            }
            case ATTACK -> {
                faceYaw(aimYaw());
                if (!this.biteLanded && ticks <= LUNGE_HIT_TICKS) tryBite();
                if (ticks >= ATTACK_TICKS) {
                    this.recoverTicks = RECOVER_TICKS + this.random.nextInt(RECOVER_JITTER + 1);
                    setEnemyState(EnemyState.RECOVER);
                }
            }
            case RECOVER -> {
                getNavigation().stop();
                if (ticks >= this.recoverTicks) setEnemyState(this.target != null ? EnemyState.MOVE : EnemyState.IDLE);
            }
            default -> setEnemyState(EnemyState.IDLE);
        }
    }

    private void tickMove() {
        Player player = this.target;
        if (player == null) {
            setEnemyState(EnemyState.IDLE);
            return;
        }
        double dx = player.getX() - getX();
        double dz = player.getZ() - getZ();
        double distSqr = dx * dx + dz * dz;
        if (distSqr <= BITE_TRIGGER_RANGE * BITE_TRIGGER_RANGE && Math.abs(player.getY() - getY()) <= BITE_TRIGGER_MAX_DY
                && onGround() && hasLineOfSight(player)) {
            startTelegraph(dx, dz);
            return;
        }
        // Personal slot: on the Token's own side of the target, fanned out by an id-based offset of up to +-40 degrees.
        double approach = Mth.atan2(-dz, -dx);
        double offset = Math.toRadians(Math.floorMod(getId() * 37, 81) - 40);
        double angle = approach + offset;
        double slotX = player.getX() + Math.cos(angle) * SLOT_RADIUS;
        double slotZ = player.getZ() + Math.sin(angle) * SLOT_RADIUS;
        if (distSqr <= DIRECT_STEER_RANGE * DIRECT_STEER_RANGE && hasLineOfSight(player)) {
            // Final approach: the path navigator stops within a block of its goal, which can leave a Token
            // idling just outside bite range forever. Steer straight at the slot instead (set every tick).
            getNavigation().stop();
            getMoveControl().setWantedPosition(slotX, player.getY(), slotZ, 1.0);
        } else if (--this.repathIn <= 0) {
            this.repathIn = REPATH_INTERVAL;
            getNavigation().moveTo(slotX, player.getY(), slotZ, 1.0);
        }
    }

    private void startTelegraph(double dx, double dz) {
        getNavigation().stop();
        float yaw = (dx * dx + dz * dz) < 1.0e-6 ? getYRot() : yawOf(dx, dz);
        lockTelegraph(yaw, 0f, getY());
        faceYaw(yaw);
        setEnemyState(EnemyState.TELEGRAPH);
        triggerAction("telegraph_bite");
        playEnemySound(SoundEvents.AMETHYST_BLOCK_HIT, 0.5f, 1.8f);
    }

    private void startLunge() {
        Vec3 dir = dirOfYaw(aimYaw());
        setDeltaMovement(dir.x * LUNGE_SPEED, LUNGE_HOP, dir.z * LUNGE_SPEED);
        this.hasImpulse = true;
        this.biteLanded = false;
        setEnemyState(EnemyState.ATTACK);
        triggerAction("attack_bite");
    }

    private void tryBite() {
        Vec3 dir = dirOfYaw(aimYaw());
        for (Player player : level().players()) {
            if (!isValidTarget(player)) continue;
            double dx = player.getX() - getX();
            double dz = player.getZ() - getZ();
            if (dx * dx + dz * dz > BITE_HIT_RADIUS * BITE_HIT_RADIUS) continue;
            double dy = player.getY() - getY();
            if (dy > BITE_HIT_MAX_DY || dy < -player.getBbHeight()) continue;
            this.biteLanded = true;
            Combat.api().damage(DamageEvent.of(this, player, KcIds.ATK_TOKEN_BITE, DamageEvent.Kind.MELEE, BITE_DAMAGE)
                    .knockback(new Vec3(dir.x * 0.3, 0.1, dir.z * 0.3)));
            return;
        }
    }

    private void holdStill() {
        getNavigation().stop();
        Vec3 v = getDeltaMovement();
        setDeltaMovement(v.x * 0.5, v.y, v.z * 0.5);
    }
}
