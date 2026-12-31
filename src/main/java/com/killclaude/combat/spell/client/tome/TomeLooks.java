package com.killclaude.combat.spell.client.tome;

import com.killclaude.combat.spell.client.SpellLooks;

/**
 * How the tome spells that need drawing of their own look: one file for each beside this one, and a line here for each
 * bolt ({@code SpellLooks.bolt}) or effect ({@code SpellLooks.effect}).
 */
public final class TomeLooks {
    private TomeLooks() {}

    public static void init() {
        SpellLooks.bolt("mote", new MoteLook());
        SpellLooks.effect("ray", RayEffect::new);
    }
}
