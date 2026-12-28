package com.killclaude.mixin;

import com.killclaude.KcIds;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Water and lava stay where a level puts them (docs/ROOM_KIT.md §2f). Every level is authored to the last block, falling water included.
 * Left to itself, a pool that thaws or a tide that rises runs out through doors and into the next room, and nothing takes it back.
 */
@Mixin(FlowingFluid.class)
public abstract class StillWaterMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void killclaude$stay(Level level, BlockPos pos, FluidState state, CallbackInfo ci) {
        if (level.dimension() == KcIds.RUN) ci.cancel();
    }
}
