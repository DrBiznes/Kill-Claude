package com.killclaude.world.hub;

/**
 * The hub's day (docs/HUB.md §5b): five minutes of day and five of night, over and over. Only the hub has one, before the first win and
 * after it; every world of a run keeps its own hour.
 * It follows from the world's clock, so everybody on the island sees the same sun. Only what is seen changes: to the server it is always day there, and
 * nothing spawns or sleeps by it.
 */
public final class HubDay {
    private HubDay() {}

    /** In ticks. */
    public static final int DAY = 5 * 60 * 20, NIGHT = 5 * 60 * 20;
    /** A new world starts in the morning, with the sun well up. */
    private static final int START = DAY / 5;

    /** How far the sun has gone round, as the game counts it: 0 is noon, 0.25 sunset, 0.5 midnight, 0.75 sunrise. */
    public static float sun(double gameTime) {
        double at = (gameTime + START) % (DAY + NIGHT);
        if (at < 0) at += DAY + NIGHT;
        // From rising to setting through the day, and the rest of the way round by night.
        double turn = at < DAY ? 0.75 + 0.5 * at / DAY : 0.25 + 0.5 * (at - DAY) / NIGHT;
        return (float) (turn % 1);
    }
}
