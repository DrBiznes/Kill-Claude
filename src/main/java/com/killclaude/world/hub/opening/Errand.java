package com.killclaude.world.hub.opening;

import java.util.Locale;

/** What a new player has to do next in the hub, in this order. Its text is {@code killclaude.opening.next.<id>}. */
public enum Errand {
    NONE, CLAUDE, RANCH, GATE;

    public String key() {
        return Stop.BASE + "next." + name().toLowerCase(Locale.ROOT);
    }
}
