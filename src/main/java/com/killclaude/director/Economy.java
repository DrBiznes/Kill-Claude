package com.killclaude.director;

import com.killclaude.items.Tier;
import org.jetbrains.annotations.Nullable;

/**
 * What a layer pays and what its chests cost, in Tokens, and how fast it gets harder. First guesses, mirrored in
 * docs/LOOT.md; change both together. Enemies pay on top of this, by their health (items/Tokens).
 */
public final class Economy {
    private Economy() {}

    // Chests: the price each player pays for their own loot.
    public static final int SMALL_PRICE = 10, LARGE_PRICE = 25, GOLDEN_PRICE = 60;
    /** How much of a layer's chest spots hold a chest in one run. */
    public static final double SPOTS_FILLED = 0.7;
    /** Of the chests in play. */
    public static final double LARGE_SHARE = 0.25;
    /** This many small chests always stand at the open spots nearest the combat shrine. */
    public static final int STARTERS = 3;

    // The shop: you see what you get, so one thing costs about what a small or large chest does.
    // By tier, Common first.
    private static final int[] SHOP_WEAPON = {12, 20, 30, 55}, SHOP_ITEM = {10, 15, 25, 50}, SHOP_OTHER = {8, 10, 20, 40};

    public static int shopPrice(LootRolls.Kind kind, @Nullable Tier tier) {
        int[] prices = switch (kind) {
            case WEAPON -> SHOP_WEAPON;
            case ITEM -> SHOP_ITEM;
            default -> SHOP_OTHER;
        };
        return prices[tier == null ? 0 : tier.ordinal()];
    }

    // The canteen: food is a small tax and never the reason to skip a chest. A branch pays about 100.
    public static final int BREAD_PRICE = 2, STEAK_PRICE = 4, CARROT_PRICE = 6;

    // The combat shrine: with what its enemies drop, about three small chests.
    public static final int COMBAT_BUDGET = 14, COMBAT_WAVES = 3, COMBAT_PAY = 16;

    // Branches: the main income, about 100 each with what the enemies in them drop.
    public static final int ROOM_PAY = 5, WOOL_PAY = 45, STASH_PAY = 8;

    // Difficulty: a step for each finished branch and each finished layer, and a clock that runs only in the main area.
    public static final double STEP_PER_BRANCH = 0.15, STEP_PER_LAYER = 0.15, PER_MINUTE = 0.025, MAX_DIFFICULTY = 2.5;
    /** How much of the difficulty also goes into enemy health. */
    public static final double HEALTH_SHARE = 0.5;

    /** @param clock ticks spent in the main areas. All three count over the whole run */
    public static double difficulty(int layers, int branches, int clock) {
        return Math.min(MAX_DIFFICULTY, 1 + layers * STEP_PER_LAYER + branches * STEP_PER_BRANCH + clock / 1200.0 * PER_MINUTE);
    }

    public static double health(double difficulty) {
        return 1 + (difficulty - 1) * HEALTH_SHARE;
    }
}
