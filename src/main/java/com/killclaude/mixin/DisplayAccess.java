package com.killclaude.mixin;

import com.mojang.math.Transformation;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Vanilla's display entities can only be moved smoothly through commands; this opens the setters behind them. */
@Mixin(Display.class)
public interface DisplayAccess {
    @Invoker("setTransformation")
    void killclaude$setTransformation(Transformation transformation);

    @Invoker("setTransformationInterpolationDuration")
    void killclaude$setInterpolationDuration(int ticks);

    @Invoker("setTransformationInterpolationDelay")
    void killclaude$setInterpolationDelay(int ticks);
}
