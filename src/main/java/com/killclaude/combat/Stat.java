package com.killclaude.combat;

/** Every number a build can change. Base values are the player defaults. */
public enum Stat {
    MAX_HEALTH(20.0),
    /** Multiplier on outgoing damage. */
    DAMAGE(1.0),
    /** Multiplier on attack rate (weapon cooldowns divide by this). */
    ATTACK_SPEED(1.0),
    CRIT_CHANCE(0.05),
    CRIT_MULTIPLIER(2.0),
    /** Fraction of incoming damage removed, clamped to [0, 0.9] by the pipeline. */
    DAMAGE_REDUCTION(0.0),
    /** Multiplier on weapon-secondary and item cooldown recovery. */
    COOLDOWN_RATE(1.0),
    MOVE_SPEED(1.0),
    /** Jumps available in the air. Double Jump is 1. */
    AIR_JUMPS(1.0),
    /** Multiplier on knockback dealt. */
    KNOCKBACK(1.0),
    /** Better finds and likelier procs. Read it through {@link Luck}. */
    LUCK(0.0);

    public final double base;

    Stat(double base) {
        this.base = base;
    }
}
