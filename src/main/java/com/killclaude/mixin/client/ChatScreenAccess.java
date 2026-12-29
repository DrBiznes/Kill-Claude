package com.killclaude.mixin.client;

import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** What our typing box ({@code client/chat/KcChatScreen}) needs of Minecraft's: the text it opens with and the list of commands. */
@Mixin(ChatScreen.class)
public interface ChatScreenAccess {
    @Accessor("initial")
    String killclaude$initial();

    @Accessor("initial")
    void killclaude$initial(String initial);

    @Accessor("commandSuggestions")
    CommandSuggestions killclaude$suggestions();

    @Accessor("commandSuggestions")
    void killclaude$suggestions(CommandSuggestions suggestions);
}
