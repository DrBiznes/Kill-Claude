package com.killclaude.world.locals;

import java.util.Locale;

/** The one thing somebody does all day. The name in small letters is the animation. */
public enum Act {
    IDLE(""), SIT(""), SWEEP("hold_broom"), WATER("hold_can"), DIG("hold_spade"), LOOK("hold_glass"),
    /** To and fro between two spots. */
    WALK(""),
    /** The Dog-Ears' own, and only their model has them: one reads itself, one irons itself flat. */
    READ(""), IRON("hold_iron"),
    /** The Drifters' own, and only their model has them. */
    POLISH("hold_star,hold_rag"), MEASURE("hold_tape"), WRITE("hold_pencil"), SLEEP(""), WAIT("hold_case"), WHITTLE("hold_knife");

    /** Those only the Drifters do. */
    public boolean drifters() {
        return ordinal() >= POLISH.ordinal();
    }

    /** The bones with what is in their hands, with commas between, or empty. */
    public final String holds;

    Act(String holds) {
        this.holds = holds;
    }

    public String animation() {
        return this == WALK ? "idle" : name().toLowerCase(Locale.ROOT);
    }
}
