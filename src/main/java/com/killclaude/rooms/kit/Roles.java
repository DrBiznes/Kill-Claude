package com.killclaude.rooms.kit;

/** The role names a room may use (ROOM_KIT §2b). */
public final class Roles {
    private Roles() {}

    /** What a wall panel is. The kit decides what each looks like. */
    public enum Bay {
        PLAIN, ALCOVE, WINDOW, LIGHT, FEATURE_A, FEATURE_B;

        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** Dressing. Each kit supplies its own version. */
    public enum Prop {
        TABLE, SEAT, STORAGE, MACHINE, GREENERY, SIGNAGE, CLUTTER
    }

    public enum Ceiling {
        FLAT, COFFERED, SKYLIGHT,
        /** No ceiling at all: halls under the sky. */
        OPEN
    }
}
