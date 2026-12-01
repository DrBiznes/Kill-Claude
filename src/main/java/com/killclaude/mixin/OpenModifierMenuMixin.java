package com.killclaude.mixin;

import com.killclaude.combat.gun.GunLock;
import io.redspace.irons_artifice.network.packets.ServerboundOpenModifierMenuPacket;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Closes Iron's Arms' gun modifier screen (G) where {@link GunLock} says so: the server never opens
 * the menu. Iron's Arms is not obfuscated, so no remapping.
 */
@Mixin(value = ServerboundOpenModifierMenuPacket.class, remap = false)
public abstract class OpenModifierMenuMixin {
    @Inject(method = "handle", at = @At("HEAD"), cancellable = true)
    private static void killclaude$lockModifiers(ServerboundOpenModifierMenuPacket payload, IPayloadContext context, CallbackInfo ci) {
        if (context.player() instanceof ServerPlayer player && GunLock.refuseMenu(player)) ci.cancel();
    }
}
