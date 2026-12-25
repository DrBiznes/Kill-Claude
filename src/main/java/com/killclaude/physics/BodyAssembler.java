package com.killclaude.physics;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.killclaude.KillClaude;
import com.killclaude.rooms.RoomLibrary;
import com.killclaude.rooms.RoomStamper;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Builds a stamped room's physics bodies from its body, joint and path markers (TECH §5b,
 * ROOM_KIT §5a). A body is the blocks in its marker's box; they leave the world and become a Sable
 * body with the marker's mass, a hinge if a joint names it, and a path if it is driven.
 *
 * <p>Everything is tracked in {@link PhysicsRegistry} under the owner given, so a room's reset is
 * {@link #remove}, restamp, {@link #assemble}. Server thread only.
 */
public final class BodyAssembler {
    private BodyAssembler() {}

    /**
     * @param bodies   body name to id, in marker order; a body Sable would not build is missing
     * @param expected how many body markers the room has
     */
    public record Built(Map<String, UUID> bodies, int expected) {
        public boolean complete() {
            return bodies.size() == expected;
        }
    }

    /** Call right after stamping the room, before anything else can move its blocks. */
    public static Built assemble(ServerLevel level, RoomLibrary.Room room, RoomStamper.Placed placed, String owner) {
        Map<String, RoomLibrary.Marker> hinges = new LinkedHashMap<>(), paths = new LinkedHashMap<>();
        for (RoomLibrary.Marker marker : room.markers()) {
            if (!marker.data().has("body")) continue;
            if (marker.kind().equals("joint")) hinges.put(marker.data().get("body").getAsString(), marker);
            if (marker.kind().equals("path")) paths.put(marker.data().get("body").getAsString(), marker);
        }
        Map<String, UUID> built = new LinkedHashMap<>();
        int expected = 0;
        for (RoomLibrary.Marker marker : room.markers("body")) {
            expected++;
            BlockPos from = placed.toWorld(marker.pos());
            BlockPos to = placed.toWorld(pos(marker.data().getAsJsonArray("to")));
            RoomLibrary.Marker hinge = hinges.get(marker.name());
            String label = "kc_room_" + marker.name();
            UUID id;
            if (hinge != null) {
                Direction.Axis axis = Direction.Axis.byName(hinge.data().get("axis").getAsString());
                Vec3 around = axis == Direction.Axis.X ? new Vec3(1, 0, 0) : axis == Direction.Axis.Y ? new Vec3(0, 1, 0) : new Vec3(0, 0, 1);
                id = SableBridge.assembleHinged(level, from, to, placed.toWorld(hinge.pos()), around, label);
            } else {
                id = SableBridge.assemble(level, from, to, from, label);
            }
            if (id == null) {
                KillClaude.LOGGER.warn("Room {}: body '{}' has no blocks at {}..{}", room.id(), marker.name(), from, to);
                continue;
            }
            if (marker.data().has("mass")) SableBridge.setMass(level, id, marker.data().get("mass").getAsDouble());
            RoomLibrary.Marker path = paths.get(marker.name());
            if (path != null) {
                KinematicMover.start(level, id, path(path.data()));
            }
            PhysicsRegistry.track(level, owner, id);
            built.put(marker.name(), id);
        }
        return new Built(built, expected);
    }

    /** Removes what {@link #assemble} built for this owner, and anything else left inside the room's box. */
    public static int remove(ServerLevel level, String owner, @Nullable AABB roomBox) {
        int removed = PhysicsRegistry.remove(level, owner);
        if (roomBox != null) removed += SableBridge.removeInside(level, roomBox);
        return removed;
    }

    private static KinematicMover.Path path(JsonObject data) {
        String type = data.has("type") ? data.get("type").getAsString() : "";
        if (type.equals("shuttle")) {
            return KinematicMover.shuttle(vec(data.getAsJsonArray("from")), vec(data.getAsJsonArray("to")),
                    data.get("speed").getAsDouble(), data.get("dwell").getAsDouble());
        }
        KillClaude.LOGGER.warn("Unknown path type '{}'; the body holds still", type);
        return KinematicMover.hold();
    }

    private static BlockPos pos(JsonArray array) {
        return new BlockPos(array.get(0).getAsInt(), array.get(1).getAsInt(), array.get(2).getAsInt());
    }

    private static Vec3 vec(JsonArray array) {
        return new Vec3(array.get(0).getAsDouble(), array.get(1).getAsDouble(), array.get(2).getAsDouble());
    }
}
