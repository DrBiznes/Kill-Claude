package com.killclaude.director;

import com.killclaude.items.Tier;
import com.killclaude.rooms.chest.ChestKind;
import org.jetbrains.annotations.Nullable;

/**
 * What a layer pays and what its chests cost, in Tokens, and how fast it gets harder. First guesses, mirrored in
 * docs/LOOT.md; change both together. Enemies pay on top of this, by their health (items/Tokens).
 */
public final class Economy {
    private Economy() {}

    /** Prices and pay are this many times as high on each further layer. */
    public static final double MORE_PER_LAYER = 1.5;

    /** What something costs on this layer, if it costs that on the first: in steps of five, so that prices are easy to compare. */
    public static int price(int first, int layer) {
        return layer <= 1 ? first : (int) Math.round(more(first, layer) / 5) * 5;
    }

    /** What something pays on this layer, if it pays that on the first. */
    public static int pay(int first, int layer) {
        return (int) Math.round(more(first, layer));
    }

    private static double more(int first, int layer) {
        return first * Math.pow(MORE_PER_LAYER, Math.max(0, layer - 1));
    }

    // Chests: the price each player pays for their own loot, on layer 1.
    public static final int SMALL_PRICE = 15, WEAPON_PRICE = 35, MEDICAL_PRICE = 15, LARGE_PRICE = 45, GOLDEN_PRICE = 120;

    public static int chestPrice(ChestKind kind, int layer) {
        return price(kind.price, layer);
    }

    /** Chests in the open in every layer, at a few of its many spots, and with a lucky party up to {@code MORE_CHESTS} more: one for each point of luck. */
    public static final int CHESTS = 10, MORE_CHESTS = 4;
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
