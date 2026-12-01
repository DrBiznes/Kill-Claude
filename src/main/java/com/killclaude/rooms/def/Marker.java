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
            RESET_BUTTON = "reset_button", RESPAWN = "respawn", ANCHOR = "anchor", CAMERA = "camera",
            BODY = "body", JOINT = "joint", PATH = "path";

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

    // ---- Physics bodies (ROOM_KIT §5a). The position is the box's lowest corner. ---------------

    public boolean dynamic() {
        return !"kinematic".equals(data.get("motion"));
    }

    /** Driven along a path by {@code KinematicMover}; nothing that lands on it moves it. */
    public Marker kinematic() {
        data.put("motion", "kinematic");
        return this;
    }

    /** Total mass in Sable units, the same in every skin. A crate is 0.5; Tool Use lifts up to 1 and drags up to 3. */
    public Marker mass(double mass) {
        data.put("mass", mass);
        return this;
    }

    /** Everywhere the body can reach. Both corners are included. Loose bodies have none: the room is theirs. */
    public Marker sweep(int x0, int y0, int z0, int x1, int y1, int z1) {
        data.put("sweep", java.util.List.of(Math.min(x0, x1), Math.min(y0, y1), Math.min(z0, z1), Math.max(x0, x1), Math.max(y0, y1), Math.max(z0, z1)));
        return this;
    }

    /** A block inside the sweep volume that is meant to be there: a seesaw's pin. Bake-time only. */
    public Marker allow(int x, int y, int z) {
        sweepAllowed.add(net.minecraft.core.BlockPos.asLong(x, y, z));
        return this;
    }

    /** Not written to the metadata. */
    public final it.unimi.dsi.fastutil.longs.LongOpenHashSet sweepAllowed = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();

    /** The box as x0, y0, z0, x1, y1, z1, for a body marker. */
    public int[] box() {
        java.util.List<?> to = (java.util.List<?>) data.get("to");
        return new int[] {x, y, z, ((Number) to.get(0)).intValue(), ((Number) to.get(1)).intValue(), ((Number) to.get(2)).intValue()};
    }

    /** The sweep volume, or null. */
    public int @Nullable [] sweepBox() {
        java.util.List<?> sweep = (java.util.List<?>) data.get("sweep");
        if (sweep == null) return null;
        int[] out = new int[6];
        for (int i = 0; i < 6; i++) out[i] = ((Number) sweep.get(i)).intValue();
        return out;
    }

    // ---- Chests -------------------------------------------------------------------------------

    /** Off the obvious route. The validator does not require a hidden chest to be reachable by plain walking. */
    public Marker hide() {
        data.put("hidden", true);
        return this;
    }
}
