package com.killclaude.subagent;

import java.util.Locale;

/** What they dig up for the ranch. Where each stands is in {@code HubRanch#FINDS}, in this order, and how it looks in {@code client/RanchFinds}. */
public enum Find {
    TRAMPOLINE, BONFIRE, GNOME, FOSSIL, CRYSTALS, PINWHEEL;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
