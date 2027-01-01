package com.killclaude.combat.melee;

/** One hit of a {@link Chain}. Distances in blocks, times in ticks, angles in degrees. */
public final class Hit {
    /** SWEEP reaches everyone in an arc, THRUST everyone on a line where you look. */
    public enum Shape { SWEEP, THRUST }

    /** Which way the light of a sweep goes. */
    public enum Way { FROM_RIGHT, FROM_LEFT, BOTH, DOWN }

    public final Shape shape;
    public final double reach;
    /** The arc of a sweep, or how wide a thrust is. */
    public final double width;
    public final double damage;
    /** From this hit to the next. */
    public final int ticks;
    public final Move move;

    public Way way = Way.FROM_RIGHT;
    /** How long after it begins it lands. */
    public int lands;
    public double push = 0.35, lift = 0.1;
    /** How far it carries you ahead, as a speed. */
    public double step;
    public int hitStop = 2;
    /** Keep LMB down and it waits for up to so long, and does up to {@link #held} damage. */
    public int hold;
    public double held;
    /** What the hands do when it lands, if that isn't all in {@link #move}. */
    public Move landing;

    private Hit(Shape shape, double reach, double width, double damage, int ticks, Move move) {
        this.shape = shape;
        this.reach = reach;
        this.width = width;
        this.damage = this.held = damage;
        this.ticks = ticks;
        this.move = move;
    }

    public static Hit sweep(double reach, double arc, double damage, int ticks, Move move) {
        return new Hit(Shape.SWEEP, reach, arc, damage, ticks, move);
    }

    public static Hit thrust(double reach, double width, double damage, int ticks, Move move) {
        return new Hit(Shape.THRUST, reach, width, damage, ticks, move);
    }

    public Hit way(Way way) { this.way = way; return this; }
    public Hit lands(int ticks) { this.lands = ticks; return this; }
    public Hit push(double push, double lift) { this.push = push; this.lift = lift; return this; }
    public Hit step(double step) { this.step = step; return this; }
    public Hit hitStop(int ticks) { this.hitStop = ticks; return this; }
    public Hit hold(int ticks, double damage, Move landing) { this.hold = ticks; this.held = damage; this.landing = landing; return this; }
    public Hit landing(Move landing) { this.landing = landing; return this; }

    /** @param waited how long it was held back */
    double damage(int waited) {
        return hold == 0 ? damage : damage + (held - damage) * Math.min(1, waited / (double) hold);
    }
}
