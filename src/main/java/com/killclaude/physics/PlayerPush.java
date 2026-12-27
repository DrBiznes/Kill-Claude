package com.killclaude.physics;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Walking into a loose body pushes it (TECH §5b). Sable makes a body solid to a player but does
 * not let the player move it; without this a crate in a doorway is a wall. Every game tick a
 * walking player puts a small impulse into each light body in the way, so a crate slides ahead at
 * walking pace, an iron block creeps, and anything over the drag limit stays put.
 *
 * <p>Which way a player walks is read from how far they moved since the last tick: the server
 * does not know a client's input. A player pressed against a body does not move, so the last
 * direction is kept for a few ticks. When the push ends, the body is braked for a moment, so it
 * stops near where the player let go of it instead of sliding on. Server thread only.
 */
public final class PlayerPush {
    private PlayerPush() {}

    private static final class Track {
        Vec3 last = Vec3.ZERO;
        Vec3 heading = Vec3.ZERO;
        int headingAge = 99;
    }

    private static final Map<UUID, Track> TRACKS = new HashMap<>();
    private static final int HEADING_KEPT_TICKS = 6;
    /** Bodies pushed a moment ago, with the game time of the last push. */
    private static final Map<UUID, Long> PUSHED = new HashMap<>();

    static void clear() {
        TRACKS.clear();
        PUSHED.clear();
    }

    static void tick(ServerLevel level) {
        if (level.players().isEmpty()) return;
        long now = level.getGameTime();
        java.util.List<SableBridge.Body> bodies = null;
        for (ServerPlayer player : level.players()) {
            Track track = TRACKS.computeIfAbsent(player.getUUID(), id -> new Track());
            Vec3 moved = player.position().subtract(track.last);
            track.last = player.position();
            Vec3 flat = new Vec3(moved.x, 0.0, moved.z);
            // Faster than a sprint is a teleport, not a walk.
            if (flat.lengthSqr() > 0.02 * 0.02 && flat.lengthSqr() < 1.0) {
                track.heading = flat.normalize();
                track.headingAge = 0;
            } else if (track.headingAge < 99) {
                track.headingAge++;
            }
            if (track.headingAge > HEADING_KEPT_TICKS || player.isSpectator() || !player.isAlive()) continue;
            if (bodies == null) bodies = SableBridge.bodies(level);
            push(level, player, track, bodies, now);
        }
        brake(level, now);
    }

    private static void brake(ServerLevel level, long now) {
        PUSHED.entrySet().removeIf(e -> {
            long since = now - e.getValue();
            if (since < 1) return false;
            SableBridge.Body body = since > PhysicsTuning.PUSH_BRAKE_TICKS || since < 0 ? null : SableBridge.info(level, e.getKey());
            // Falling, thrown, or in someone's hands: no longer ours to stop.
            if (body == null || Math.abs(body.velocity().y) > 1.0 || body.velocity().horizontalDistance() > PhysicsTuning.PUSH_MAX_SPEED * 1.25 || GrabController.isHeld(body.id())) return true;
            SableBridge.steer(level, body.id(), Vec3.ZERO, PhysicsTuning.PUSH_BRAKE, false, PhysicsTuning.PUSH_BRAKE);
            return false;
        });
    }

    private static void push(ServerLevel level, ServerPlayer player, Track track, java.util.List<SableBridge.Body> bodies, long now) {
        Vec3 heading = track.heading;
        // A thin slab in front of the player, from the knees up: a body under the feet is a floor, not an obstacle.
        AABB reach = player.getBoundingBox().move(heading.scale(0.3)).inflate(0.1, 0.0, 0.1).contract(0.0, -0.3, 0.0);
        UUID under = SableBridge.bodyUnder(player);
        for (SableBridge.Body body : bodies) {
            if (body.mass() > PhysicsTuning.PUSH_MAX_MASS || body.pinned() || body.id().equals(under)) continue;
            if (!body.box().intersects(reach) || KinematicMover.isPlatform(level, body.id())) continue;
            if (GrabController.isHeld(body.id())) continue;
            Vec3 towards = body.position().subtract(player.position());
            if (towards.x * heading.x + towards.z * heading.z <= 0.0) continue;
            double along = body.velocity().x * heading.x + body.velocity().z * heading.z;
            // Someone walking behind a moving body moves too, so standing still next to one means they stopped.
            if (track.headingAge > 1 && along > 0.5) continue;
            // Faster than a push gets it: thrown or shoved, and it may fly on.
            if (body.velocity().horizontalDistance() < PhysicsTuning.PUSH_MAX_SPEED * 1.25) PUSHED.put(body.id(), now);
            if (along >= PhysicsTuning.PUSH_MAX_SPEED) continue;
            double gain = Math.min(PhysicsTuning.PUSH_IMPULSE / Math.max(body.mass(), 0.1), PhysicsTuning.PUSH_MAX_SPEED - along);
            SableBridge.addVelocity(level, body.id(), heading.scale(gain));
            PhysicsDamage.credit(level, body.id(), player);
        }
    }
}
