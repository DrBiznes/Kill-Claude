package com.killclaude.camera.client;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * One picture of a film, between two cuts: the camera goes from one {@link Key} to the other.
 *
 * @param pace   how it gets there
 * @param swing  degrees the view rolls to either side on top, like a pendulum
 * @param swings how often
 * @param weight its share of the time, among the shots it shares it with
 * @param aside  degrees the camera looks to the left of the boss
 */
record Shot(Key from, Key to, Pace pace, double swing, double swings, double weight, double aside) {
    enum Pace {
        /** Starts and stops gently. */
        SMOOTH,
        EVEN,
        /** Fast at first. */
        SETTLE,
        /** There within a third of the time, then it only stands: a crash zoom. */
        SNAP,
        /** Slow at first, then away. */
        RUSH
    }

    static Shot of(Key from, Key to) {
        return new Shot(from, to, Pace.SMOOTH, 0, 0, 1, 0);
    }

    Shot pace(Pace pace) {
        return new Shot(from, to, pace, swing, swings, weight, aside);
    }

    Shot swing(double degrees, double times) {
        return new Shot(from, to, pace, degrees, times, weight, aside);
    }

    Shot weight(double weight) {
        return new Shot(from, to, pace, swing, swings, weight, aside);
    }

    /** The boss stands to the right of the middle by so many degrees, with room for its name on the left. */
    Shot aside(double degrees) {
        return new Shot(from, to, pace, swing, swings, weight, degrees);
    }

    /** How much of the way to its places the camera can go without a wall between, 0 to 1. */
    double fit(Stage stage) {
        double fit = 1;
        for (double s : new double[] {0, 0.5, 1}) {
            Key key = from.party() == to.party() ? from.mix(to, s) : s < 0.5 ? from : to;
            Vec3 origin = stage.origin(key);
            fit = Math.min(fit, ShoulderView.free(stage.boss, origin, stage.place(key).subtract(origin)));
        }
        return fit;
    }

    /**
     * @param s   0 to 1 through the shot
     * @param fit from {@link #fit}
     */
    View at(double s, Stage stage, double fit, float partialTick) {
        double way = switch (pace) {
            case SMOOTH -> View.ease(s);
            case EVEN -> Mth.clamp(s, 0, 1);
            case SETTLE -> View.easeOut(s);
            case SNAP -> View.easeOut(s / 0.3);
            case RUSH -> Math.pow(Mth.clamp(s, 0, 1), 2.4);
        };
        // Round the boss it goes in an arc. From the player to the boss, straight.
        Vec3 at = from.party() == to.party() ? pulled(stage, from.mix(to, way), fit) : pulled(stage, from, fit).lerp(pulled(stage, to, fit), way);
        double look = Mth.lerp(way, from.look(), to.look());
        float fov = (float) Mth.lerp(way, from.fov(), to.fov());
        double roll = Mth.lerp(way, from.roll(), to.roll()) * stage.hand + swing * Math.sin(s * swings * Math.PI * 2);
        View view = View.towards(at, stage.target(look, partialTick), fov);
        return new View(view.at(), view.pitch(), (float) (view.yaw() - aside), (float) roll, fov);
    }

    private static Vec3 pulled(Stage stage, Key key, double fit) {
        Vec3 origin = stage.origin(key);
        Vec3 way = stage.place(key).subtract(origin);
        // Rather through a wall than inside the boss.
        double least = key.party() || key.up() > 1.2 ? 0.2 : Math.min(1, (stage.wide * 0.5 + 1.2) / Math.max(0.01, way.horizontalDistance()));
        return origin.add(way.scale(Math.max(least, fit >= 0.97 ? 1 : fit * 0.93)));
    }
}
