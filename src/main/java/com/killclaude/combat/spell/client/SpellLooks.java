package com.killclaude.combat.spell.client;

import com.killclaude.net.SpellFxPayload;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import org.jetbrains.annotations.Nullable;

/** What spells draw of their own, registered by {@code wand/WandLooks}, {@code staff/StaffLooks} and {@code tome/TomeLooks}. */
public final class SpellLooks {
    private SpellLooks() {}

    private static final Map<String, BoltLook> BOLTS = new HashMap<>();
    private static final Map<String, Function<SpellFxPayload, SpellEffect>> EFFECTS = new HashMap<>();

    /** @param id the {@code BoltType}'s */
    public static void bolt(String id, BoltLook look) {
        BOLTS.put(id, look);
    }

    /** @param name what the server passes to {@code Magic.look} */
    public static void effect(String name, Function<SpellFxPayload, SpellEffect> effect) {
        EFFECTS.put(name, effect);
    }

    static @Nullable BoltLook bolt(String id) {
        return BOLTS.get(id);
    }

    static @Nullable Function<SpellFxPayload, SpellEffect> effect(String name) {
        return EFFECTS.get(name);
    }
}
