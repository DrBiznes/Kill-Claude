package com.killclaude.combat.loot;

/** Numbers for weapon loot and the Reroll Shrine. Mirrored in docs/m1b/arsenal.md §12 and docs/TIERS.md §3; change them together. The odds of each tier are in director/LootOdds. */
public final class LootTuning {
    private LootTuning() {}

    /** Holding at most this many weapons, no spellbooks: a book can't carry a fight, so an early roll is something you can. */
    public static final int FEW_WEAPONS = 1;

    /** From this many weapons on, chests lean towards passives: about 8 a layer would empty the pool. */
    public static final int ENOUGH_WEAPONS = 4;
    /** Out of 100: a small chest's weapon before and after that, and a large chest's after. */
    public static final int SMALL_WEAPON = 45, SMALL_WEAPON_ENOUGH = 15, LARGE_WEAPON_ENOUGH = 50;

    /** A medical chest: how many times the usual healing, and out of 100 how often a Heart Piece. */
    public static final int MEDICAL_STACK = 2, MEDICAL_HEART = 30;
    /** How much likelier the sort of weapon is that the director's note on a chest leans towards. */
    static final double LEAN = 4;

    /** Whoever picked a starting set gets that sort of weapon this often outright; the rest of the time it comes up as for anyone. The odds of a tier stay as they are. */
    static final double KIT_WEAPON = 0.5;
    /** How much likelier a passive or accessory of the same sort is, among those of its tier. */
    public static final double KIT_PASSIVE = 2.5;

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
