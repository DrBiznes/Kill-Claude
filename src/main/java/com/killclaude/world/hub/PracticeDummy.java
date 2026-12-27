package com.killclaude.world.hub;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Straw to try a class on. Takes every hit like an enemy would, and is whole again two seconds after the last one. Some
 * run on a rail between two spots; nothing else ever moves one.
 */
public class PracticeDummy extends Mob {
    public static final int HEALTH = 1000;
    private float last = HEALTH;
    private int calm;
    private Vec3 from = Vec3.ZERO, to = Vec3.ZERO;
    private double seconds = 1;

    public PracticeDummy(EntityType<? extends PracticeDummy> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    /** @param to the other end of its rail, or the same spot to stand still */
    public void post(Vec3 at, Vec3 to, double seconds, float yaw) {
        this.from = at;
        this.to = to;
        this.seconds = seconds;
        moveTo(at.x, at.y, at.z, yaw, 0);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
    }

    /** Whether this is the dummy that belongs on that spot, wherever on its rail it is now. */
    boolean standsFor(Vec3 at) {
        return from.distanceToSqr(at) < 0.01;
    }

    @Override
    protected void customServerAiStep() {
        calm = getHealth() < last ? 0 : calm + 1;
        if (calm == 40) setHealth(getMaxHealth());
        last = getHealth();
        // Slows down at both ends, so that there is a good moment to hit it.
        if (!from.equals(to)) setPos(from.lerp(to, 0.5 - 0.5 * Math.cos(tickCount / 20.0 / seconds * Math.PI)));
    }

    /** On a post in the ground: whatever hits it, from any weapon, it only ever falls. */
    @Override
    public void setDeltaMovement(Vec3 motion) {
        super.setDeltaMovement(new Vec3(0, Math.min(0, motion.y), 0));
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(net.minecraft.world.entity.Entity other) {}

    @Override
    public boolean canBeLeashed() {
        return false;
    }
}
