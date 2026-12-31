package com.killclaude.combat.gun.own.popupblocker;

/** The numbers of Pop-Up Blocker. What they may add up to is in docs/m1b/gun_rework.md §5. */
public final class PopupBlockerTuning {
    private PopupBlockerTuning() {}

    public static final double WINDOW_DAMAGE = 5;
    /** The window that makes it this many closes them all: this many times a window's damage, to everybody within WINDOW_RADIUS. */
    public static final int WINDOWS = 5;
    public static final double WINDOW_BANG = 4;
    public static final double WINDOW_RADIUS = 3;
    public static final int WINDOW_FIRE_DELAY = 4;
    public static final int WINDOW_MAGAZINE = 20;
    public static final int WINDOW_RELOAD_TICKS = 34;
    public static final double WINDOW_SPREAD = 1.5;
    public static final double WINDOW_SPEED = 2;

    /** Half its width in flight, so it hits a little beside the crosshair too. */
    public static final double WINDOW_HALF = 0.2;
    public static final int WINDOW_LIFE = 40;

    /** Ticks it sticks after the last one landed. */
    public static final int WINDOW_STAYS = 120;
    public static final double WINDOW_PUSH = 0.05;
}
