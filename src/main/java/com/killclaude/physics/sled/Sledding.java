package com.killclaude.physics.sled;

import com.killclaude.physics.yacht.Rut;

/**
 * How the sled moves along its {@link Rut}: only numbers, no world. The rope takes it from the bottom to the top. From there its
 * weight does it: steeper is faster, and nothing but the brake at the bottom stops it. Bends throw it outwards, and its crew can lean.
 */
public final class Sledding {
    /** Landings of the rut. */
    public static final int BOTTOM = 0, TOP = 1;
    /** How far to a side it gets, and how much the ice rises there: by this times the square of the way. */
    public static final double WIDE = 1.5, BANK = 0.1;
    /** This far up a side it touches a gate. In a bend at full speed with everybody leaning outwards; not by the bend alone. */
    public static final double AT_GATE = 1.15;
    static final double TOW = 7, FASTEST = 20;

    private static final double WEIGHT = 30, RUBS = 0.25, AIR = 0.016, CREEP = 4, BRAKE = 6, PULL = 3;
    private static final double LEANS = 1.05, THROWN = 0.045, MOST_THROWN = 0.75, STIFF = 22, DAMP = 7;
    /** Softer than the world's, so that a jump is felt and the crew stays on. */
    private static final double FALL = 15;

    public enum Phase { BOTTOM, TOWED, TOP, RIDES }

    private final Rut rut;
    private Phase phase = Phase.BOTTOM;
    double s, speed;
    /** Over the rut's own height, in the world, and how fast it rises. */
    double y, rise;
    /** To the left of the middle, and how fast it gets there. */
    double side, drift;
    /** Where the crew stands: -1 is all to the right, 1 all to the left. */
    private double lean;
    private boolean flies;
    private double thump;

    public Sledding(Rut rut) {
        this.rut = rut;
        s = rut.landing(BOTTOM);
        y = rut.at(s).y;
    }

    public Phase phase() {
        return phase;
    }

    public boolean lies() {
        return phase == Phase.BOTTOM || phase == Phase.TOP;
    }

    public double speed() {
        return speed;
    }

    public double along() {
        return s;
    }

    public double side() {
        return side;
    }

    public boolean flies() {
        return flies;
    }

    public void lean(double to) {
        lean = Math.clamp(to, -1, 1);
    }

    /** From a station on to the other one. */
    public void go() {
        if (phase == Phase.BOTTOM) phase = Phase.TOWED;
        else if (phase == Phase.TOP) phase = Phase.RIDES;
    }

    /** How hard it last came down, blocks per second. Reading it clears it. */
    double landed() {
        double was = thump;
        thump = 0;
        return was;
    }

    public void step(double dt) {
        if (!lies()) {
            double left = rut.ahead(s, rut.landing(phase == Phase.TOWED ? TOP : BOTTOM));
            if (left < 0.06 || left > rut.length() - 1) {
                s = rut.landing(phase == Phase.TOWED ? TOP : BOTTOM);
                speed = 0;
                phase = phase == Phase.TOWED ? Phase.TOP : Phase.BOTTOM;
            } else {
                double stops = Math.sqrt(2 * BRAKE * left) * 0.8 + 0.1;
                if (phase == Phase.TOWED) {
                    speed = Math.min(stops, Math.min(TOW, speed + PULL * dt));
                } else {
                    // In the air nothing pulls it on and little slows it down.
                    double slope = rut.slope(s), pull = flies ? 0 : -WEIGHT * slope / Math.sqrt(1 + slope * slope) - RUBS;
                    speed = Math.max(speed + (pull - AIR * speed * speed) * dt, Math.min(CREEP, speed + PULL * dt));
                    speed = Math.min(stops, Math.min(FASTEST, speed));
                }
            }
        }
        double before = rut.at(s).y;
        s = rut.wrap(s + speed * dt);
        double ground = rut.at(s).y, climb = (ground - before) / dt;
        rise -= FALL * dt;
        y += rise * dt;
        if (y <= ground) {
            if (flies) thump = Math.max(thump, climb - rise);
            y = ground;
            rise = climb;
        }
        flies = y > ground + 0.12;

        // On the rope and in a station it stays in the middle.
        double wants = phase == Phase.RIDES ? lean * LEANS * Math.min(1, speed / 8) - Math.clamp(rut.bend(s) * speed * speed * THROWN, -MOST_THROWN, MOST_THROWN) : 0;
        drift += ((wants - side) * STIFF - drift * DAMP) * dt;
        side += drift * dt;
        if (Math.abs(side) > WIDE) {
            side = Math.copySign(WIDE, side);
            drift = 0;
        }
    }

    double pitch() {
        return Math.atan(rut.slope(s)) * (flies ? 0.5 : 1);
    }

    /** As the ice lies where it is. */
    double roll() {
        return Math.atan(2 * BANK * side);
    }

    double height() {
        return y + BANK * side * side;
    }
}
