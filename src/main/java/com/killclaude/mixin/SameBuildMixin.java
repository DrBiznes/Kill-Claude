package com.killclaude.mixin;

import com.killclaude.KillClaude;
import com.killclaude.join.SameBuild;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundPongPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import net.neoforged.neoforge.network.payload.ModdedNetworkQueryPayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Asks {@link SameBuild} before NeoForge compares channels, so that the reason somebody reads is ours. A modded client answers with
 * its channels first and the ping after that; one without NeoForge only answers the ping.
 */
@Mixin(ServerConfigurationPacketListenerImpl.class)
public abstract class SameBuildMixin extends ServerCommonPacketListenerImpl {
    @Unique
    private boolean killclaude$refused;

    private SameBuildMixin(MinecraftServer server, Connection connection, CommonListenerCookie cookie) {
        super(server, connection, cookie);
    }

    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
    private void killclaude$sameBuild(ServerboundCustomPayloadPacket packet, CallbackInfo ci) {
        if (!(packet.payload() instanceof ModdedNetworkQueryPayload query)) return;
        killclaude$refuse(SameBuild.refusal(query.queries()), ci);
    }

    @Inject(method = "handlePong", at = @At("HEAD"), cancellable = true)
    private void killclaude$anyBuild(ServerboundPongPacket packet, CallbackInfo ci) {
        if (packet.getId() != 0) return;
        if (killclaude$refused) ci.cancel();
        else if (!this.connectionType.isNeoForge()) killclaude$refuse(SameBuild.missing(), ci);
    }

    @Unique
    private void killclaude$refuse(Component why, CallbackInfo ci) {
        if (why == null) return;
        killclaude$refused = true;
        KillClaude.LOGGER.info("[join] {} is turned away: {}", playerProfile().getName(), why.getString());
        disconnect(why);
        ci.cancel();
    }
}
