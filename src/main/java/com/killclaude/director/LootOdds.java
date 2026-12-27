package com.killclaude.director;

import com.killclaude.combat.Luck;
import com.killclaude.items.Tier;
import net.minecraft.util.RandomSource;

/**
 * The odds of each {@link Tier}, by how good the source is: its grade, 1 to 3 (docs/TIERS.md §3, change both together).
 * The tier is always rolled before the item, so adding an item never changes the odds of another tier.
 */
public enum LootOdds {
    WEAPON(3, new int[][] {{40, 45, 14, 1}, {10, 40, 38, 12}, {0, 0, 67, 33}}),
    /** Passives and accessories. They add up, so their Rares have to stay rare. */
    CARRIED(4, new int[][] {{80, 16, 3, 1}, {35, 50, 13, 2}, {0, 62, 30, 8}}),
    /** The first chest a player pays for in a run: a weapon worth building on. */
    FIRST_WEAPON(3, new int[][] {{0, 0, 85, 15}});

    /** A tier with fewer items than this gets that fraction of its share, and the rest goes to the tier below. */
    private final int full;
    private final int[][] rows;

    LootOdds(int full, int[][] rows) {
        this.full = full;
        this.rows = rows;
    }

    /** @param held how many items of each tier can drop at all, whoever is asking */
    public double[] odds(int grade, int[] held) {
        int[] row = rows[Math.clamp(grade, 1, rows.length) - 1];
        double[] out = new double[row.length];
        for (int t = 0; t < row.length; t++) out[t] = row[t];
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
        double[] odds = odds(grade, held);
        double at = Luck.best(random, luck) * 100;
        for (Tier tier : Tier.values()) {
            at -= odds[tier.ordinal()];
            if (at < 0) return tier;
        }
        return Tier.COMMON;
    }
}
