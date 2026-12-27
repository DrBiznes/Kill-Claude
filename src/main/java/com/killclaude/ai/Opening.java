package com.killclaude.ai;

import java.util.Locale;
import org.jetbrains.annotations.Nullable;

/** The moments a prepared card can come up at (harness §2). */
public enum Opening {
    ARRIVE("the party has just arrived"),
    OUTSIDE("it is quiet and everybody is out in the main area"),
    DOOR("someone walks up to an open branch"),
    AFTER_FIGHT("a fight was just won"),
    AFTER_BRANCH("a branch's wool was just taken"),
    CHEST("someone who can pay stands near a chest"),
    LOW("someone is short of health, food or bullets and nobody is fighting"),
    BELL("the finale can be rung"),
    /** Straight away, for an answer to somebody. */
    NOW("right now");

    public final String says;

    Opening(String says) {
        this.says = says;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static @Nullable Opening byId(@Nullable String id) {
        for (Opening o : values()) if (o.id().equals(id)) return o;
        return null;
    }
}
