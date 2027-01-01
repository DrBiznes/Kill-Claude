package com.killclaude.combat.loot;

/** Numbers for weapon loot and the weapon shrine. Mirrored in docs/m1b/arsenal.md §12 and docs/TIERS.md §3; change them together. The odds of each tier are in director/LootOdds. */
public final class LootTuning {
    private LootTuning() {}

    /** Holding at most this many weapons, no spellbooks: a book can't carry a fight, so an early roll is something you can. */
    public static final int FEW_WEAPONS = 1;

    /** From this many weapons on, chests lean towards passives: about 8 a layer would empty the pool. */
    public static final int ENOUGH_WEAPONS = 4;
    /** Out of 100: how often a small chest's second thing is an Update for the Hotfix and not a passive. */
    public static final int SMALL_UPDATE = 25;

    /** Out of 100: how often a branch's supply chest has a spellbook for somebody who lacks one. */
    public static final int SUPPLY_BOOK = 12;

    /** Out of 100: how often the last boss of a layer leaves a weapon among its passives. Never more than one (james, 2026-12-30). */
    public static final int BOSS_WEAPON = 35;

    /** How often each weapon of an ordinary weapon chest is a Rare and no Uncommon, layer 1 first; later layers use the last. */
    public static final double[] PLAIN_CHEST_RARE = {0.05, 0.2, 0.2};

    /** A medical chest: how many times the usual healing, and out of 100 how often a Heart Piece. */
    public static final int MEDICAL_STACK = 2, MEDICAL_HEART = 30;
    /** How much likelier the sort of weapon is that the director's note on a chest leans towards. */
    static final double LEAN = 4;

    /** What a sort of weapon counts for in a tier where it has a single weapon to give: otherwise that one comes up as often as a whole sort does. */
    static final double LONE = 0.5;

    /** Whoever picked a starting set gets that sort of weapon this often outright; the rest of the time it comes up as for anyone. The odds of a tier stay as they are. */
    static final double KIT_WEAPON = 0.75;
    /** Close Reading, Bullet Points and Spell Check: how often one copy makes a weapon of its sort outright, on top of the starting set's pull. */
    public static final double PULL = 0.25;
    /** How much likelier a passive of the same sort is, among those of its tier. */
    public static final double KIT_PASSIVE = 2.5;

    /** A looted gun comes with this many magazines of bullets, within the limits below. */
    public static final int AMMO_MAGAZINES = 3;
    public static final int AMMO_MIN = 24;
    public static final int AMMO_MAX = 96;

    // --- Versions ---------------------------------------------------------------------------------------

    /** One for each layer. */
    public static final int VERSIONS = 4;
    /** How much more each version hits for, of the first one's damage. More than a layer adds to enemy health by itself (director/Economy.LAYER_HEALTH), so an old weapon falls behind and a new one does not. */
    public static final double VERSION_DAMAGE = 0.25;

    // --- Weapon shrine --------------------------------------------------------------------------------

    /** Chance that a reroll comes back one tier higher, by layer (layer 1 first; later layers use the last). */
    static final double[] REROLL_UPGRADE_CHANCE = {0.25, 0.30, 0.35, 0.40};
    /**
     * The same for the step from Rare to Legendary. Far less: at the chance above, three gambles on layer 1 made a Legendary of the
     * first chest's Rare weapon more often than not, for the price of three small chests (docs/TIERS.md §3b).
     */
    public static final double[] REROLL_LEGENDARY_CHANCE = {0.02, 0.05, 0.10};
    /** A gamble from start to end, and in it: how long the light of the tier shines before the weapon appears, and how long that is on show. */
    public static final int GAMBLE_TICKS = 78, GAMBLE_LIGHT = 10, GAMBLE_SHOWN = 14;
    /** An update, and how many blows of the hammer it takes. */
    public static final int UPDATE_TICKS = 32, UPDATE_BLOWS = 4;
}
