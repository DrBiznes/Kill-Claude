package com.killclaude.combat.loot;

import com.killclaude.items.Tier;

/**
 * How hard a weapon of each tier should hit (docs/TIERS.md §2a): damage a second on one enemy, when everything lands, reloads and
 * recharges counted, at version 1 and with no items. The numbers of every weapon are set to these; the tests of each kind check it.
 */
public final class TierPower {
    private TierPower() {}

    /** What is used from afar does this much of what a melee weapon of its tier does: it is paid for in safety. */
    public static final double RANGED = 0.7;
    /** A wand whose shots find their own way gives up this much more. */
    public static final double SEEKING = 0.85;
    /** One whose every hit is a blast that hurts all who stand near gives up this much on the one it was aimed at. */
    public static final double AREA = 0.8;
    /** How far from its tier's number a weapon may be. */
    public static final double SLACK = 0.1;

    /** Blades and everything else used at arm's length. */
    public static double melee(Tier tier) {
        return switch (tier) {
            case COMMON -> 40;
            case UNCOMMON -> 46;
            case RARE -> 54;
            case LEGENDARY -> 64;
        };
    }

    /** Guns, wands and what one throws. */
    public static double ranged(Tier tier) {
        return melee(tier) * RANGED;
    }

    public static boolean fits(double is, double should) {
        return Math.abs(is - should) <= should * SLACK;
    }
}
