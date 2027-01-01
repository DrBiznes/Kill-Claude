package com.killclaude.combat.spell.wand;

import com.killclaude.combat.spell.Spell;
import com.killclaude.combat.spell.SpellItem;
import com.killclaude.combat.spell.SpellModule;
import net.neoforged.neoforge.registries.DeferredItem;

/** Every wand. A new one is a file beside this one and a line here. */
public final class Wands {
    private Wands() {}

    public static final DeferredItem<SpellItem> SPARK_WAND = add(new SparkWand());
    public static final DeferredItem<SpellItem> HOP_COUNT = add(new HopCount());
    public static final DeferredItem<SpellItem> CALLBACK = add(new Callback());
    public static final DeferredItem<SpellItem> FROST_WAND = add(new FrostWand());
    public static final DeferredItem<SpellItem> STACK_OVERFLOW = add(new StackOverflow());
    public static final DeferredItem<SpellItem> ECHO_WAND = add(new EchoWand());

    /** Loads this list, so its items are there when the registry is. */
    public static void init() {}

    private static DeferredItem<SpellItem> add(Spell spell) {
        return SpellModule.register(spell);
    }
}
