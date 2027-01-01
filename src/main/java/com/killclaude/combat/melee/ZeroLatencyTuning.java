package com.killclaude.combat.melee;

/**
 * The numbers of Zero Latency (docs/m1b/arsenal.md §4c, §4e). Distances in blocks, times in ticks. Claude's call, awaiting playtest.
 */
public final class ZeroLatencyTuning {
    private ZeroLatencyTuning() {}

    // LMB: three clean cuts. The numbers are what a cut does in all, the ghost's part included.
    public static final double KATANA_DAMAGE = 25, KATANA_LAST_DAMAGE = 40;
    public static final double KATANA_REACH = 3.6, KATANA_ARC = 120, KATANA_LAST_ARC = 90, KATANA_STEP = 0.25;
    public static final int KATANA_TICKS = 8, KATANA_LAST_TICKS = 12;
    /** What part of a cut the ghost blade does, how much later, and how far beyond the cut somebody may have been pushed until then. */
    public static final double GHOST_SHARE = 0.4, GHOST_SLACK = 3;
    public static final int GHOST_LATE = 6;

    // RMB, the sheath. Until the glint, how long after it still counts as right on it, and how long one can hold it.
    public static final int DRAW_READY = 16, DRAW_SHARP = 6, DRAW_HOLD = 70, DRAW_CALLED_OFF = 10;
    /** How much slower you walk with the sword sheathed. */
    public static final double DRAW_SLOW = -0.45;

    // Time stands still, round where the sword was drawn.
    public static final double FIELD_REACH = 10, FIELD_DOWN = 3, FIELD_UP = 6;
    public static final int FIELD_TICKS = 60, FIELD_SHARP_TICKS = 90;

    /** A dash goes this far with nobody in the way, or so far past whoever it is for, within these ends. */
    public static final double DASH = 7, DASH_PAST = 3, DASH_LEAST = 5, DASH_MOST = 9.5;
    /** How far off the look somebody may stand and still be dashed at, in degrees, and how far to each side a cut reaches. */
    public static final double DASH_ANGLE = 35, DASH_WIDTH = 1.5;
    public static final int DASH_TICKS = 5, DASH_REST = 2;

    /** What everybody in the field takes at the end, and more for each cut through them, up to so many. */
    public static final double FIELD_DAMAGE = 40, PASS_DAMAGE = 25;
    public static final int CUTS_COUNT = 3;
    /** From the sheath to the bang. */
    public static final int CLOSE_TICKS = 10;

    /** After a draw right at the glint: one more slash through everybody this near, so long after the bang. */
    public static final double SPLIT_DAMAGE = 45, SPLIT_REACH = 16;
    public static final int SPLIT_LATE = 14;

    /** From the end of it. */
    public static final int RECHARGE = 240;
}
