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

    /** How often it is found, against the others. */
    int often() {
        return switch (this) {
            case CLAY, CREAM, TERRACOTTA -> 55;
            case COPPER, MOSS, SAND -> 45;
            case PAPER, FIRST_DRAFT -> 18;
            case STARRY -> 9;
            case GOLD, WOOL, MAGMA -> 0;
        };
    }

    /** Whether one can be found in it in this layer. Two of them are at home in one world only. */
    boolean in(String layer) {
        return !earned() && (this != MOSS || layer.equals("terraces")) && (this != SAND || layer.equals("sandbox"));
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
