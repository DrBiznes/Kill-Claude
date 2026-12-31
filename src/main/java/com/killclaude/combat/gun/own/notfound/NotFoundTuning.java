package com.killclaude.combat.gun.own.notfound;

/** The numbers of 404. What they may add up to is in docs/m1b/gun_rework.md §5. */
public final class NotFoundTuning {
    private NotFoundTuning() {}

    public static final double LOST_DAMAGE = 26;
    public static final int LOST_FIRE_DELAY = 12;
    public static final int LOST_MAGAZINE = 8;
    public static final int LOST_RELOAD_TICKS = 30;
    public static final double LOST_SPEED = 2;

    /** Ticks until it vanishes, how long it is gone, and how long it shows itself behind them before it hits. */
    public static final int LOST_AFTER = 2;
    public static final int LOST_GONE = 4;
    public static final int LOST_SHOWS = 3;

    /** How far from where it vanished it finds somebody, and how far behind their back and over their head it turns up. */
    public static final double LOST_RANGE = 24;
    public static final double LOST_BEHIND = 0.9;
    public static final double LOST_ABOVE = 0.35;
    public static final double LOST_PUSH = 0.4;

    /** Every so many bullets that find somebody delete them: that much of the bullet on top for the one, less for whoever stands within LOST_DELETE_RADIUS. */
    public static final int LOST_CHARGE = 4;
    public static final double LOST_DELETE = 36 / 26.0;
    public static final double LOST_DELETE_NEAR = 12 / 26.0;
    public static final double LOST_DELETE_RADIUS = 3.5;
    /** Ticks from the first digit's hit to that: the other two have to arrive. */
    public static final int LOST_DELETE_AFTER = 7;
}
