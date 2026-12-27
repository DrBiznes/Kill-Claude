package com.killclaude.world.hub;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;

/** Straw to try a class on. Takes every hit like an enemy would, and is whole again two seconds after the last one. */
public class PracticeDummy extends Mob {
    public static final int HEALTH = 1000;
    private float last = HEALTH;
    private int calm;

    public PracticeDummy(EntityType<? extends PracticeDummy> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    @Override
    protected void customServerAiStep() {
        calm = getHealth() < last ? 0 : calm + 1;
        if (calm == 40) setHealth(getMaxHealth());
        last = getHealth();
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
