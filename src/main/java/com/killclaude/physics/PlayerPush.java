package com.killclaude.physics;

import com.killclaude.net.PushingPayload;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Walking into a loose body pushes it (TECH §5b, GAME_DESIGN §1b). Sable makes a body solid to a player but does not let
 * the player move it; without this a crate in a doorway is a wall.
 *
 * <p>A player who walks against a side of a body has it by that side: it goes straight away from that side, never along
 * it, at the pace the player walks, and it is not turned or tipped on the way. The speed is held in every physics step, so
 * the floor's grip does not make it stutter. A heavier body goes slower, and anything over {@link PhysicsTuning#PUSH_MAX_MASS}
 * stays put. Two players on one side push no faster than one; from two sides they hold each other up.
 *
 * <p>The server does not know a client's input. It sees how far the player moved, and that comes late: a client walks
 * against the body where it saw it a moment ago, so to the server the pusher trails a little behind. A body in hand
 * is therefore kept over a gap that grows with its speed, and a player who stands for a moment against a body that has
 * not started yet still pushes. When the player stops or turns away the body is braked, hard, so it stays where they left
 * it. Server thread only.
 */
public final class PlayerPush {
    private PlayerPush() {}

    private static final class Track {
        Vec3 last = Vec3.ZERO;
        /** Smoothed, blocks per second, level. */
        Vec3 speed = Vec3.ZERO;
        /** Game ticks since they last moved, and for how many in a row they have been getting slower. */
        int still = 99, slowing;
        double fast;
        /** Bodies in hand, each with how squarely they last walked at its side (1 is head on). */
        final Map<UUID, Double> hands = new HashMap<>();
        int pushed, idle = 99;
        boolean shown;
    }

    /** A body pushed a moment ago: when last, and what the players wanted of it then. A speed, level; opposite wishes cancel. */
    private static final class Drive {
        final ResourceKey<Level> level;
        long time;
        /** The deck the pusher stands on, or null: speeds are counted on it. */
        @Nullable UUID ground;
        Vec3 wanted = Vec3.ZERO;
        double most, share = 1;

        Drive(ResourceKey<Level> level) {
            this.level = level;
        }
    }

    private static final Map<UUID, Track> TRACKS = new HashMap<>();
    private static final Map<UUID, Drive> DRIVES = new HashMap<>();
    /** Blocks a second for each point of the movement speed attribute: 0.1 walks 4.317. */
    private static final double PACE_PER_ATTRIBUTE = 43.17;
    /** Slower than this in a game tick is standing. */
    private static final double MOVED = 0.02;

    static void clear() {
        TRACKS.clear();
        DRIVES.clear();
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
            // Faster than a sprint is a teleport, not a walk.
            if (moved.horizontalDistanceSqr() >= 1.0) {
                track.speed = Vec3.ZERO;
                track.still = 99;
                track.slowing = 0;
                track.hands.clear();
            } else {
                double fast = flat.length() * 20.0;
                track.slowing = fast < track.fast * PhysicsTuning.PUSH_SLOWING ? track.slowing + 1 : 0;
                track.fast = fast;
                track.speed = track.speed.lerp(flat.scale(20.0), PhysicsTuning.PUSH_FOLLOW);
                track.still = flat.lengthSqr() > MOVED * MOVED ? 0 : Math.min(99, track.still + 1);
            }
            boolean able = !player.isSpectator() && player.isAlive() && !player.isPassenger() && track.still <= PhysicsTuning.PUSH_START_KEPT_TICKS;
            if (!able) {
                track.hands.clear();
            } else {
                if (bodies == null) bodies = SableBridge.bodies(level);
                push(level, player, track, flat, under, bodies, now);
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

    private static void push(ServerLevel level, ServerPlayer player, Track track, Vec3 moved, @Nullable UUID under, List<SableBridge.Body> bodies, long now) {
        AABB box = player.getBoundingBox();
        double half = box.getXsize() / 2;
        double pace = Math.min(PhysicsTuning.PUSH_MAX_SPEED, player.getAttributeValue(Attributes.MOVEMENT_SPEED) * PACE_PER_ATTRIBUTE * (player.isCrouching() ? 0.3 : 1.0) * PhysicsTuning.PUSH_PACE);
        Vec3 heading = track.still == 0 ? moved.normalize() : null;
        Map<UUID, Double> had = new HashMap<>(track.hands);
        track.hands.clear();
        for (SableBridge.Body body : bodies) {
            Double held = had.get(body.id());
            if (body.mass() > PhysicsTuning.PUSH_MAX_MASS || body.pinned() || body.id().equals(under)) continue;
            // From the knees up: a body under the feet is a floor, not an obstacle.
            if (body.box().maxY < box.minY + 0.3 || body.box().minY > box.maxY) continue;
            // Taken a moment before they reach it, so it is under way when they do. In hand, kept over what a late client explains.
            Vec3 has = on(level, under, body);
            double far = PhysicsTuning.PUSH_REACH + (held == null ? track.speed.horizontalDistance() * PhysicsTuning.PUSH_EARLY : has.length() * PhysicsTuning.PUSH_LAG * 2);
            if (!body.box().intersects(box.inflate(far + 0.5, 0, far + 0.5))) continue;
            if (KinematicMover.isPlatform(level, body.id()) || GrabController.isHeld(body.id())) continue;
            // Which side of it they stand at, in the body's own grid, where its sides are straight.
            AABB own = SableBridge.blocks(level, body.id());
            Vec3 at = SableBridge.toBody(level, body.id(), player.position());
            if (own == null || at == null) continue;
            double x = Math.abs(at.x - own.getCenter().x) - own.getXsize() / 2 - half, z = Math.abs(at.z - own.getCenter().z) - own.getZsize() / 2 - half;
            boolean alongX = x > z;
            // Past a corner they have no side of it.
            if (Math.max(x, z) > far || Math.min(x, z) > 0) continue;
            Vec3 away = SableBridge.direction(level, body.id(), alongX ? new Vec3(-Math.signum(at.x - own.getCenter().x), 0, 0) : new Vec3(0, 0, -Math.signum(at.z - own.getCenter().z)));
            away = new Vec3(away.x, 0, away.z);
            // On its edge it has no side that faces them: straight away from them, then.
            if (away.lengthSqr() < 0.25) away = new Vec3(body.position().x - player.getX(), 0, body.position().z - player.getZ());
            if (away.lengthSqr() < 1.0e-6) continue;
            away = away.normalize();
            double along = has.dot(away);
            double square;
            if (heading != null) {
                square = heading.dot(away);
                // Walking past it, or away.
                if (square < PhysicsTuning.PUSH_SQUARE) continue;
            } else if (held != null && track.still <= (along > PhysicsTuning.PUSH_RUNNING ? PhysicsTuning.PUSH_KEPT_TICKS : PhysicsTuning.PUSH_START_KEPT_TICKS)) {
                // They stand: against a body that has not started for them yet, or they let go. A running one shows which at once.
                square = held;
            } else {
                continue;
            }
            // Faster than a push gets it: thrown or shoved, and it may fly on.
            if (has.length() >= PhysicsTuning.PUSH_MAX_SPEED * 1.25) continue;
            track.hands.put(body.id(), square);
            PhysicsDamage.credit(level, body.id(), player);
            // At the pusher's pace while they are close behind. Farther ahead of them than a late client explains, it lets them catch up.
            double gap = Math.max(x, z), lead = PhysicsTuning.PUSH_LEAD + Math.max(0, along) * PhysicsTuning.PUSH_LAG;
            double share = Math.min(1.0, PhysicsTuning.PUSH_EASY_MASS / Math.max(body.mass(), 0.01));
            double speed = pace * square;
            if (gap > lead) speed = Math.max(Math.min(speed, Math.max(0, track.speed.dot(away))), speed * (1 - (gap - lead) / PhysicsTuning.PUSH_REACH));
            // They come to a stop behind it: it stops with them, and does not wait until they stand.
            // A bump against it as it starts costs them speed for a tick or two; only longer is letting go.
            if (track.slowing >= PhysicsTuning.PUSH_SLOWING_TICKS && moved.dot(away) * 20.0 < speed * PhysicsTuning.PUSH_LET_GO) speed = Math.min(speed, Math.max(0, moved.dot(away) * 20.0));
            speed *= share;
            Drive drive = DRIVES.computeIfAbsent(body.id(), id -> new Drive(level.dimension()));
            if (drive.time != now) {
                drive.time = now;
                drive.ground = under;
                drive.wanted = Vec3.ZERO;
                drive.most = 0;
            }
            drive.wanted = drive.wanted.add(away.scale(speed));
            drive.most = Math.max(drive.most, speed);
            drive.share = share;
        }
    }

    /** How fast a body goes, level, as seen from the deck somebody stands on. */
    private static Vec3 on(ServerLevel level, @Nullable UUID ground, SableBridge.Body body) {
        Vec3 carried = ground == null || ground.equals(body.id()) ? null : SableBridge.velocityAt(level, ground, body.position());
        return carried == null ? new Vec3(body.velocity().x, 0, body.velocity().z) : new Vec3(body.velocity().x - carried.x, 0, body.velocity().z - carried.z);
    }

    /** Once per physics step: holds every pushed body at its speed, and stops the ones let go. */
    static void physicsTick(ServerLevel level, double seconds) {
        if (DRIVES.isEmpty()) return;
        long now = level.getGameTime();
        double calmed = 1 - Math.exp(-PhysicsTuning.PUSH_CALM * seconds), straight = 1 - Math.exp(-PhysicsTuning.PUSH_STRAIGHT * seconds);
        for (Iterator<Map.Entry<UUID, Drive>> it = DRIVES.entrySet().iterator(); it.hasNext();) {
            Map.Entry<UUID, Drive> entry = it.next();
            Drive drive = entry.getValue();
            if (drive.level != level.dimension()) continue;
            long since = now - drive.time;
            SableBridge.Body body = since > PhysicsTuning.PUSH_BRAKE_TICKS || since < 0 ? null : SableBridge.info(level, entry.getKey());
            // Falling, thrown, or in someone's hands: no longer ours to steer or stop.
            Vec3 has = body == null ? Vec3.ZERO : on(level, drive.ground, body);
            if (body == null || Math.abs(body.velocity().y) > PhysicsTuning.PUSH_FALLING || has.length() > PhysicsTuning.PUSH_MAX_SPEED * 1.25 || GrabController.isHeld(body.id())) {
                it.remove();
                continue;
            }
            // A barrel is pushed to roll: its spin is its own.
            double calm = PhysicsDamage.rolls(body.id()) ? 0 : calmed;
            Vec3 ground = new Vec3(body.velocity().x - has.x, 0, body.velocity().z - has.z);
            if (since > 1) {
                // Let go: to a stop, evenly. A barrel rolls on (toys.Barrels).
                if (calm == 0) {
                    it.remove();
                    continue;
                }
                double speed = has.length(), less = PhysicsTuning.PUSH_STOP * seconds;
                if (speed < 1.0e-3) continue;
                SableBridge.steer(level, body.id(), ground.add(has.scale(Math.max(0, speed - less) / speed)), 1.0, false, calm);
                continue;
            }
            Vec3 wanted = drive.wanted.length() > drive.most ? drive.wanted.normalize().scale(drive.most) : drive.wanted;
            double speed = wanted.length();
            Vec3 way = speed > 1.0e-3 ? wanted.scale(1 / speed) : has.length() > 1.0e-3 ? has.normalize() : new Vec3(1, 0, 0);
            double along = has.dot(way);
            Vec3 aside = has.subtract(way.scale(along));
            double change = Math.clamp(speed - along, -PhysicsTuning.PUSH_STOP * seconds, PhysicsTuning.PUSH_START * drive.share * seconds);
            SableBridge.steer(level, body.id(), ground.add(way.scale(along + change)).add(aside.scale(1 - straight)), 1.0, false, calm);
        }
    }
}
