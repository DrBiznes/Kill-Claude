package com.killclaude.combat.loot;

/** Numbers for weapon loot and the Reroll Shrine. Mirrored in docs/m1b/arsenal.md §12; change both together. */
public final class LootTuning {
    private LootTuning() {}

    /** Loot tiers 1 to 3. Rows: tier. Columns: Common, Uncommon, Rare, Legendary, out of 100. */
    static final int[][] RARITY_WEIGHTS = {
            {30, 45, 22, 3},
            {10, 40, 38, 12},
            {0, 15, 57, 28},
    };

    /** The first chest a player pays for in a run always holds a weapon with these odds: Rare or better. */
    static final int[] FIRST_FIND_WEIGHTS = {0, 0, 85, 15};

    /** Holding at most this many weapons, no spellbooks: a book can't carry a fight, so an early roll is something you can. */
    public static final int FEW_WEAPONS = 1;

    /** A looted gun comes with this many magazines of bullets, within the limits below. */
    public static final int AMMO_MAGAZINES = 3;
    public static final int AMMO_MIN = 24;
    public static final int AMMO_MAX = 96;

    // --- Reroll Shrine --------------------------------------------------------------------------------

    /** Chance that a reroll comes back one tier higher, by layer (layer 1 first; later layers use the last). */
    static final double[] REROLL_UPGRADE_CHANCE = {0.25, 0.30, 0.35, 0.40};
    /** Tokens for the first reroll of a layer, and added for each one after it, per player. */
    public static final int REROLL_BASE_PRICE = 10;
    public static final int REROLL_PRICE_STEP = 5;
    /** The shrine shows other guns for this long before it hands one back. */
    public static final int REROLL_TICKS = 60;
    public static final int REROLL_CYCLE_TICKS = 4;
}
