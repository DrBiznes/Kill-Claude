package com.killclaude.physics;

import com.killclaude.net.PushingPayload;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Walking into a loose body nudges it (TECH §5b, GAME_DESIGN §1b). Sable makes a body solid to a player but gives the player
 * no way to move it, so this adds that one thing: a body slower than its pusher is brought up to their pace, straight away
 * from the side they are at. Nothing steers, brakes or steadies it afterwards; from there it is Sable's own physics, and a
 * crate, which is as slippery as ice, slides on. Also says who is pushing, for the pose. Server thread only.
 */
public final class PlayerPush {
    private PlayerPush() {}

    private static final class Track {
        Vec3 last = Vec3.ZERO;
        /** Game ticks since they last moved. */
        int still;
        /** Bodies they have by a side. */
        final Set<UUID> hands = new HashSet<>();
        int pushed, idle = 99;
        boolean shown;
    }

    private static final Map<UUID, Track> TRACKS = new HashMap<>();
    /** Blocks a second for each point of the movement speed attribute: 0.1 walks 4.317. */
    private static final double PACE_PER_ATTRIBUTE = 43.17;
    /** Slower than this in a game tick is standing. */
    private static final double MOVED = 0.02;

    static void clear() {
        TRACKS.clear();
    }

    /** Whether this player has a body by its side right now: for the pose others see (docs/MOTION.md). */
    public static boolean pushing(ServerPlayer player) {
        Track track = TRACKS.get(player.getUUID());
        return track != null && track.shown;
    }

    static void tick(ServerLevel level) {
        if (level.players().isEmpty()) return;
        long now = level.getGameTime();
        List<SableBridge.Body> bodies = null;
        for (ServerPlayer player : level.players()) {
            Track track = TRACKS.computeIfAbsent(player.getUUID(), id -> new Track());
            Vec3 moved = player.position().subtract(track.last);
            track.last = player.position();
            // On a deck that moves, only what they walk on it counts.
            UUID under = SableBridge.bodyUnder(player);
            Vec3 carried = under == null ? null : SableBridge.velocityAt(level, under, player.position());
            Vec3 flat = carried == null ? new Vec3(moved.x, 0.0, moved.z) : new Vec3(moved.x - carried.x / 20.0, 0.0, moved.z - carried.z / 20.0);
            // Standing, or a teleport (faster than a sprint), is not a walk.
            boolean walks = flat.lengthSqr() > MOVED * MOVED && moved.horizontalDistanceSqr() < 1.0;
            track.still = walks ? 0 : track.still + 1;
            if (moved.horizontalDistanceSqr() >= 1.0 || track.still > PhysicsTuning.PUSH_KEPT_TICKS || player.isSpectator() || !player.isAlive() || player.isPassenger()) {
                track.hands.clear();
            } else if (walks) {
                if (bodies == null) bodies = SableBridge.bodies(level);
                push(level, player, track, flat.normalize(), under, bodies);
            }
            show(player, track, now);
        }
        TRACKS.keySet().removeIf(id -> level.getServer().getPlayerList().getPlayer(id) == null);
    }

    /** Tells everybody who sees them, again and again while it lasts: somebody who comes near later learns it too. */
    private static void show(ServerPlayer player, Track track, long now) {
        if (track.hands.isEmpty()) {
            track.pushed = 0;
            track.idle = Math.min(99, track.idle + 1);
        } else {
            track.pushed++;
            track.idle = 0;
        }
        boolean on = track.shown ? track.idle <= PhysicsTuning.PUSH_POSE_OUT_TICKS : track.pushed >= PhysicsTuning.PUSH_POSE_IN_TICKS;
        if (on != track.shown || on && now % PushingPayload.EVERY == 0) {
            track.shown = on;
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new PushingPayload(player.getId(), on));
        }
    }

    private static void push(ServerLevel level, ServerPlayer player, Track track, Vec3 heading, @Nullable UUID under, List<SableBridge.Body> bodies) {
        AABB box = player.getBoundingBox();
        double half = box.getXsize() / 2;
        double pace = Math.min(PhysicsTuning.PUSH_MAX_SPEED, player.getAttributeValue(Attributes.MOVEMENT_SPEED) * PACE_PER_ATTRIBUTE * (player.isCrouching() ? 0.3 : 1.0));
        Set<UUID> had = new HashSet<>(track.hands);
        track.hands.clear();
        for (SableBridge.Body body : bodies) {
            if (body.mass() > PhysicsTuning.PUSH_MAX_MASS || body.pinned() || body.id().equals(under)) continue;
            // From the knees up: a body under the feet is a floor, not an obstacle.
            if (body.box().maxY < box.minY + 0.3 || body.box().minY > box.maxY) continue;
            // A client sees a body a moment late, so one already in hand is kept over a longer gap.
            double far = PhysicsTuning.PUSH_REACH + (had.contains(body.id()) ? body.velocity().horizontalDistance() * PhysicsTuning.PUSH_LAG * 2 : 0);
            if (!body.box().intersects(box.inflate(far + 0.5, 0, far + 0.5))) continue;
            if (KinematicMover.isPlatform(level, body.id()) || GrabController.isHeld(body.id()) || PlateCatch.caught(level, body.id())) continue;
            // Which side of it they stand at, in the body's own grid, where its sides are straight.
            AABB own = SableBridge.blocks(level, body.id());
            Vec3 at = SableBridge.toBody(level, body.id(), player.position());
            if (own == null || at == null) continue;
            double x = Math.abs(at.x - own.getCenter().x) - own.getXsize() / 2 - half, z = Math.abs(at.z - own.getCenter().z) - own.getZsize() / 2 - half;
            // Past a corner they have no side of it.
            if (Math.max(x, z) > far || Math.min(x, z) > 0) continue;
            Vec3 away = SableBridge.direction(level, body.id(), x > z ? new Vec3(-Math.signum(at.x - own.getCenter().x), 0, 0) : new Vec3(0, 0, -Math.signum(at.z - own.getCenter().z)));
            away = new Vec3(away.x, 0, away.z);
            // On its edge it has no side that faces them: straight away from them, then.
            if (away.lengthSqr() < 0.25) away = new Vec3(body.position().x - player.getX(), 0, body.position().z - player.getZ());
            if (away.lengthSqr() < 1.0e-6) continue;
            away = away.normalize();
            double square = heading.dot(away);
            // Walking past it, or away.
            if (square < PhysicsTuning.PUSH_SQUARE) continue;
            track.hands.add(body.id());
            PhysicsDamage.credit(level, body.id(), player);
            Vec3 carried = under == null ? Vec3.ZERO : SableBridge.velocityAt(level, under, body.position());
            double has = body.velocity().subtract(carried == null ? Vec3.ZERO : carried).dot(away);
            double wanted = pace * square * Math.min(1.0, PhysicsTuning.PUSH_EASY_MASS / Math.max(body.mass(), 0.01));
            if (wanted > has) SableBridge.applyImpulse(level, body.id(), away.scale((wanted - has) * body.mass()));
        }
    }
}
