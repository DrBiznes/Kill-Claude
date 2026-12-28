package com.killclaude.world.locals;

import java.util.Locale;

/** The one thing somebody does all day. The name in small letters is the animation. */
public enum Act {
    IDLE(""), SIT(""), SWEEP("hold_broom"), WATER("hold_can"), DIG("hold_spade"), LOOK("hold_glass"),
    /** To and fro between two spots. */
    WALK(""),
    /** The Dog-Ears' own, and only their model has them: one reads itself, one irons itself flat. */
    READ(""), IRON("hold_iron");

    /** The bone with what is in their hand, or empty. */
    public final String holds;

    Act(String holds) {
        this.holds = holds;
    }

    public String animation() {
        return this == WALK ? "idle" : name().toLowerCase(Locale.ROOT);
    }
}
