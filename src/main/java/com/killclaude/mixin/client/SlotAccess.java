package com.killclaude.mixin.client;

import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Where a slot is on the screen. Our inventory sorts the pack, so its slots move ({@code KcInventoryScreen}). */
@Mixin(Slot.class)
public interface SlotAccess {
    @Mutable
    @Final
    @Accessor("x")
    void killclaude$x(int x);

    @Mutable
    @Final
    @Accessor("y")
    void killclaude$y(int y);
}
