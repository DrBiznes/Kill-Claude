package com.killclaude.client.hud;

/**
 * HUD layout and animation constants. All sizes are GUI-scaled pixels and every position is
 * derived from the scaled screen width/height. Mirrored in {@code docs/m1/hud.md}; change both.
 */
public final class HudTuning {
    private HudTuning() {}

    // ---- Vanilla hotbar geometry we lay out against ---------------------------------------
    public static final int HOTBAR_HALF_WIDTH = 91;
    public static final int HOTBAR_HEIGHT = 22;

    // ---- Health bar -----------------------------------------------------------------------
    /** Outer size including the 1 px border. Same width as the hotbar. */
    public static final int HEALTH_WIDTH = 182;
    public static final int HEALTH_HEIGHT = 11;
    /** Gap between the bar's bottom edge and the hotbar's top edge. */
    public static final int HEALTH_GAP = 4;
    /** One segment divider per this many HP. */
    public static final float HEALTH_PER_SEGMENT = 10f;
    public static final int HEALTH_MAX_SEGMENTS = 40;
    public static final int HEALTH_COLOR_FULL = 0xFF3FD24A;
    public static final int HEALTH_COLOR_MID = 0xFFF2B01E;
    public static final int HEALTH_COLOR_LOW = 0xFFE0352B;
    public static final int HEALTH_COLOR_GHOST = 0xFFFFE9A0;
    public static final int HEALTH_COLOR_BORDER = 0xFF0B0B0E;
    public static final int HEALTH_COLOR_BACK = 0xE0222228;
    public static final int HEALTH_COLOR_TEXT = 0xFFFFFFFF;
    /** The ghost chunk waits this long after the last hit, then drains. */
    public static final long HEALTH_GHOST_HOLD_MS = 500L;
    /** Ghost drain speed, in fractions of the bar per second. */
    public static final float HEALTH_GHOST_DRAIN_PER_S = 0.9f;
    /** White flash over the fill after a hit. */
    public static final long HEALTH_FLASH_MS = 180L;
    public static final float HEALTH_FLASH_ALPHA = 0.75f;
    /** Slow red pulse below this fraction. */
    public static final float HEALTH_LOW_FRACTION = 0.25f;
    public static final float HEALTH_PULSE_PERIOD_MS = 1200f;

    // ---- Cooldown slots -------------------------------------------------------------------
    /** PRIMARY / SECONDARY slot size (16 px icon + 2 px padding each side). */
    public static final int SLOT_BIG = 20;
    /** ABILITY / TOOL / MOVEMENT placeholder size. */
    public static final int SLOT_SMALL = 16;
    /** Gap between the hotbar's right edge and the first slot. */
    public static final int SLOT_HOTBAR_GAP = 6;
    public static final int SLOT_GAP = 2;
    /** Gap between the big pair and the small trio. */
    public static final int SLOT_GROUP_GAP = 5;
    public static final int SLOT_COLOR_BORDER = 0xFF0B0B0E;
    public static final int SLOT_COLOR_BACK = 0xC0202026;
    public static final int SLOT_COLOR_BACK_EMPTY = 0x70202026;
    public static final int SLOT_COLOR_BORDER_EMPTY = 0xA00B0B0E;
    /** Constant dim over the primary's item icon. */
    public static final int SLOT_COLOR_ICON_DIM = 0x48000000;
    /** The cooldown sweep. */
    public static final int SLOT_COLOR_SWEEP = 0xB0000000;
    public static final int SLOT_COLOR_LABEL = 0xFFC4C4CC;
    public static final int SLOT_COLOR_LABEL_EMPTY = 0xFF74747C;
    public static final int SLOT_COLOR_SECONDS = 0xFFFFFFFF;
    /** Show remaining seconds only above this. */
    public static final float SLOT_SECONDS_MIN = 0.5f;
    /** Bright flash when a cooldown finishes. */
    public static final long SLOT_READY_FLASH_MS = 250L;
    public static final float SLOT_READY_FLASH_ALPHA = 0.8f;

    // ---- Crosshair-adjacent ---------------------------------------------------------------
    /** Charge bar: centred under the crosshair. */
    public static final int CHARGE_WIDTH = 24;
    public static final int CHARGE_HEIGHT = 2;
    public static final int CHARGE_OFFSET_Y = 10;
    public static final int CHARGE_COLOR_BACK = 0x50000000;
    public static final int CHARGE_COLOR_FILL = 0xB0FFFFFF;
    public static final int CHARGE_COLOR_FULL_A = 0xD0FFE15A;
    public static final int CHARGE_COLOR_FULL_B = 0xD0FFFFFF;
    public static final float CHARGE_FULL_BLINK_MS = 160f;
    /** Combo pips: three, under the charge bar. */
    public static final int COMBO_PIP_WIDTH = 5;
    public static final int COMBO_PIP_HEIGHT = 2;
    public static final int COMBO_PIP_GAP = 2;
    public static final int COMBO_OFFSET_Y = 15;
    public static final int COMBO_COLOR_OFF = 0x40000000;
    public static final int COMBO_COLOR_ON = 0xC0FFFFFF;
    public static final int COMBO_COLOR_FINISHER = 0xD0FFD23A;
    /** Air-jump pips: one per jump left, under the combo pips, hidden on the ground. */
    public static final int AIR_PIP_SIZE = 3;
    public static final int AIR_PIP_GAP = 2;
    public static final int AIR_OFFSET_Y = 20;
    public static final int AIR_PIP_MAX = 6;
    public static final int AIR_COLOR = 0xB07FE9FF;
}
