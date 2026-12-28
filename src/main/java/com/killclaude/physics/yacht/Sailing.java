package com.killclaude.physics.yacht;

/**
 * How a yacht moves along its {@link Rut}: only numbers, no world. The sail pulls towards a speed, hills take and give some,
 * gusts come round regularly, and over a crest that falls away faster than it can drop it flies.
 */
public final class Sailing {
    /** Steps of the sail, and the speed each one pulls towards, blocks per second. */
    public static final int FULL = 3;
    private static final double[] SPEED = {0, 8, 14, 20};
    private static final double PULL = 0.9, MOST_PULL = 8, DRAG = 6, HILLS = 6;
    /** However steep it is, a set sail keeps it at this speed. */
    private static final double CREEP = 4;
    /** A gust every so many seconds, for so long, and how much more it pulls. */
    static final double GUST_EVERY = 12, GUST_LASTS = 3, GUST = 1.25;
    /** Softer than the world's, so that a jump is felt. The crew falls faster than this and stays on the deck. */
    private static final double FALL = 15;
    private static final double BY_ITSELF = 14;

    private final Rut rut;
    double s, speed;
    /** Over the rut, and how fast the deck rises. */
    double y, rise;
    private double seconds;
    private int sail;
    private double target = -1;
    private boolean flies;
    /** How hard it last came down, blocks per second; read and cleared by {@link #landed()}. */
    private double thump;

    public Sailing(Rut rut) {
        this.rut = rut;
        s = rut.landing(0);
        y = rut.at(s).y;
    }

    /** What a step of the sail pulls towards, blocks per second. */
    static double speed(int sail) {
        return SPEED[sail];
    }

    /** Lies at this landing from now on, as if it had always been there. */
    void moor(int landing) {
        s = rut.landing(landing);
        y = rut.at(s).y;
        speed = rise = 0;
        sail = 0;
        target = -1;
    }

    public int sail() {
        return sail;
    }

    /** Setting the sail takes the helm back from wherever it was going by itself. Taking it all in lets it run on to the next landing it can stop at. */
    public void sail(int step) {
        sail = Math.clamp(step, 0, FULL);
        target = -1;
        if (sail > 0 || speed < 0.01) return;
        double least = speed * speed / (2 * DRAG) + 2, best = 1e9;
        for (int again = 0; again < 2; again++) for (double landing : rut.landings) {
            double way = rut.ahead(s, landing) + again * rut.length();
            if (way < least || way >= best) continue;
            best = way;
            target = landing;
        }
    }

    /** Sail down, and on to this landing by itself. */
    public void send(int landing) {
        sail = 0;
        target = rut.landing(landing);
    }

    public boolean sent() {
        return target >= 0;
    }

    /** Lies still at this landing. */
    public boolean liesAt(int landing) {
        double off = rut.ahead(s, rut.landing(landing));
        return speed < 0.01 && Math.min(off, rut.length() - off) < 1.5;
    }

    public boolean flies() {
        return flies;
    }

    public boolean gust() {
        return seconds % GUST_EVERY > GUST_EVERY - GUST_LASTS;
    }

    public double speed() {
        return speed;
    }

    public double along() {
        return s;
    }

    double landed() {
        double was = thump;
        thump = 0;
        return was;
    }

    public void step(double dt) {
        seconds += dt;
        if (target >= 0) {
            double left = rut.ahead(s, target);
            if (left < 0.06 || left > rut.length() - 1.0) {
                s = target;
                speed = 0;
                target = -1;
            } else {
                speed += Math.clamp(Math.min(BY_ITSELF, Math.sqrt(2 * DRAG * left) * 0.8 + 0.1) - speed, -2 * DRAG * dt, MOST_PULL * dt);
            }
        } else if (sail > 0) {
            double pull = Math.clamp((SPEED[sail] * (gust() ? GUST : 1) - speed) * PULL, -DRAG, MOST_PULL);
            // In the air nothing slows it down.
            speed = Math.max(speed + (flies ? 0 : pull - HILLS * rut.slope(s)) * dt, Math.min(CREEP, speed + MOST_PULL * dt));
        } else {
            speed = Math.max(0, speed - DRAG * dt);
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
    }

    /** How steep the deck lies: along the rut, and a little nose up in the air. */
    double pitch() {
        return Math.atan(rut.slope(s)) * (flies ? 0.5 : 1);
    }

    double topSpeed() {
        return SPEED[FULL] * GUST * 1.3;
    }
}
