package com.killclaude.subagent;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** One of the four the Fork splits into: the pet itself at half the size, in its skin and clothes. {@link ForkSwarm} moves it and does its shooting. Never saved. */
public class ForkEntity extends SubagentEntity {
    private @Nullable SubagentEntity whole;
    private int lasts = ForkSwarm.TICKS;

    public ForkEntity(EntityType<? extends ForkEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** @param lasts how long the whole ability goes on */
    void of(SubagentEntity pet, int lasts) {
        this.lasts = lasts;
        whole = pet;
        look(pet.kind(), pet.skin());
        // Without the name tag: four of them over one fight is too much to read.
        wear(new Outfit(pet.hat(), pet.scarf(), pet.back(), "", pet.cut()));
        pose(Mode.FLY);
        getAttribute(Attributes.SCALE).setBaseValue(0.5);
    }

    /** Part of the way there each tick, as the whole one flies. */
    void glide(Vec3 to) {
        Vec3 step = to.subtract(position());
        double far = step.length();
        if (far > 1.0e-3) setPos(position().add(step.scale(Math.min(0.3, 0.9 / far))));
        setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public void tick() {
        super.tick();
        // Whatever happened to the one it is part of, it does not stay behind.
        if (!level().isClientSide && (whole == null || whole.isRemoved() || tickCount > lasts + 10)) discard();
    }
}
