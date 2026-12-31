package com.killclaude.meta.unlock;

import com.killclaude.items.Passive;
import com.killclaude.layout.Wings;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jetbrains.annotations.Nullable;

/**
 * What an item asks for before it can turn up in a run (docs/UNLOCKS.md). <b>One line per item, and an item without a line is there
 * from the start.</b> The id is a passive's, a gun build's, or otherwise the item's, as in {@code RunEvent.Thing}.
 *
 * <p>At least half stay without a line, and every tier of weapons and passives keeps one, so that a first run has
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
        lock("lazy_loading", Deed.WEAPONS_CARRIED, 5);
        lock("frost_wand", Deed.SHRINES, 2);
        lock("long_context", Deed.WINS, 1);
        lock("reply_all", Deed.BOSSES, 6);
        lock("book_of_full_attention", Deed.SPELL_KILLS, 150);
        lock("warm_boot_band", Deed.BIG_HITS, 20);
        lock("cold_boot_band", Deed.COLD_KILLS, 15);
        lock("positive_feedback", Deed.CRITS, 100);
        lock("bug_report", Deed.ITEMS_CARRIED, 10);
        lock("segfault", Deed.BLEED_KILLS, 25);
        lock("attention_head", Deed.BOSSES, 3);
        lock("circuit_breaker", Deed.CLOSE_CALLS, 3);
        lock("swap_space", Deed.ITEMS_CARRIED, 15);
        // Guns that play in a way of their own. Each asks for what it is good at, so whoever gets it knows what to do with it.
        lock("air_gapped", Deed.AIR_KILLS, 15);
        lock("remote_call", Deed.FAR_KILLS, 15);
        lock("heuristic", Deed.GUN_KILLS, 100);
        lock("random_seed", Deed.GOLDEN_CHESTS, 1);
        lock("final_answer", Deed.BOSSES, 2);
        lock("pull_request", Deed.BRANCHES, 4);
        lock("edge_network", Deed.FAR_KILLS, 40);
        lock("flame_war", Deed.BURN_KILLS, 30);
        lock("freeze_frame", Deed.COLD_KILLS, 30);
        lock("ghost_in_the_machine", Deed.DOWNS, 5);
        lock("infinite_loop", Deed.RUNS, 10);
        lock("garbage_collector", Deed.CROWD, 6);
        lock("context_collapse", Deed.ITEMS_CARRIED, 20);
        lock("zero_day", Deed.CRITS, 300);
        lock("monolith", Deed.BIG_HITS, 60);
        lock("stream_of_consciousness", Deed.GUN_KILLS, 400);
        lock("packet_storm", Deed.SHRINES, 5);
        // Every Legendary weapon but one gun, one blade and one wand: Edge Case, Zero Latency and Stack Overflow (james, 2026-12-30).
        // Long Context, Reply All and the Book of Full Attention are above.
        lock("not_found", Deed.FAR_KILLS, 100);
        lock("ship_it", Deed.BIG_HITS, 150);
        lock("uplink", Deed.AIR_KILLS, 50);
        lock("singularity", Deed.MELEE_KILLS, 300);
        lock("hard_fork", Deed.BRANCHES, 8);
        lock("cutting_edge", Deed.SPELL_KILLS, 300);
        // Every Legendary passive but Cascading Failure. Two ask for the smaller item they go with.
        lock("orphan_process", Deed.CROWD, 5);
        lock("blast_radius", Deed.CROWD, 8);
        lock("cherry_pick", Deed.GOLDEN_CHESTS, 3);
        lock("fan_out", Passive.WEBHOOK, 2);
        lock("broadcast_storm", Passive.CHAIN_OF_THOUGHT, 2);
        lock("critical_path", Passive.HIGH_CONFIDENCE, 4);
        // Melee weapons in files of their own say for themselves what earns them.
        for (var weapon : com.killclaude.combat.melee.kit.MeleeWeapons.all()) {
            var earn = weapon.earn();
            if (earn != null) lock(weapon.id(), earn.deed(), earn.times());
        }
    }

    private static void lock(String item, Deed deed, int times) {
        String key = "killclaude.deed." + deed.id();
        put(item, new Goal(deed.id(), times, times == 1 ? Component.translatable(key + ".one") : Component.translatable(key, times)));
    }

    /** By finishing a branch. */
    private static void lock(String item, String wing) {
        put(item, new Goal(Deed.branch(wing), 1, Component.translatable("killclaude.deed.branch", Wings.get(wing).title())));
    }

    /** By carrying so many copies of another one at once. */
    private static void lock(String item, Passive copies, int times) {
        put(item, new Goal(Deed.copies(copies), times, Component.translatable("killclaude.deed.copies", times, Component.translatable("item.killclaude." + copies.id))));
    }

    private static void put(String item, Goal goal) {
        if (GOALS.put(item, goal) != null) throw new IllegalArgumentException(item + " is locked twice");
    }

    /** Null for an item that is there from the start, and for everything that is no item of ours. */
    public static @Nullable Goal goal(String item) {
        return GOALS.get(item);
    }

    /** What the achievement is called that earns this item (docs/ACHIEVEMENTS.md). Everybody may read it, also before they have it. */
    public static MutableComponent title(String item) {
        return Component.translatable(TITLE + item);
    }

    public static final String TITLE = "killclaude.achievement.";

    /** Every item that has to be earned, and how. */
    public static Map<String, Goal> all() {
        return Collections.unmodifiableMap(GOALS);
    }
}
