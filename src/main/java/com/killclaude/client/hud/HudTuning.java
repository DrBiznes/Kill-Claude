package com.killclaude.client.hud;

/**
 * HUD layout and animation constants. All sizes are GUI-scaled pixels and every position is
 * derived from the scaled screen width/height. Mirrored in {@code docs/m1/hud.md}; change both.
 */
public final class HudTuning {
    private HudTuning() {}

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
