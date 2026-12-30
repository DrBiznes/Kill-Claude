package com.killclaude.combat.status;

import com.killclaude.combat.HitTag;

/**
 * Every lasting effect one can leave on somebody (docs/COMBAT_AND_ITEMS.md §3e). A new one is a line here and a way to put it
 * on in {@link Statuses}; whatever counts or asks for effects then knows of it.
 */
public enum Status {
    /** Wounds that each run their own time and add up. */
    BLEED(HitTag.BLEED),
    /** One fire: lit again it lasts longer and burns as hard as the hardest. */
    BURN(HitTag.FIRE),
    /** Chilled, and frozen solid at the fifth chill ({@link Statuses#chill}). */
    COLD(HitTag.COLD),
    /** Passes a share of every hit it takes to the nearest other enemy. Who passes it on is whoever hits: {@code items/Procs}. */
    SHOCK(HitTag.LIGHTNING),
    /** Marked: takes more from everyone. */
    MARK(null);

    /** What a hit of this status is tagged with; null if it never hits. */
    public final HitTag tag;

    Status(HitTag tag) {
        this.tag = tag;
    }
}
