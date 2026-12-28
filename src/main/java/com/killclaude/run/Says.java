package com.killclaude.run;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

/**
 * One thing Claude says in a run, on its way to everybody ({@link Run#say(Says)}): the box by his face, and the chat, which keeps it.
 *
 * @param tip  help with what is going on right now. Always true and never glitched, whoever has got into him
 * @param copy the voice that isn't his (docs/STORY.md §2)
 */
public record Says(Component text, Face face, boolean tip, boolean copy) {
    /** The order is the one of the pictures {@code hud/ui/say_0} and on. */
    public enum Face { SMILE, DELIGHTED, WORRIED, SMUG, SAD }

    /** One of the lines that belong to a place or a boss. The face follows from what the line is for. */
    public static Says written(Component text) {
        String key = text.getContents() instanceof TranslatableContents t ? t.getKey() : "";
        Face face = key.endsWith(".enter") ? Face.WORRIED : key.endsWith(".free") || key.matches(".*\\.round\\d+") ? Face.DELIGHTED : Face.SMILE;
        return new Says(text, face, false, false);
    }

    /** How a line of his looks in the chat, wherever it is said. */
    public static Component chat(Component text, boolean copy) {
        Component name = Component.translatable("killclaude.claude.name").withColor(copy ? 0x9A9A9A : 0xD97757);
        return Component.translatable("killclaude.claude.says", name, text).withStyle(ChatFormatting.WHITE);
    }

    public static Says tip(Component text) {
        return new Says(text, Face.SMILE, true, false);
    }
}
