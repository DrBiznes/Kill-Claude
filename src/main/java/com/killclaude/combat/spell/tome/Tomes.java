package com.killclaude.combat.spell.tome;

import com.killclaude.combat.spell.Spell;
import com.killclaude.combat.spell.SpellItem;
import com.killclaude.combat.spell.SpellModule;
import net.neoforged.neoforge.registries.DeferredItem;

/** Every tome. A new one is a file beside this one and a line here. */
public final class Tomes {
    private Tomes() {}

    public static final DeferredItem<SpellItem> BUBBLE_SORT = add(new BubbleSort());
    public static final DeferredItem<SpellItem> DARK_MODE = add(new DarkMode());
    public static final DeferredItem<SpellItem> BOOK_OF_GARBAGE_COLLECTION = add(new BookOfGarbageCollection());
    public static final DeferredItem<SpellItem> OVERCLOCK = add(new Overclock());
    public static final DeferredItem<SpellItem> BOOK_OF_FULL_ATTENTION = add(new BookOfFullAttention());
    public static final DeferredItem<SpellItem> BOOK_OF_COLD_STORAGE = add(new ColdStorage());
    public static final DeferredItem<SpellItem> BOOK_OF_FORK_BOMB = add(new ForkBomb());
    public static final DeferredItem<SpellItem> STATIC_WAND = add(new StaticWand());

    /** Loads this list, so its items are there when the registry is. */
    public static void init() {}

    private static DeferredItem<SpellItem> add(Spell spell) {
        return SpellModule.register(spell);
    }
}
