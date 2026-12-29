package com.killclaude.enemy;

/**
 * Telegraph lengths in ticks. The matching GeckoLib {@code telegraph_<attack>} animation must be
 * exactly this long (ticks / 20 s): the animation length IS the telegraph time. Change both together.
 *
 * Animation names per enemy (plus idle, move, hurt, death, spawn on all):
 *   token:   telegraph_bite,   attack_bite
 *   cursor:  telegraph_beam,   attack_beam
 *   spinner: telegraph_spiral, attack_spiral (looping while it fires)
 *   ping:    telegraph_shot,   attack_shot
 *   pop_up:  telegraph_burst,  attack_burst, and swim for every push
 *   scraper: telegraph_ram,    attack_ram (looping while it runs), and dazed (looping)
 *   linter:  telegraph_wave,   attack_wave
 *   uploader: telegraph_lob,   attack_lob
 *   speculator: telegraph_guess, attack_guess to its right, and both again as guess_left
 *   daemon:  telegraph_link,   attack_link, and linked (looping) while a cable is out
 *   fork:    telegraph_snap,   attack_snap (left jaw, then right), its half the same with one jaw
 *   crawler: telegraph_web,    attack_web
 *   broadcaster: telegraph_ring, attack_ring
 *   race_condition: telegraph_slash, attack_slash
 *   captcha: telegraph_shot,   attack_shot, and open, opened (looping) once it is solved
 *   guardrail: telegraph_raise, attack_raise
 *   kite:    telegraph_dive,   attack_dive (looping while it dives), and stuck (looping)
 *   digger:  telegraph_rise,   attack_rise
 *   bucket:  telegraph_throw,  attack_throw
 *   drift:   telegraph_slide,  attack_slide (looping while it slides), and lying (looping)
 *   cold_start: telegraph_jump, attack_jump
 *   evictor: telegraph_throw,  attack_throw, telegraph_pinch, attack_pinch
 *   deadlock: telegraph_draw (it stands still meanwhile), attack_draw
 *   outliner: telegraph_draw (it runs round the circle meanwhile), attack_draw, and sharpen (looping) while it rests
 *   legacy:  telegraph_slam,   attack_slam (its fists stay stuck for most of it)
 */
public final class EnemyTimings {
    private EnemyTimings() {}

    public static final int TOKEN_BITE_TELEGRAPH = 10;      // 0.5 s
    public static final int CURSOR_BEAM_TELEGRAPH = 16;     // 0.8 s
    public static final int SPINNER_SPIRAL_TELEGRAPH = 20;  // 1.0 s
    public static final int PING_SHOT_TELEGRAPH = 10;       // 0.5 s
    public static final int POP_UP_BURST_TELEGRAPH = 24;    // 1.2 s
    public static final int SCRAPER_RAM_TELEGRAPH = 20;     // 1.0 s
    public static final int LINTER_WAVE_TELEGRAPH = 16;     // 0.8 s
    public static final int UPLOADER_LOB_TELEGRAPH = 16;    // 0.8 s
    public static final int SPECULATOR_GUESS_TELEGRAPH = 14; // 0.7 s
    public static final int DAEMON_LINK_TELEGRAPH = 12;     // 0.6 s
    public static final int FORK_SNAP_TELEGRAPH = 12;       // 0.6 s
    public static final int CRAWLER_WEB_TELEGRAPH = 12;     // 0.6 s
    public static final int LEGACY_SLAM_TELEGRAPH = 24;     // 1.2 s
    public static final int BROADCASTER_RING_TELEGRAPH = 16; // 0.8 s
    public static final int RACE_SLASH_TELEGRAPH = 14;      // 0.7 s
    public static final int CAPTCHA_SHOT_TELEGRAPH = 12;    // 0.6 s
    public static final int GUARDRAIL_RAISE_TELEGRAPH = 16; // 0.8 s
    public static final int KITE_DIVE_TELEGRAPH = 16;       // 0.8 s
    public static final int DIGGER_RISE_TELEGRAPH = 16;     // 0.8 s
    public static final int BUCKET_THROW_TELEGRAPH = 16;    // 0.8 s
    public static final int DRIFT_SLIDE_TELEGRAPH = 16;     // 0.8 s
    public static final int COLD_START_JUMP_TELEGRAPH = 20; // 1.0 s, the ice cracks meanwhile
    public static final int COLD_START_FLIGHT = 9;          // 0.45 s
    public static final int EVICTOR_THROW_TELEGRAPH = 14;   // 0.7 s
    public static final int EVICTOR_PINCH_TELEGRAPH = 10;   // 0.5 s
    public static final int OUTLINER_DRAW_TELEGRAPH = 50;   // 2.5 s: once round you
    public static final int DEADLOCK_DRAW_TELEGRAPH = 24;   // 1.2 s: time to shoot first
    public static final int SPAWN_ANIMATION = 16;           // 0.8 s, enemy is harmless and untargetable-by-AI while spawning
    public static final int DEATH_ANIMATION = 12;           // 0.6 s

    /** Hard cap on live enemy projectiles per player (COMBAT_AND_ITEMS §1.4). */
    public static final int MAX_PROJECTILES_PER_PLAYER = 40;
}
