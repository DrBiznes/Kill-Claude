package com.killclaude.ranch;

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
}
