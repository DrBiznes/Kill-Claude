package com.killclaude.director;

import com.killclaude.combat.Luck;
import com.killclaude.items.Tier;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import java.util.function.Supplier;
import net.minecraft.util.RandomSource;

/**
 * The odds of each {@link Tier}, by how good the source is: its grade, 1 to 3 (docs/TIERS.md §3, change both together).
 * The tier is always rolled before the item, so adding an item never changes the odds of another tier.
 *
 * <p>The rows are what the last layer of a run gives. Earlier layers give fewer Rares and far fewer Legendaries
 * ({@link #RARE_BY_LAYER}, {@link #LEGENDARY_BY_LAYER}), and what they lose goes to the tier below.
 */
public enum LootOdds {
    WEAPON(3, new double[][] {{45, 42, 12.5, 0.5}, {12, 48, 34, 6}, {0, 0, 82, 18}}),
    /** Passives. They add up, so their Rares have to stay rare. */
    CARRIED(4, new double[][] {{80, 16, 3.5, 0.5}, {36, 50, 12.5, 1.5}, {0, 64, 30, 6}}),
    /** The first chest a player pays for in a run: a weapon worth building on. */
    FIRST_WEAPON(3, new double[][] {{0, 0, 95, 5}});

    /**
     * How much of a row's Legendary and Rare share a layer keeps, layer 1 first; later layers use the last. A Legendary on the first
     * layer is a story, on the second a surprise, and only from the third on something to hope for (james, 2026-12-30: "you shouldnt
     * be seeing a red down there except very very rarely").
     */
    public static final double[] LEGENDARY_BY_LAYER = {0.1, 0.4, 1}, RARE_BY_LAYER = {0.6, 0.8, 1};

    /** Luck past this does nothing more for a tier: four tries at most, so no stack of luck turns a small chest into a golden one. */
    public static final double MOST_LUCK = 6;

    /** A tier with fewer items than this gets that fraction of its share, and the rest goes to the tier below. */
    private final int full;
    private final double[][] rows;

    LootOdds(int full, double[][] rows) {
        this.full = full;
        this.rows = rows;
    }

    /** Set while something rolls for a layer other than the run's own: a test, a report, a shop stocked ahead. 0 for none. */
    private static int asked;

    /** The layer whose odds count now: the run's, or a deep one where there is no run (the playground's chests, tests of the table). */
    public static int layer() {
        if (asked > 0) return asked;
        Run run = RunManager.current();
        return run == null ? LEGENDARY_BY_LAYER.length : run.layer();
    }

    /** Rolls as that layer of a run would. Server thread only. */
    public static <T> T onLayer(int layer, Supplier<T> roll) {
        int before = asked;
        asked = Math.max(1, layer);
        try {
            return roll.get();
        } finally {
            asked = before;
        }
    }

    private static double kept(double[] byLayer, int layer) {
        return byLayer[Math.clamp(layer, 1, byLayer.length) - 1];
    }

    /** The row itself, as deep in a run as the odds get. @param held how many items of each tier can drop at all, whoever is asking */
    public double[] odds(int grade, int[] held) {
        return odds(grade, held, LEGENDARY_BY_LAYER.length);
    }

    /** @param layer of the run, from 1 */
    public double[] odds(int grade, int[] held, int layer) {
        double[] row = rows[Math.clamp(grade, 1, rows.length) - 1];
        double[] out = row.clone();
        // Earlier in a run, from the top down. A row with nothing below a tier keeps it: that is the source's floor, and a promise.
        double[][] kept = {null, null, RARE_BY_LAYER, LEGENDARY_BY_LAYER};
        for (int t = row.length - 1; t > 1; t--) {
            if (row[t - 1] <= 0) continue;
            double keep = out[t] * kept(kept[t], layer);
            out[t - 1] += out[t] - keep;
            out[t] = keep;
        }
        for (int t = row.length - 1; t > 0; t--) {
            double keep = out[t] * Math.min(1, held[t] / (double) full);
            out[t - 1] += out[t] - keep;
            out[t] = keep;
        }
        return out;
    }

    /** For a chest that never gives less than this. */
    public static Tier atLeast(Tier least, Tier rolled) {
        return rolled.compareTo(least) < 0 ? least : rolled;
    }

    /** @param luck of whoever it is for ({@link Luck#of}), 0 for nobody in particular */
    public Tier roll(int grade, int[] held, double luck, RandomSource random) {
        double[] odds = odds(grade, held, layer());
        double at = Luck.best(random, Math.min(luck, MOST_LUCK)) * 100;
        for (Tier tier : Tier.values()) {
            at -= odds[tier.ordinal()];
            if (at < 0) return tier;
        }
        return Tier.COMMON;
    }
}
