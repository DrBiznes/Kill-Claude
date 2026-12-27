package com.killclaude.physics;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Finds its way on the ground as usual, and walks straight at its goal while it stands on a physics body: a body's blocks are
 * not where the path finder looks for them, so there it would find nothing and stand still.
 */
public class BodyNavigation extends GroundPathNavigation {
    private @Nullable Vec3 straight;
    private double pace;
    /** Ticks left of walking round something, and to which side. */
    private int round, side = 1;

    public BodyNavigation(Mob mob, Level level) {
        super(mob, level);
    }

    private boolean onBody() {
        return !level.isClientSide && SableBridge.bodyUnder(mob) != null;
    }

    @Override
    public boolean moveTo(double x, double y, double z, double speed) {
        if (!onBody()) {
            straight = null;
            return super.moveTo(x, y, z, speed);
        }
        super.stop();
        straight = new Vec3(x, y, z);
        pace = speed;
        return true;
    }

    @Override
    public boolean moveTo(Entity entity, double speed) {
        return onBody() ? moveTo(entity.getX(), entity.getY(), entity.getZ(), speed) : super.moveTo(entity, speed);
    }

    @Override
    public void stop() {
        straight = null;
        super.stop();
    }

    @Override
    public boolean isDone() {
        return straight == null && super.isDone();
    }

    @Override
    public void tick() {
        if (straight == null) {
            super.tick();
            return;
        }
        Vec3 way = straight.subtract(mob.position()).multiply(1, 0, 1);
        if (!onBody() || way.lengthSqr() < 0.36) {
            straight = null;
            return;
        }
        if (mob.horizontalCollision && round == 0) {
            round = 12;
            side = -side;
        }
        way = way.normalize();
        if (round > 0) {
            round--;
            way = way.yRot(side * Mth.HALF_PI * 0.8f);
        }
        mob.getMoveControl().setWantedPosition(mob.getX() + way.x * 2, mob.getY(), mob.getZ() + way.z * 2, pace);
    }
}
