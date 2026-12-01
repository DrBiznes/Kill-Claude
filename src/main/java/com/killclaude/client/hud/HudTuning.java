package com.killclaude.client.hud;

/**
 * HUD layout and animation constants. All sizes are GUI-scaled pixels and every position is
 * derived from the scaled screen width/height. Mirrored in {@code docs/HUD_AND_UI.md}; change both.
 */
public final class HudTuning {
    private HudTuning() {}

    /** Player colour and warning colour (HUD_AND_UI §1.5). */
    public static final int TEAL = 0xFF1FE0CC;
    public static final int RED = 0xFFDC3030;

    // ---- Crosshair-adjacent ---------------------------------------------------------------
    /** Combo pips: three, under the crosshair. */
    public static final int COMBO_PIP_WIDTH = 5;
    public static final int COMBO_PIP_HEIGHT = 2;
    public static final int COMBO_PIP_GAP = 2;
    public static final int COMBO_OFFSET_Y = 15;
    public static final int COMBO_COLOR_OFF = 0x40000000;
    public static final int COMBO_COLOR_ON = 0xC0FFFFFF;
    public static final int COMBO_COLOR_FINISHER = 0xD0FFD23A;

    // ---- Mobility strip (right of the hotbar, §2b) ------------------------------------------
    /** Gap between the hotbar's right edge and the first slot. */
    public static final int MOBILITY_GAP = 4;
    /** Vanilla's offhand slot width, skipped when a left-handed player's offhand is on the right. */
    public static final int OFFHAND_SLOT_WIDTH = 29;
    /** Slot size; same height as the hotbar, so the strip lines up with it. */
    public static final int MOBILITY_SLOT = 22;
    /** Where the 16x16 icon sits inside the slot. */
    public static final int MOBILITY_ICON_INSET = 3;
    public static final int MOBILITY_SPACING = 2;
    /** Slot top is this far above the screen bottom (the hotbar's top: 22). */
    public static final int MOBILITY_FROM_BOTTOM = 22;
    public static final float MOBILITY_IDLE_SHADE = 0.75f;
    public static final float MOBILITY_SPENT_SHADE = 0.3f;
    public static final long MOBILITY_POP_MS = 160;
    public static final float MOBILITY_POP_SCALE = 0.25f;

    // ---- Locator bar (XP bar slot, §2a) -----------------------------------------------------
    /** Bar top above the screen bottom; same as the vanilla XP bar. */
    public static final int LOCATOR_FROM_BOTTOM = 29;
    /** Marker centres stay within this many px of the bar's centre. */
    public static final int LOCATOR_HALF_TRACK = 86;
    /** Degrees either side of straight ahead that the bar spans; beyond, markers pin to the end. */
    public static final float LOCATOR_HALF_ANGLE = 60f;
    /** Arrow above/below a marker when the target is this steep and at least this many blocks off level. */
    public static final double LOCATOR_VERTICAL_DEGREES = 20;
    public static final double LOCATOR_VERTICAL_MIN_BLOCKS = 3;
    /** A marker within this many px of the centre shows its distance in the XP level number's place. */
    public static final int LOCATOR_FOCUS_PX = 6;
    public static final double LOCATOR_FAR_BLOCKS = 48;
    public static final float LOCATOR_FAR_SHADE = 0.6f;
    public static final long LOCATOR_DOWNED_BLINK_MS = 250;
}
