package com.killclaude.mixin;

import com.killclaude.ranch.food.Meals;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** An Apple Turnover makes everything less tiring for one run (docs/RANCH.md §3). Neither is told whose food bar it is, so the bar itself knows. */
@Mixin(FoodData.class)
public abstract class HungerMixin implements Meals.Hunger {
    @Unique
    private float killclaude$part = 1;

    @Override
    public void killclaude$drain(float part) {
        killclaude$part = part;
    }

    @ModifyVariable(method = "addExhaustion", at = @At("HEAD"), argsOnly = true)
    private float killclaude$tire(float exhaustion) {
        return exhaustion * killclaude$part;
    }
}
