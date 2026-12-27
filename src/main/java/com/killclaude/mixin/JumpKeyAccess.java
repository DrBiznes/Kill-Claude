package com.killclaude.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Whether a riding player holds jump. The client sends it; vanilla keeps it to itself. */
@Mixin(LivingEntity.class)
public interface JumpKeyAccess {
    @Accessor("jumping")
    boolean killclaude$jumpKey();
}
