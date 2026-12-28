package com.killclaude.combat.belt;

/** Numbers of the belts and presses. A first guess, for james to play. */
public final class BeltTuning {
    private BeltTuning() {}

    /** Blocks a tick. Between a walk (0.216) and standing still: you can walk against it, but only just. The texture moves three pixels a tick to match. */
    public static final double SPEED = 0.1875;
    /** What to add every tick to get there: the ground keeps 0.546 of a creature's speed. */
    static final double PUSH = SPEED * (1 - 0.546) / 0.546;
    /** A switch that was hit takes no notice until nothing has hit it for this long, so one burst turns it once. */
    public static final int SWITCH_REST = 12;

    /** A press comes down this often, and gives warning this long before. */
    public static final int PRESS_EVERY = 60, PRESS_WARNING = 16;
    /** One that waits for somebody comes down this long after they step under it, and then rests. */
    public static final int PRESS_WAITS = 12, PRESS_RESTS = 40;
    /** How long it stays down. */
    public static final int PRESS_DOWN = 8;
    public static final double PRESS_DAMAGE = 60, PRESS_PLAYER_DAMAGE = 5;
}
