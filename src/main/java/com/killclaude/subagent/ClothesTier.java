package com.killclaude.subagent;

import java.util.Locale;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** How well a piece of an outfit is sewn (docs/RANCH.md §5). Each is a richer look of the same piece, and nothing more. The number goes over the network. */
public enum ClothesTier {
    PLAIN, FINE, GRAND;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component title() {
        return Component.translatable("killclaude.sewing.tier." + id());
    }

    /** What this one is raised to, or null for the last. */
    public @Nullable ClothesTier next() {
        return byNumber(ordinal() + 1);
    }

    public static @Nullable ClothesTier byNumber(int number) {
        return number < 0 || number >= values().length ? null : values()[number];
    }
}
