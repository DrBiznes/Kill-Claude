package com.killclaude.mixin.client;

import com.killclaude.lobby.client.InviteLink;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lets {@link InviteLink} read e4all's messages, and leaves out those a screen of ours says already. e4all writes straight into the chat
 * box, so no chat event ever sees them.
 */
@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {
    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;)V", at = @At("HEAD"), cancellable = true)
    private void killclaude$readInvite(Component message, CallbackInfo ci) {
        if (InviteLink.onChat(message)) ci.cancel();
    }
}
