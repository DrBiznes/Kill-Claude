package com.killclaude.rooms.def;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

/**
 * A marker (ROOM_KIT §4c): an entry in the room's metadata with a room-local position. Markers are
 * not blocks, so nothing has to be stripped when a room is stamped.
 */
public final class Marker {
    public static final String SPAWN = "spawn", CHEST = "chest", PICKUP = "pickup", HINT_SIGN = "hint_sign",
            RESET_BUTTON = "reset_button", RESPAWN = "respawn", ANCHOR = "anchor", CAMERA = "camera";

    public final String kind;
    public final int x, y, z;
    public @Nullable String name;
    public @Nullable Direction facing;
    /** Extra fields, written into the metadata as they are. */
    public final Map<String, Object> data = new LinkedHashMap<>();

    Marker(String kind, int x, int y, int z) {
        this.kind = kind;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public boolean is(String kind) {
        return this.kind.equals(kind);
    }

    public String mode() {
        return String.valueOf(data.getOrDefault("mode", ""));
    }

    public boolean hidden() {
        return Boolean.TRUE.equals(data.get("hidden"));
    }

    // ---- Spawn markers: what may stand here. Ground is the default. ---------------------------

    public Marker ground() {
        data.put("mode", "ground");
        return this;
    }

    public Marker air() {
        data.put("mode", "air");
        return this;
    }

    public Marker turret() {
        data.put("mode", "turret");
        return this;
    }

    // ---- Chests -------------------------------------------------------------------------------

    /** Off the obvious route. The validator does not require a hidden chest to be reachable by plain walking. */
    public Marker hide() {
        data.put("hidden", true);
        return this;
    }
}
