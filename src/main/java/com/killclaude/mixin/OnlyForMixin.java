package com.killclaude.mixin;

import com.killclaude.rooms.level.OnlyFor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What is put up for one player is sent to nobody else ({@link OnlyFor}). */
@Mixin(Entity.class)
public abstract class OnlyForMixin {
    @Inject(method = "broadcastToPlayer", at = @At("HEAD"), cancellable = true)
    private void killclaude$onlyTheirs(ServerPlayer player, CallbackInfoReturnable<Boolean> info) {
        if (!OnlyFor.sees((Entity) (Object) this, player)) info.setReturnValue(false);
    }
}
