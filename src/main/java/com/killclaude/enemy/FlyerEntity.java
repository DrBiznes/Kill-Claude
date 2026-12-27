package com.killclaude.enemy;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What small flying enemies share, and only the plumbing: gliding to a point round whatever is in the way, and flying off
 * when something hits them. What they do is each one's own.
 */
public abstract class FlyerEntity extends KcEnemyEntity {
    /** After a hit it flies on for this long before it steers again, or no throw would show. */
    private static final int FLUNG_TICKS = 14;
    private static final double FLUNG_DRAG = 0.92;
    /** A push this strong, in blocks a tick, is a throw. */
    private static final double THROWN = 0.12;
    private static final int REPATH = 20;

    private @Nullable Vec3 goal;
    private double speed;
    private Vec3 own = Vec3.ZERO;
    private int flung;
    private @Nullable Path path;
    private int repathAt;
    /** Where the player it is after last stood: a jump doesn't lift the whole flock. */
    private double footing = Double.NaN;

    protected FlyerEntity(EntityType<? extends FlyerEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation out = new FlyingPathNavigation(this, level);
        out.setCanOpenDoors(false);
        return out;
    }

    /** Glide there, at most this many blocks a tick. Holds until it is told something else. */
    protected final void glideTo(Vec3 goal, double speed) {
        this.goal = goal;
        this.speed = speed;
    }

    protected final void hover() {
        this.goal = null;
    }

    /** It was thrown and hasn't caught itself yet. */
    public final boolean isFlung() {
        return this.flung > 0;
    }

    /** Height of the ground the player stands on, or last stood on. */
    protected final double footing(Player player) {
        if (player.onGround() || Double.isNaN(this.footing) || player.getY() < this.footing || player.getY() > this.footing + 4) this.footing = player.getY();
        return this.footing;
    }

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance()) {
            Vec3 now = getDeltaMovement();
            if (now.distanceToSqr(this.own) > THROWN * THROWN) this.flung = FLUNG_TICKS;
            Vec3 next;
            if (this.flung > 0 || !isAlive()) {
                this.flung--;
                next = now.scale(FLUNG_DRAG);
            } else {
                Vec3 wish = Vec3.ZERO;
                if (this.goal != null) {
                    Vec3 to = way(this.goal).subtract(position());
                    double far = to.length();
                    if (far > 0.05) wish = to.scale(Math.min(this.speed, far * 0.2) / far);
                }
                next = now.lerp(wish, 0.2);
            }
            setDeltaMovement(next);
            move(MoverType.SELF, next);
            // What the walls left of it. Anything else it finds next tick came from outside.
            this.own = getDeltaMovement();
        }
        calculateEntityAnimation(false);
    }

    /** The point itself if nothing is in between, or the next turn of a way round. */
    private Vec3 way(Vec3 goal) {
        Vec3 middle = new Vec3(0, getBbHeight() * 0.5, 0);
        if (open(position().add(middle), goal.add(middle))) {
            this.path = null;
            return goal;
        }
        if (tickCount >= this.repathAt) {
            this.repathAt = tickCount + REPATH + this.random.nextInt(REPATH);
            this.path = getNavigation().createPath(Set.of(BlockPos.containing(goal)), 1);
        }
        if (this.path == null || this.path.isDone()) return goal;
        Vec3 node = this.path.getNextEntityPos(this);
        if (node.distanceToSqr(position()) < 0.5) {
            this.path.advance();
            if (this.path.isDone()) return goal;
            node = this.path.getNextEntityPos(this);
        }
        return node;
    }

    protected final boolean open(Vec3 from, Vec3 to) {
        return level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    /** Its own share of the circle round a player, so that a flock spreads out and turns slowly. */
    protected final Vec3 place(Player player, double away, double y) {
        double angle = getId() * 2.399963 + this.tickCount * 0.008 * ((getId() & 1) == 0 ? 1 : -1);
        return new Vec3(player.getX() + Mth.cos((float) angle) * away, y, player.getZ() + Mth.sin((float) angle) * away);
    }
}
