package com.killclaude.combat.spell.staff;

import com.killclaude.combat.spell.Spell;
import com.killclaude.combat.spell.SpellItem;
import com.killclaude.combat.spell.SpellModule;
import net.neoforged.neoforge.registries.DeferredItem;

/** Every staff. A new one is a file beside this one and a line here. */
public final class Staffs {
    private Staffs() {}

    public static final DeferredItem<SpellItem> EXTENDED_THINKING = add(new ExtendedThinking());
    public static final DeferredItem<SpellItem> HEAVY_LOAD = add(new HeavyLoad());
    public static final DeferredItem<SpellItem> EMBER_WAND = add(new EmberWand());
    public static final DeferredItem<SpellItem> SPIN_LOCK = add(new SpinLock());
    public static final DeferredItem<SpellItem> FLOATING_POINT = add(new FloatingPoint());
    public static final DeferredItem<SpellItem> CUTTING_EDGE = add(new CuttingEdge());

    /** Loads this list, so its items are there when the registry is. */
    public static void init() {}

    private static DeferredItem<SpellItem> add(Spell spell) {
        return SpellModule.register(spell);
    }
}
