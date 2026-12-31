package com.killclaude.ranch.food;

import java.util.Locale;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** What a meal does to whoever ate it, for one run (docs/RANCH.md §3). It stands in the run's {@code Sheet} by its {@link #id}. */
public enum Perk {
    /** One more heart. */
    HEART,
    /** The food bar drains a fifth slower. */
    HUNGER,
    /** The Hotfix holds one more charge. */
    HOTFIX,
    /** A tenth more Tokens. */
    TOKENS;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** "One more heart". */
    public Component title() {
        return Component.translatable("killclaude.ranch.perk." + id());
    }

    /** "Heart", for a narrow place. */
    public Component word() {
        return Component.translatable("killclaude.ranch.perk." + id() + ".short");
    }

    /** Null for one of another build. */
    public static @Nullable Perk byId(String id) {
        for (Perk one : values()) if (one.id().equals(id)) return one;
        return null;
    }
}
