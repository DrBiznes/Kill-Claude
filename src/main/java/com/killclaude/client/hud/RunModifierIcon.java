package com.killclaude.client.hud;

import com.killclaude.KcIds;
import com.killclaude.run.RunModifier;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** How a run modifier looks wherever it is shown (docs/MODIFIERS.md §2): its picture, and what the mouse is told about it. */
public final class RunModifierIcon {
    private RunModifierIcon() {}

    /** @param on dim if it is switched off */
    public static void draw(GuiGraphics g, RunModifier modifier, int x, int y, int size, boolean on) {
        RenderSystem.enableBlend();
        float light = on ? 1 : 0.35f;
        g.setColor(light, light, light, on ? 1 : 0.8f);
        g.blit(KcIds.id("textures/gui/run_modifier/" + modifier.id() + ".png"), x, y, size, size, 0, 0, 16, 16, 16, 16);
        g.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
    }

    /** Its name, whether it is on, what it does, and who may change it: {@code hint} is the end of a {@code killclaude.run_modifier.hint.} key, or empty. */
    public static List<FormattedCharSequence> tip(Font font, RunModifier modifier, boolean on, String hint) {
        List<FormattedCharSequence> out = new ArrayList<>();
        out.add(Component.translatable("killclaude.run_modifier." + (on ? "is_on" : "is_off"), modifier.displayName().copy().withColor(modifier.colour & 0xFFFFFF)).getVisualOrderText());
        out.addAll(font.split(modifier.describe().copy().withStyle(ChatFormatting.GRAY), 170));
        if (!hint.isEmpty()) out.addAll(font.split(Component.translatable("killclaude.run_modifier.hint." + hint).withStyle(ChatFormatting.DARK_GRAY), 170));
        return out;
    }
}
