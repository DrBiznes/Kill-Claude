package com.killclaude.mixin.client;

import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Whether a short message stands above the hotbar right now, and the title Minecraft would draw, for our own ({@code client/hud/Titles}). */
@Mixin(Gui.class)
public interface GuiAccess {
    @Accessor("overlayMessageTime")
    int killclaude$messageTime();

    @Accessor("title")
    @Nullable Component killclaude$title();

    @Accessor("subtitle")
    @Nullable Component killclaude$subtitle();

    /** Ticks it still has, counting down through stay and fade out. */
    @Accessor("titleTime")
    int killclaude$titleTime();

    @Accessor("titleFadeInTime")
    int killclaude$titleFadeIn();

    @Accessor("titleStayTime")
    int killclaude$titleStay();

    @Accessor("titleFadeOutTime")
    int killclaude$titleFadeOut();
}
