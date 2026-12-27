package com.killclaude.subagent;

import java.util.Locale;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** How a Subagent is painted: a texture each, made by {@code art/scripts/subagents.py}. Any kind can have any skin. */
public enum SubagentSkin {
    CLAY, CREAM, TERRACOTTA, COPPER, MOSS, SAND, PAPER, FIRST_DRAFT, STARRY, GOLD, WOOL, MAGMA;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component title() {
        return Component.translatable("killclaude.subagent.skin." + id());
    }

    /** A pot of paint that is earned. All others are what a Subagent is found in. */
    public boolean earned() {
        return ordinal() >= GOLD.ordinal();
    }

    /** Null for a skin of another build. */
    public static @Nullable SubagentSkin byId(String id) {
        for (SubagentSkin skin : values()) if (skin.id().equals(id)) return skin;
        return null;
    }

    static SubagentSkin byNumber(int number) {
        return values()[Math.floorMod(number, values().length)];
    }
}
