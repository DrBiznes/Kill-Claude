package com.killclaude.enemy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Crawler: finds a wall by itself, climbs it and throws webs onto the floor under you (docs/ENEMIES.md §4). A web only slows,
 * which makes everyone else dangerous. A hit brings it down, and it lies on its back for a moment. Without a wall it stays on the floor.
 */
public class CrawlerEntity extends KcEnemyEntity {
    public static final double MAX_HP = 20;
    public static final double MOVE_SPEED = 0.28;

    /** How high it hangs over your floor: a jump and a sword still reach it. */
    private static final double HANG = 2.7, SEARCH_STEP = 3;
    private static final int SEARCH = 4;
    private static final double CLIMB_SPEED = 0.13;
    /** From its middle to the wall. */
    private static final double GRIP = 0.5;
    private static final double RANGE = 17, NEAR = 4;
    private static final int EVERY = 100, EVERY_MORE = 30;
    private static final int SPIT_TICK = 2, ATTACK_TICKS = 8, ON_BACK_TICKS = 30, TIRED_TICKS = 60;
    /** A wall it can't get to in this time isn't worth it. */
    private static final int GIVE_UP_TICKS = 160;
    private static final int LOOK_EVERY = 20;

    /** The way to the wall it hangs on, as a {@link Direction}, or -1 on the floor. */
    private static final EntityDataAccessor<Byte> DATA_WALL = SynchedEntityData.defineId(CrawlerEntity.class, EntityDataSerializers.BYTE);

    private @Nullable Vec3 foot;
    private @Nullable Direction footWall;
    private @Nullable PatchEntity web;
    private int lookAt, readyAt = 40, climbAt, giveUpAt;

    public CrawlerEntity(EntityType<? extends CrawlerEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_WALL, (byte) -1);
    }

    public @Nullable Direction wall() {
        byte wall = this.entityData.get(DATA_WALL);
        return wall < 0 ? null : Direction.from3DDataValue(wall);
    }

    /** Fallen off, legs in the air. */
    public boolean isOnItsBack() {
        return getEnemyState() == EnemyState.STUNNED;
    }

    private void hold(@Nullable Direction wall) {
        this.entityData.set(DATA_WALL, (byte) (wall == null ? -1 : wall.get3DDataValue()));
        setNoGravity(wall != null);
        this.foot = null;
    }

    @Override
    protected String attackName() {
        return "web";
    }

    @Override
    protected boolean usesMoveAnim() {
        return true;
    }

    @Override
    public int telegraphDuration() {
        return EnemyTimings.CRAWLER_WEB_TELEGRAPH;
    }

    @Override
    protected void tickState(EnemyState state, int ticks) {
        if (wall() != null && !gripped(wall())) letGo();
        switch (state) {
            case IDLE -> {
                getNavigation().stop();
                hang(Vec3.ZERO);
                if (this.target != null) setEnemyState(EnemyState.MOVE);
            }
            case MOVE -> prowl();
            case TELEGRAPH -> {
                getNavigation().stop();
                hang(Vec3.ZERO);
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_web");
            }
            case ATTACK -> {
                hang(Vec3.ZERO);
                if (ticks == SPIT_TICK) spit();
                if (ticks < ATTACK_TICKS) return;
                this.readyAt = this.tickCount + EVERY + this.random.nextInt(EVERY_MORE);
                setEnemyState(EnemyState.MOVE);
            }
            case STUNNED -> {
                if (ticks < ON_BACK_TICKS) return;
                this.climbAt = this.tickCount + TIRED_TICKS;
                setEnemyState(EnemyState.MOVE);
            }
            default -> setEnemyState(EnemyState.IDLE);
        }
    }

    private void prowl() {
        Player player = this.target;
        if (player == null) {
            setEnemyState(EnemyState.IDLE);
            return;
        }
        double away = position().subtract(player.position()).horizontalDistance();
        if (this.tickCount >= this.readyAt && away < RANGE && hasLineOfSight(player) && (wall() != null || onGround())) {
            aim(player);
            return;
        }
        Direction wall = wall();
        if (wall != null) {
            climb(player, wall);
            return;
        }
        if (this.tickCount >= this.lookAt) {
            this.lookAt = this.tickCount + LOOK_EVERY;
            if (this.foot != null && this.tickCount > this.giveUpAt) {
                this.foot = null;
                this.climbAt = this.tickCount + TIRED_TICKS;
            }
            if (this.foot == null && this.tickCount >= this.climbAt) look(player);
            Vec3 goal = this.foot;
            if (goal != null) getNavigation().moveTo(goal.x, goal.y, goal.z, 1.0);
            else if (away > RANGE - 4 || !hasLineOfSight(player)) getNavigation().moveTo(player, 1.0);
            else if (away < NEAR) getNavigation().moveTo(getX() * 2 - player.getX(), getY(), getZ() * 2 - player.getZ(), 1.0);
            else getNavigation().stop();
        }
        if (this.foot == null || this.footWall == null) return;
        if (gripped(this.footWall)) {
            getNavigation().stop();
            hold(this.footWall);
            playEnemySound(SoundEvents.SPIDER_STEP, 0.8f, 1.5f);
        } else if (getNavigation().isDone() && position().distanceTo(this.foot) < 1.6) {
            getMoveControl().setWantedPosition(this.foot.x + this.footWall.getStepX(), this.foot.y, this.foot.z + this.footWall.getStepZ(), 1.0);
        }
    }

    // ---------------------------------------------------------------- walls

    private boolean gripped(Direction wall) {
        return wallAt(getBoundingBox().getCenter(), wall, GRIP + getBbWidth() * 0.35) != null;
    }

    private @Nullable BlockHitResult wallAt(Vec3 from, Direction way, double far) {
        BlockHitResult hit = level().clip(new ClipContext(from, from.add(Vec3.atLowerCornerOf(way.getNormal()).scale(far)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        // Blocks of the world only. A wall that moves away is no wall to hang on.
        return hit.getType() == HitResult.Type.MISS || hit.getDirection() != way.getOpposite() || hit.getBlockPos().distToCenterSqr(from) > (far + 2) * (far + 2)
                || level().getBlockState(hit.getBlockPos()).isAir() ? null : hit;
    }

    /** The nearest wall that is high enough, with a little for one that is near the player too. Looks from many places round it, or it would miss every pillar. */
    private void look(Player player) {
        double best = Double.MAX_VALUE;
        for (int x = -SEARCH; x <= SEARCH; x++) {
            for (int z = -SEARCH; z <= SEARCH; z++) {
                Vec3 low = position().add(x * SEARCH_STEP, 0.6, z * SEARCH_STEP), high = low.add(0, HANG, 0);
                BlockPos at = BlockPos.containing(low);
                if (!level().getBlockState(at).getCollisionShape(level(), at).isEmpty()) continue;
                for (Direction way : Direction.Plane.HORIZONTAL) {
                    BlockHitResult hit = wallAt(low, way, SEARCH_STEP), above = wallAt(high, way, SEARCH_STEP);
                    if (hit == null || above == null || Math.abs(hit.getLocation().distanceTo(low) - above.getLocation().distanceTo(high)) > 0.3) continue;
                    Vec3 foot = hit.getLocation().subtract(Vec3.atLowerCornerOf(way.getNormal()).scale(GRIP)).add(0, -0.6, 0);
                    double toPlayer = foot.distanceTo(player.position()), cost = foot.distanceTo(position()) + toPlayer * 0.7;
                    if (toPlayer > RANGE || toPlayer < NEAR || cost >= best) continue;
                    best = cost;
                    this.foot = foot;
                    this.footWall = way;
                }
            }
        }
        this.giveUpAt = this.tickCount + GIVE_UP_TICKS;
        // Nothing near: it doesn't ask again at once.
        if (this.foot == null) this.climbAt = this.tickCount + TIRED_TICKS;
    }

    /** Up to its height, and along the wall to where it isn't right over the player. */
    private void climb(Player player, Direction wall) {
        double up = player.getY() + HANG - getY();
        Direction side = wall.getClockWise();
        double off = (player.getX() - getX()) * side.getStepX() + (player.getZ() - getZ()) * side.getStepZ();
        // Each has a place of its own, a few steps to one side.
        double along = off + ((getId() & 1) == 0 ? 3 : -3);
        Vec3 way = new Vec3(side.getStepX() * Mth.clamp(along * 0.15, -1, 1), Mth.clamp(up * 0.5, -1, 1), side.getStepZ() * Mth.clamp(along * 0.15, -1, 1));
        // Round a corner or over the top there is nothing to hold on to.
        Vec3 next = getBoundingBox().getCenter().add(way.scale(0.6));
        if (wallAt(next, wall, GRIP + 0.4) == null) way = new Vec3(0, way.y, 0);
        if (wallAt(getBoundingBox().getCenter().add(0, way.y * 0.6, 0), wall, GRIP + 0.4) == null) way = new Vec3(way.x, 0, way.z);
        hang(way);
    }

    /** Stays on the wall, going this way along it. */
    private void hang(Vec3 way) {
        Direction wall = wall();
        if (wall == null) return;
        setDeltaMovement(way.scale(CLIMB_SPEED).add(Vec3.atLowerCornerOf(wall.getNormal()).scale(0.05)));
        faceYaw(wall.getOpposite().toYRot());
    }

    private void letGo() {
        hold(null);
        if (this.web != null) this.web.discard();
        this.web = null;
        setEnemyState(EnemyState.STUNNED);
        getNavigation().stop();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean applied = super.hurt(source, amount);
        Direction wall = wall();
        if (applied && !level().isClientSide && wall != null && isAlive()) {
            letGo();
            setDeltaMovement(Vec3.atLowerCornerOf(wall.getOpposite().getNormal()).scale(0.2).add(0, 0.1, 0));
            playEnemySound(SoundEvents.SPIDER_HURT, 0.7f, 1.7f);
        }
        return applied;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide) hold(null);
    }

    // ---------------------------------------------------------------- the web

    private void aim(Player player) {
        getNavigation().stop();
        this.web = PatchEntity.place(PatchEntity.Kind.WEB, this, player.position());
        if (this.web == null) {
            this.readyAt = this.tickCount + 20;
            return;
        }
        if (wall() == null) faceYaw(yawOf(player.getX() - getX(), player.getZ() - getZ()));
        lockTelegraph(getYRot(), 0, getY());
        setEnemyState(EnemyState.TELEGRAPH);
        triggerAction("telegraph_web");
        playEnemySound(SoundEvents.SPIDER_AMBIENT, 0.6f, 1.8f);
    }

    /** The circle is there already. This is what flies to it. */
    private void spit() {
        if (this.web == null || !(level() instanceof ServerLevel server)) return;
        Vec3 from = getBoundingBox().getCenter(), to = this.web.position();
        double far = from.distanceTo(to);
        for (double s = 0.5; s < far; s += 0.5) {
            Vec3 at = from.lerp(to, s / far);
            server.sendParticles(ParticleTypes.SPIT, at.x, at.y, at.z, 1, 0.03, 0.03, 0.03, 0);
        }
        playEnemySound(SoundEvents.LLAMA_SPIT, 0.9f, 1.3f);
        this.web = null;
    }
}
