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
    public static final int SMALL_PRICE = 10, WEAPON_PRICE = 20, MEDICAL_PRICE = 10, LARGE_PRICE = 25, GOLDEN_PRICE = 60;
    /** How much of a layer's chest spots hold a chest in one run. */
    public static final double SPOTS_FILLED = 0.7;
    /** Of the chests in the open. What is left is small, and that is about half. */
    public static final double LARGE_SHARE = 1 / 6.0, WEAPON_SHARE = 0.2, MEDICAL_SHARE = 0.12;
    /** How often one of the large ones is golden, on a map whose secrets hold the golden chest. */
    public static final double GOLDEN_IN_THE_OPEN = 0.1;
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
    public static final int BREAD_PRICE = 2, STEAK_PRICE = 4, PATCH_PRICE = 5;

    // The combat shrine: with what its enemies drop, about three small chests.
    public static final int COMBAT_BUDGET = 14, COMBAT_WAVES = 3, COMBAT_PAY = 16;

    // Branches: the main income, about 100 each with what the enemies in them drop.
    public static final int ROOM_PAY = 5, WOOL_PAY = 45, STASH_PAY = 8;

    // Difficulty, in the shape Risk of Rain 2 has it: what a run has done so far adds up, and every layer behind it multiplies the
    // sum. Where they count minutes, we count finished branches and the minutes in the main area. docs/LOOT.md compares the two.
    public static final double STEP_PER_BRANCH = 0.08, PER_MINUTE = 0.025, PER_LAYER = 1.15, MAX_DIFFICULTY = 2.5;
    /** How much of the difficulty also goes into enemy health, a boss's health, and how hard they all hit. */
    public static final double HEALTH_SHARE = 0.8, BOSS_HEALTH_SHARE = 0.4, HIT_SHARE = 0.4;

    /**
     * @param pace     how fast it rises, from the run's temperature
     * @param layer    the one the party is in, from 1
     * @param branches finished in the whole run
     * @param clock    ticks spent in the main areas of the whole run
     */
    public static double difficulty(double pace, int layer, int branches, int clock) {
        double soFar = 1 + pace * (branches * STEP_PER_BRANCH + clock / 1200.0 * PER_MINUTE);
        return Math.min(MAX_DIFFICULTY, soFar * Math.pow(PER_LAYER, layer - 1));
    }

    public static double health(double difficulty) {
        return 1 + (difficulty - 1) * HEALTH_SHARE;
    }

    /** Less than for the others: a boss should not take twice as long, only stay worth fighting. */
    public static double bossHealth(double difficulty) {
        return 1 + (difficulty - 1) * BOSS_HEALTH_SHARE;
    }

    /** What an enemy's hit on a player is multiplied by, before the temperature's own share. */
    public static double hits(double difficulty) {
        return 1 + (difficulty - 1) * HIT_SHARE;
    }
}
