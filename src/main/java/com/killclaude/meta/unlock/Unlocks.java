package com.killclaude.meta.unlock;

import com.killclaude.layout.Wings;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * What an item asks for before it can turn up in a run (docs/UNLOCKS.md). <b>One line per item, and an item without a line is there
 * from the start.</b> The id is a passive's, a gun build's, or otherwise the item's, as in {@code RunEvent.Thing}.
 *
 * <p>At least three in five stay without a line, and every tier of weapons, passives and accessories keeps one, so that a first run has
 * enough to find and nobody who rolls a Legendary gets something worse.
 */
public final class Unlocks {
    private Unlocks() {}

    /**
     * @param deed  what is counted: a {@link Deed}'s id, or a branch's
     * @param hint  with the number in it
     */
    public record Goal(String deed, int times, Component hint) {}

    private static final Map<String, Goal> GOALS = new LinkedHashMap<>();

    static {
        lock("retry", Deed.RUNS, 3);
        lock("warm_cache", Deed.SPELL_KILLS, 40);
        lock("gradient_descent", "drop_tower");
        lock("checksum_ring", Deed.CLOSE_CALLS, 1);
        lock("backprop", Deed.DOWNS, 3);
        lock("tail_call", Deed.AIR_KILLS, 25);
        lock("lazy_loading", Deed.WEAPONS_CARRIED, 5);
        lock("frost_wand", Deed.SHRINES, 2);
        lock("force_push", Deed.GOLDEN_CHESTS, 1);
        lock("long_context", Deed.WINS, 1);
    }

    private static void lock(String item, Deed deed, int times) {
        String key = "killclaude.deed." + deed.id();
        put(item, new Goal(deed.id(), times, times == 1 ? Component.translatable(key + ".one") : Component.translatable(key, times)));
    }

    /** By finishing a branch. */
    private static void lock(String item, String wing) {
        put(item, new Goal(Deed.branch(wing), 1, Component.translatable("killclaude.deed.branch", Wings.get(wing).title())));
    }

    private static void put(String item, Goal goal) {
        if (GOALS.put(item, goal) != null) throw new IllegalArgumentException(item + " is locked twice");
    }

    /** Null for an item that is there from the start, and for everything that is no item of ours. */
    public static @Nullable Goal goal(String item) {
        return GOALS.get(item);
    }

    /** Every item that has to be earned, and how. */
    public static Map<String, Goal> all() {
        return Collections.unmodifiableMap(GOALS);
    }
}
