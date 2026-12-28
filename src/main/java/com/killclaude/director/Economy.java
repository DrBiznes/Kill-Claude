package com.killclaude.director;

import com.killclaude.items.Tier;
import com.killclaude.rooms.chest.ChestKind;
import com.killclaude.rooms.level.Site;
import org.jetbrains.annotations.Nullable;

/**
 * What a layer pays and what its chests cost, in Tokens, and how fast it gets harder. First guesses, mirrored in
 * docs/LOOT.md; change both together. The sums are tested in dev/EconomyGameTests.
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
    private static final int[] SHOP_WEAPON = {20, 35, 55, 100}, SHOP_ITEM = {15, 20, 40, 80};

    public static int shopPrice(LootRolls.Kind kind, @Nullable Tier tier, int layer) {
        int[] prices = switch (kind) {
            case WEAPON -> SHOP_WEAPON;
            default -> SHOP_ITEM;
        };
        return price(prices[tier == null ? 0 : tier.ordinal()], layer);
    }

    // The canteen: a helping costs what a small chest does, so you choose between the two.
    public static final int BREAD_PRICE = 15, STEAK_PRICE = 20, PATCH_PRICE = 15;

    public static int mealPrice(Meal meal, int layer) {
        return price(meal.price, layer);
    }

    // The weapon shrine: the first gamble on a layer, what each further one adds, and an update for each version it brings.
    public static final int REROLL_PRICE = 15, REROLL_STEP = 10, UPDATE_PRICE = 20;

    // The combat shrine: with what its enemies drop, about three small chests.
    public static final int COMBAT_BUDGET = 14, COMBAT_WAVES = 3, COMBAT_PAY = 20;

    // Branches: the main income. About half of it is what their enemies drop.
    public static final int ROOM_PAY = 8, WOOL_PAY = 45, STASH_PAY = 15;

    /** What the sand yacht pulls out of the dunes: the first crate and the second. */
    public static final int[] HAUL_PAY = {15, 25};

    /**
     * An enemy is worth its health divided by this, at least 1, and this many times as much on each further layer. That is less than prices rise,
     * because the enemies there are also more, and tougher.
     */
    private static final double HP_PER_TOKEN = 4, COINS_PER_LAYER = 1.3;
    /** A coin pays everyone, and each player after the first brings 60% more enemies. Most of that comes off again, so that a big party is not rich. */
    private static final double LESS_PER_PLAYER = 0.45;

    /** As much threat as a branch's fights can have before each enemy pays less: otherwise one that is all fighting pays five times what a quiet one does. */
    private static final double FULL_PAY_BUDGET = 30;

    /** What part of its coins an enemy pays in this level's fights. A main area pays in full. */
    public static double share(Site site) {
        if (!site.chestSpots.isEmpty()) return 1;
        return Math.min(1, FULL_PAY_BUDGET / Math.max(1, site.fights.stream().mapToInt(Site.Fight::budget).sum()));
    }

    /**
     * What an enemy pays each of so many players.
     *
     * @param health its most, times its {@link #share}
     */
    public static int worth(double health, int party, int layer) {
        return Math.max(1, (int) Math.round(health / HP_PER_TOKEN * Math.pow(COINS_PER_LAYER, Math.max(0, layer - 1)) / (1 + LESS_PER_PLAYER * (Math.max(1, party) - 1))));
    }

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
