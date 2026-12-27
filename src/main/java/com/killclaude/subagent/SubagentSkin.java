package com.killclaude.subagent;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** How a Subagent is painted: a texture each, made by {@code art/scripts/subagents.py}. Any kind can have any skin. */
public enum SubagentSkin {
    CLAY, CREAM, TERRACOTTA, COPPER, MOSS, SAND, PAPER, FIRST_DRAFT, STARRY, GOLD, WOOL, MAGMA;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component title() {
        return Component.translatable("killclaude.subagent.skin." + id());
    }

    static SubagentSkin byNumber(int number) {
        return values()[Math.floorMod(number, values().length)];
    }
}
