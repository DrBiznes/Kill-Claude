package com.killclaude.mixin.client;

import java.util.List;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Every message Minecraft's chat keeps, newest first. Our chat ({@code client/chat/KcChat}) draws them; Minecraft goes on keeping them. */
@Mixin(ChatComponent.class)
public interface ChatComponentAccess {
    @Accessor("allMessages")
    List<GuiMessage> killclaude$messages();
}
