package com.killclaude.mixin.client;

import com.killclaude.camera.client.CameraClient;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundPlayerLookAtPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.world.entity.RelativeMovement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The server turns the player to look somewhere: put down facing a door, or a robot's aim. Seen from behind, the camera has angles of its own
 * (docs/CAMERA.md §3), and it has to be told so that the crosshair lands on what the player was turned to and not beside it.
 */
@Mixin(ClientPacketListener.class)
public abstract class ServerTurnMixin {
    @Inject(method = "handleMovePlayer", at = @At("TAIL"))
    private void killclaude$moved(ClientboundPlayerPositionPacket packet, CallbackInfo ci) {
        if (!packet.getRelativeArguments().contains(RelativeMovement.Y_ROT) || !packet.getRelativeArguments().contains(RelativeMovement.X_ROT)) CameraClient.told();
    }

    @Inject(method = "handleLookAt", at = @At("TAIL"))
    private void killclaude$turned(ClientboundPlayerLookAtPacket packet, CallbackInfo ci) {
        CameraClient.told();
    }
}
