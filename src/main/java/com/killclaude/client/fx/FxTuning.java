package com.killclaude.client.fx;

/**
 * Every tuning constant for damage numbers and client impact feel (hit-stop). Mirrored in
 * {@code docs/m1/hud.md}; change both.
 */
public final class FxTuning {
    private FxTuning() {}

    // ---- Damage numbers -------------------------------------------------------------------
    /** Live numbers kept; the oldest is dropped past this. */
    public static final int NUMBER_CAP = 64;
    /** Lifetime in client ticks (16 = 0.8 s). */
    public static final int NUMBER_LIFE_TICKS = 16;
    /** Blocks risen over the lifetime (ease-out cubic). */
    public static final float NUMBER_RISE = 0.8f;
    /** Max sideways drift in blocks along the camera's left/right axis (random sign and size). */
    public static final float NUMBER_DRIFT = 0.35f;
    /** Random spawn jitter in blocks so rapid hits on one target do not stack exactly. */
    public static final float NUMBER_SPAWN_JITTER = 0.12f;
    /** Ticks the pop-in scale takes to overshoot and settle. */
    public static final float NUMBER_POP_TICKS = 4f;
    /** Scale at age 0, before the pop. */
    public static final float NUMBER_POP_START = 0.3f;
    /** Back-ease overshoot strength (1.70158 is about 10 % overshoot); kills use the bigger one. */
    public static final float NUMBER_POP_OVERSHOOT = 2.2f;
    public static final float NUMBER_POP_OVERSHOOT_KILL = 4.5f;
    /** Fraction of the lifetime after which the number fades out linearly. */
    public static final float NUMBER_FADE_START = 0.6f;
    /** World scale of one font pixel at the reference distance (name tags use 0.025). */
    public static final float NUMBER_BASE_SCALE = 0.03f;
    /** Apparent size is constant between MIN and MAX distance; REF is where scale == BASE. */
    public static final float NUMBER_REF_DISTANCE = 6f;
    public static final float NUMBER_MIN_DISTANCE = 3f;
    public static final float NUMBER_MAX_DISTANCE = 28f;
    /** Per-style size multipliers. */
    public static final float NUMBER_SIZE_NORMAL = 1.0f;
    public static final float NUMBER_SIZE_CRIT = 1.45f;
    public static final float NUMBER_SIZE_KILL_BONUS = 1.2f;
    public static final float NUMBER_SIZE_PLAYER_HURT = 0.85f;
    /** RGB per style. */
    public static final int NUMBER_COLOR_NORMAL = 0xFFFFFF;
    public static final int NUMBER_COLOR_CRIT = 0xFFD23A;
    public static final int NUMBER_COLOR_PLAYER_HURT = 0xFF4638;
    public static final int NUMBER_COLOR_OUTLINE = 0x141418;

    // ---- Impact feel (client hit-stop) ----------------------------------------------------
    /** Camera shake peak in degrees: local player hit something / killed it / got hit. */
    public static final float SHAKE_DEG_HIT = 0.9f;
    public static final float SHAKE_DEG_KILL = 1.6f;
    public static final float SHAKE_DEG_HURT = 2.6f;
    /** Shake lasts hitStopTicks * 50 ms plus this tail, decaying quadratically. */
    public static final float SHAKE_TAIL_MS = 130f;
    /** Wobble frequency in Hz. */
    public static final float SHAKE_FREQ_HZ = 26f;
    /** Share of the shake amplitude that goes into the initial pitch kick / the wobble / roll. */
    public static final float SHAKE_KICK_SHARE = 0.6f;
    public static final float SHAKE_WOBBLE_SHARE = 0.4f;
    public static final float SHAKE_ROLL_SHARE = 0.7f;
    /** FOV punch as a fraction of FOV. Negative zooms in (dealing damage), positive widens (taking it). */
    public static final float FOV_PUNCH_HIT = -0.012f;
    public static final float FOV_PUNCH_KILL = -0.025f;
    public static final float FOV_PUNCH_HURT = 0.02f;
    public static final float FOV_TAIL_MS = 110f;
    /** Red edge vignette when the local player is hit: peak alpha (0..1) and fade time. */
    public static final float VIGNETTE_ALPHA = 0.55f;
    public static final float VIGNETTE_MS = 380f;
    public static final int VIGNETTE_RGB = 0xD01818;
    /** Vignette band thickness as a fraction of the shorter screen side. */
    public static final float VIGNETTE_THICKNESS = 0.24f;
    /** Hold the first-person swing animation for the hit-stop ticks. */
    public static final boolean ARM_HOLD_ENABLED = true;
    /** Safety cap on any hit-stop the server asks for. */
    public static final int MAX_HIT_STOP_TICKS = 6;
    /** Extra hold ticks on a kill. */
    public static final int KILL_EXTRA_HOLD_TICKS = 1;
}
