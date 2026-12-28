package com.killclaude.subagent;

import java.util.Locale;

/**
 * A postcard from one of the worlds. The picture is {@code textures/gui/postcard/<id>.png}, made by {@code art/scripts/postcards.py}
 * from a picture of the level itself.
 */
public enum Postcard {
    TERRACES_VIEW("terraces"), TERRACES_TOWER("terraces"), TERRACES_HARBOUR("terraces"), TERRACES_OBSERVATORY("terraces"),
    SANDBOX_VIEW("sandbox"), SANDBOX_BOAT("sandbox"), SANDBOX_HOURGLASS("sandbox"), SANDBOX_BUCKET("sandbox");

    private final String layer;

    Postcard(String layer) {
        this.layer = layer;
    }

    /** The world it shows. */
    public String layer() {
        return layer;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
