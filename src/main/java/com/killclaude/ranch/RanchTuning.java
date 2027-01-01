package com.killclaude.ranch;

import com.killclaude.ranch.food.Ingredient;
import java.util.List;

/** Every number of the ranch in one place (docs/RANCH.md §2, §4 to §6). All of them are guesses until played. */
public final class RanchTuning {
    private RanchTuning() {}

    /** What one thing done in a run pays each player. Cloth and crests are its world's own; a world without an outfit pays timber alone. */
    public record Pay(int timber, int cloth, int crests) {}

    /** For a wool brought home, and for a layer's last boss. */
    public static final Pay WOOL = new Pay(1, 1, 0), BOSS = new Pay(2, 0, 1);

    /** Timber for level 1, 2 and 3 of a play thing. */
    static final int[] PLAY = {3, 6, 10};
    /** Timber for level 2 and 3 of a room in the house. Its first level is there from the start. */
    static final int[] ROOM = {5, 9};
    /** How many layer bosses a player must ever have beaten for level 1, 2 and 3 of anything. */
    static final int[] BOSSES = {0, 1, 4};

    /** Percent at level 1, 2 and 3 of the play thing. */
    static final int[] SMALL = {4, 7, 10}, BIG = {5, 10, 15};
    /** The most a play thing, a treat and whatever else may add up to, in percent. */
    static final int MOST_PUNCH = 25, MOST_RECHARGE = 25, MOST_SIZE = 30, MOST_LINGER = 30;

    /**
     * What the garden brings each time it grows, one of each, in turns. Two branches, a usual run, are one of every food: a meal (two), a treat
     * (one) and one left over. Three are six, enough for a feast (four) and a treat.
     */
    public static final List<List<Ingredient>> GROWS = List.of(List.of(Ingredient.WHEAT, Ingredient.APPLE, Ingredient.DYE_FLOWER), List.of(Ingredient.CARROT, Ingredient.FISH, Ingredient.DYE_FLOWER));
    /** How often it grows for one run at most, once for each branch. */
    public static final int GROWS_MOST = 3;
    /** Percent a treat adds to its stat. */
    public static final int TREAT = 15;
    /** How many of the four meals' boosts the Ranch Feast has. */
    public static final int FEAST_PICKS = 2;
    /** What a meal gives: HP on top, the part of its hunger one is spared, charges, and the part of all Tokens that comes on top. */
    public static final double MEAL_HEALTH = 2, MEAL_HUNGER = 0.2, MEAL_TOKENS = 0.1;
    public static final int MEAL_CHARGES = 1;
}
