package com.killclaude.items;

import com.killclaude.KillClaude;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Rarity;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;

/**
 * How special an item is (docs/TIERS.md §2). An item's tier is kept in one place, its {@link Rarity} component, which
 * also colours its name. Common is Minecraft's own; the others are ours, because its yellow and purple look like our
 * danger colours. {@link ItemTiers} reads the tier of a stack.
 */
public enum Tier {
    COMMON(0xFFFFFF, () -> Rarity.COMMON),
    UNCOMMON(Ext.UNCOMMON_COLOR, Ext.UNCOMMON::getValue),
    RARE(Ext.RARE_COLOR, Ext.RARE::getValue),
    LEGENDARY(Ext.LEGENDARY_COLOR, Ext.LEGENDARY::getValue);

    /** For names, chest light and glow. Never copy it. */
    public final int color;
    private final Supplier<Rarity> rarity;

    Tier(int color, Supplier<Rarity> rarity) {
        this.color = color;
        this.rarity = rarity;
    }

    public Rarity rarity() {
        return rarity.get();
    }

    /** The tier as a word, in its colour. */
    public MutableComponent label() {
        return Component.translatable("killclaude.tier." + name().toLowerCase(java.util.Locale.ROOT)).withColor(color);
    }

    /** The added {@link Rarity} constants, named in META-INF/enumextensions.json. Nothing else belongs here: it is read while Rarity loads. */
    public static final class Ext {
        private Ext() {}

        static final int UNCOMMON_COLOR = 0x5FE36B, RARE_COLOR = 0x4FA3FF, LEGENDARY_COLOR = 0xFF5A4D;

        public static final EnumProxy<Rarity> UNCOMMON = proxy("uncommon", UNCOMMON_COLOR);
        public static final EnumProxy<Rarity> RARE = proxy("rare", RARE_COLOR);
        public static final EnumProxy<Rarity> LEGENDARY = proxy("legendary", LEGENDARY_COLOR);

        private static EnumProxy<Rarity> proxy(String name, int color) {
            java.util.function.UnaryOperator<net.minecraft.network.chat.Style> style = s -> s.withColor(color);
            return new EnumProxy<>(Rarity.class, -1, KillClaude.MODID + ":" + name, style);
        }
    }
}
