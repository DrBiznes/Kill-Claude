package com.killclaude.combat.spell;

import com.killclaude.items.Tier;

/** A wand: fast and mobile. LMB held repeats, RMB is the big spell at once. */
public abstract class WandSpell extends Spell {
    protected WandSpell(String id, Tier tier) {
        super(id, tier);
    }

    @Override
    public final String style() {
        return "wand";
    }
}
