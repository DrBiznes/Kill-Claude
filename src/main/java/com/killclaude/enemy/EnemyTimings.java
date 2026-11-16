package com.killclaude.enemy;

/**
 * Telegraph lengths in ticks. The matching GeckoLib {@code telegraph_<attack>} animation must be
 * exactly this long (ticks / 20 s): the animation length IS the telegraph time. Change both together.
 *
 * Animation names per enemy (plus idle, move, hurt, death, spawn on all):
 *   token:   telegraph_bite,   attack_bite
 *   cursor:  telegraph_beam,   attack_beam
 *   spinner: telegraph_spiral, attack_spiral (looping while it fires)
 */
public final class EnemyTimings {
    private EnemyTimings() {}

    public static final int TOKEN_BITE_TELEGRAPH = 10;      // 0.5 s
    public static final int CURSOR_BEAM_TELEGRAPH = 16;     // 0.8 s
    public static final int SPINNER_SPIRAL_TELEGRAPH = 20;  // 1.0 s
    public static final int SPAWN_ANIMATION = 16;           // 0.8 s, enemy is harmless and untargetable-by-AI while spawning
    public static final int DEATH_ANIMATION = 12;           // 0.6 s

    /** Hard cap on live enemy projectiles per player (COMBAT_AND_ITEMS §1.4). */
    public static final int MAX_PROJECTILES_PER_PLAYER = 40;
}
