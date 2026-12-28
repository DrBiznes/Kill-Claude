package com.killclaude.physics.page;

import java.util.ArrayList;
import java.util.List;

/**
 * How a leaf turns and what it throws, as pure numbers.
 *
 * <p><b>Nobody is ever under it.</b> What stood on the front would lie between two pages once the leaf is over. So the leaf
 * throws everything so high that it passes below, and it comes down on the back. That only works while the leaf is short: what
 * flies must be further from the hinge than the leaf's edge while the two change places.
 *
 * <p>Distances are from the hinge, angles are 0 while the leaf lies on the side it starts from and pi when it is over.
 */
public final class Turning {
    private Turning() {}

    /** The leaf in blocks: where it begins beside the hinge, where it ends, and half its thickness. */
    public static final double INNER = 2, OUTER = 14, HALF_THICK = 0.5;
    /** Seconds the leaf rises slowly, and then until it lies. */
    public static final double LIFT = 0.25, OVER = 1.45;
    /** Where the slow part ends. */
    public static final double START = Math.toRadians(12);
    /** Blocks per tick upwards for whoever is thrown, about 19 blocks high. */
    public static final double LEAP = 2.05;
    /** Ticks everything leaves before the leaf moves. A moving floor adds its own speed to theirs, and they would come down anywhere. */
    public static final int AHEAD = 4;

    /** How much higher loose things go than people, so that a crate passes over whoever crosses beside it. */
    private static final double OVER_HEADS = 6;
    private static final double GRAVITY = 0.08, FALL_DRAG = 0.98, AIR_DRAG = 0.91, FLOOR = 0.6;

    /** The curve of a throw by Minecraft's rules, a value for each tick: blocks up, and the share of the way across. Loose things are led along the same one. */
    private static final double[] UP, ACROSS;
    /** Ticks from the throw until everybody is down. */
    public static final int TICKS;

    static {
        List<Double> up = new ArrayList<>(List.of(0.0)), across = new ArrayList<>(List.of(0.0));
        // One round of drag comes off before the first step.
        double speed = (LEAP - GRAVITY) * FALL_DRAG, step = 1;
        while (up.getLast() > 0 || speed > 0) {
            up.add(Math.max(0, up.getLast() + speed));
            across.add(across.getLast() + step);
            speed = (speed - GRAVITY) * FALL_DRAG;
            step *= AIR_DRAG;
        }
        TICKS = up.size() - 1;
        UP = up.stream().mapToDouble(d -> d).toArray();
        ACROSS = across.stream().mapToDouble(d -> d).toArray();
    }

    /** The leaf's angle, seconds after the start. */
    public static double angle(double seconds) {
        if (seconds <= 0) return 0;
        if (seconds < LIFT) return START * Math.pow(seconds / LIFT, 2);
        double x = (seconds - LIFT) / OVER;
        if (x >= 1) return Math.PI;
        double rise = x * x;
        return START + (Math.PI - START) * rise / (rise + (1 - x) * (1 - x));
    }

    private static double at(double[] curve, double ticks) {
        int tick = (int) Math.max(0, Math.min(TICKS - 1, ticks));
        return curve[tick] + (curve[tick + 1] - curve[tick]) * Math.max(0, Math.min(1, ticks - tick));
    }

    /**
     * How far a loose thing has gone round the hinge, 0 to pi. All of them turn as one, so none hits another, and since that
     * lifts them on the way, they pass above people.
     */
    public static double round(double ticks) {
        return Math.acos(Math.max(-1, Math.min(1, 1 - 2 * at(ACROSS, ticks) / ACROSS[TICKS])));
    }

    /** How high somebody is over where they were thrown from, for whoever has no weight of their own. */
    public static double height(double ticks) {
        return at(UP, ticks);
    }

    /** The share of the way across they have done by then, 0 to 1. */
    public static double across(double ticks) {
        return at(ACROSS, ticks) / ACROSS[TICKS];
    }

    /** How much higher than that turn it is. {@code end} is what it needs to come down on the leaf and not in it. */
    public static double lift(double ticks, double end) {
        return at(UP, ticks) + OVER_HEADS * Math.sin(round(ticks)) + end * Math.min(1, ticks / TICKS);
    }

    /**
     * Blocks per tick sideways that carry somebody {@code distance} far, if they touch no key.
     *
     * @param player a player's own game gets the push between two steps, so the floor slows it once more before they move
     */
    public static double sideways(double distance, boolean onGround, boolean player) {
        double floor = AIR_DRAG * (onGround ? FLOOR : 1);
        return distance / ((1 + floor * ACROSS[TICKS - 1]) * (player ? floor : 1));
    }

    /** Blocks per tick up, for the same reason. */
    public static double upwards(boolean player) {
        return player ? LEAP : (LEAP - GRAVITY) * FALL_DRAG;
    }
}
