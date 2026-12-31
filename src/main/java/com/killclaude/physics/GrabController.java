package com.killclaude.physics;

import com.killclaude.net.KcNetwork;
import com.killclaude.net.ToolGripPayload;
import com.killclaude.net.ToolGripPayload.Grip;
import com.killclaude.net.ToolHoldPayload;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Tool Use on the server (COMBAT §2.7a): the hold spring, the launch and the shove.
 *
 * <p><b>What can be grabbed.</b> A loose body: not a platform, not hinged to the world, and light
 * enough for the people pulling it. One holder carries up to mass 1 and drags up to mass 3 along
 * the floor; every extra holder adds the same again, so two players carry what one can only drag.
 * Until rooms mark bodies themselves (ROOM_KIT §5a) this rule stands in for the
 * {@code killclaude:grabbable} tag.
 *
 * <p><b>Holding.</b> The body is not teleported. Before every physics substep its velocity is
 * pulled towards the speed that would bring it to a point 2.5 blocks in front of the holder's
 * eyes. It still collides, so a wall stops it and a hard knock breaks the grip.
 *
 * <p><b>Throwing.</b> At what the holder looks at, through what they hold: the body is thrown from where it is so that it comes down on the
 * point their look ends on, what it falls on the way included ({@link #lobbed}). So it lands on the crosshair in both views, also while the body
 * still lags behind a turn. With the look on nothing it flies straight.
 *
 * <p><b>Catching.</b> A body that somebody throws at players to be caught ({@link #offer}) is taken by whoever faces it when it is near, with
 * the button pressed then or already down. Everything else has to be on the crosshair.
 *
 * <p><b>Somebody who can be taken hold of</b> ({@link GrabTarget}) is no body and is never carried. A grab on one only tells it.
 *
 * <p>Memory only. Server thread only.
 */
public final class GrabController {
    private GrabController() {}

    /** @param holder the player's entity id, for telling the clients when the player is gone */
    private record Hold(UUID body, net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> level, int holder) {}

    private static final Map<UUID, Hold> HOLDS = new HashMap<>();
    /** What each player with the tool in hand was last told ({@link #tell}). */
    private static final Map<UUID, Grip> TOLD = new HashMap<>();
    private static final int TELL_EVERY = 2;
    /** Bodies on their way to be caught, to the game time that lasts until. */
    private static final Map<UUID, Long> OFFERS = new HashMap<>();
    private static final int OFFER_TICKS = 2;

    static void clear() {
        HOLDS.clear();
        OFFERS.clear();
        TOLD.clear();
    }

    public static @Nullable UUID held(Player player) {
        Hold hold = HOLDS.get(player.getUUID());
        return hold == null ? null : hold.body;
    }

    public static boolean isHeld(UUID body) {
        for (Hold hold : HOLDS.values()) {
            if (hold.body.equals(body)) return true;
        }
        return false;
    }

    /**
     * This body may be caught in the air. Said again every tick for as long as that is so: it lapses by itself, so nothing is left over
     * from whoever threw it.
     */
    public static void offer(ServerLevel level, UUID body) {
        OFFERS.put(body, level.getGameTime() + OFFER_TICKS);
    }

    /** Takes a body out of the hands of everybody who holds it. */
    public static void drop(ServerLevel level, UUID body) {
        HOLDS.values().removeIf(hold -> {
            if (!hold.body.equals(body)) return false;
            letGo(level.getServer(), hold);
            return true;
        });
    }

    /** The nearest body on offer that this player faces and can reach, or null. */
    private static @Nullable SableBridge.Body catchable(ServerPlayer player) {
        if (OFFERS.isEmpty()) return null;
        ServerLevel level = player.serverLevel();
        OFFERS.values().removeIf(until -> until < level.getGameTime());
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        SableBridge.Body best = null;
        double nearest = PhysicsTuning.CATCH_RANGE;
        for (UUID id : OFFERS.keySet()) {
            SableBridge.Body body = SableBridge.info(level, id);
            if (body == null || isHeld(id)) continue;
            Vec3 way = body.position().subtract(eye);
            double far = way.length();
            if (far > nearest || far > PhysicsTuning.CATCH_CLOSE && way.dot(look) < far * PhysicsTuning.CATCH_CONE) continue;
            best = body;
            nearest = far;
        }
        return best;
    }

    /** With the button already down: takes what is on offer as soon as it is near enough. */
    static boolean catchNow(ServerPlayer player) {
        SableBridge.Body body = held(player) == null ? catchable(player) : null;
        if (body != null) take(player, body);
        return body != null;
    }

    static boolean isHolding(Entity entity, UUID body) {
        Hold hold = HOLDS.get(entity.getUUID());
        return hold != null && hold.body.equals(body);
    }

    /** A player holding this body, or null. */
    static @Nullable UUID holder(UUID body) {
        for (Map.Entry<UUID, Hold> entry : HOLDS.entrySet()) {
            if (entry.getValue().body.equals(body)) return entry.getKey();
        }
        return null;
    }

    private static int holders(UUID body) {
        int count = 0;
        for (Hold hold : HOLDS.values()) {
            if (hold.body.equals(body)) count++;
        }
        return count;
    }

    // ---- Grab ----------------------------------------------------------------------------------

    /** Grabs the loose body the player is looking at, within range and in plain sight. */
    public static boolean grab(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        SableBridge.Body body = catchable(player);
        if (body == null) body = aimedAt(level, player);
        if (body == null) {
            GrabTarget target = targetAt(player);
            if (target != null) target.grabbed(player);
            return target != null;
        }
        if (tooHeavy(body)) return false;
        take(player, body);
        return true;
    }

    private static void take(ServerPlayer player, SableBridge.Body body) {
        ServerLevel level = player.serverLevel();
        release(player);
        // What is caught in the air stops in the hand: at its speed it would tear itself loose again.
        if (OFFERS.remove(body.id()) != null) SableBridge.steer(level, body.id(), Vec3.ZERO, 1, true, 1);
        HOLDS.put(player.getUUID(), new Hold(body.id(), level.dimension(), player.getId()));
        AABB blocks = SableBridge.blocks(level, body.id());
        if (blocks != null) {
            Vec3 half = new Vec3(blocks.getXsize() / 2, blocks.getYsize() / 2, blocks.getZsize() / 2);
            announce(level, new ToolHoldPayload(player.getId(), true, body.id(), blocks.getCenter(), half));
        }
    }

    /** Everyone in the level draws the beam, so everyone is told. */
    private static void announce(ServerLevel level, ToolHoldPayload payload) {
        for (ServerPlayer to : level.players()) KcNetwork.sendToPlayer(to, payload);
    }

    private static void letGo(net.minecraft.server.MinecraftServer server, Hold hold) {
        ServerLevel level = server.getLevel(hold.level);
        if (level != null) announce(level, ToolHoldPayload.letGo(hold.holder));
    }

    /** Somebody on the player's line of sight who can be taken hold of now, with nothing in the way, or null. */
    private static @Nullable GrabTarget targetAt(ServerPlayer player) {
        Vec3 eye = player.getEyePosition(), end = eye.add(player.getLookAngle().scale(PhysicsTuning.GRAB_RANGE));
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player.level(), player, eye, end, new AABB(eye, end).inflate(1),
                entity -> entity instanceof GrabTarget target && entity.isAlive() && target.canGrab(player), PhysicsTuning.GRAB_SLACK);
        if (hit == null) return null;
        Vec3 at = hit.getEntity().getBoundingBox().getCenter();
        HitResult wall = player.level().clip(new ClipContext(eye, at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return wall.getType() == HitResult.Type.MISS || SableBridge.toWorld(player.level(), wall.getLocation()).distanceTo(at) < 0.8 ? (GrabTarget) hit.getEntity() : null;
    }

    /** Too heavy even to drag with everyone already on it plus one more: the tool finds no grip. */
    private static boolean tooHeavy(SableBridge.Body body) {
        return body.mass() > PhysicsTuning.DRAG_MASS * (holders(body.id()) + 1);
    }

    /** What {@link #grab} would do now, or that it already has. */
    private static Grip grip(ServerPlayer player) {
        if (held(player) != null) return Grip.HELD;
        if (catchable(player) != null) return Grip.IN_REACH;
        SableBridge.Body body = aimedAt(player.serverLevel(), player);
        if (body == null) return targetAt(player) == null ? Grip.NOTHING : Grip.IN_REACH;
        return tooHeavy(body) ? Grip.NOTHING : Grip.IN_REACH;
    }

    /** Tells whoever has the tool in hand, when it changes. */
    static void tell(ServerPlayer player) {
        if (player.tickCount % TELL_EVERY != 0) return;
        Grip grip = grip(player);
        if (TOLD.put(player.getUUID(), grip) != grip) KcNetwork.sendToPlayer(player, new ToolGripPayload(grip));
    }

    /** The tool is no longer in their hand. */
    static void putAway(ServerPlayer player) {
        release(player);
        TOLD.remove(player.getUUID());
        KcNetwork.sendToPlayer(player, new ToolGripPayload(Grip.NOTHING));
    }

    /** Lets go. The body keeps whatever speed it had. */
    public static boolean release(Player player) {
        Hold hold = HOLDS.remove(player.getUUID());
        if (hold != null && player.getServer() != null) letGo(player.getServer(), hold);
        return hold != null;
    }

    /** The nearest grabbable body on the player's line of sight, or null. */
    static @Nullable SableBridge.Body aimedAt(ServerLevel level, ServerPlayer player) {
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(PhysicsTuning.GRAB_RANGE));
        UUID under = SableBridge.bodyUnder(player);
        SableBridge.Body best = null;
        double bestDistance = Double.MAX_VALUE;
        for (SableBridge.Body body : SableBridge.bodies(level)) {
            if (!grabbable(level, body) || body.id().equals(under)) continue;
            // A little slack around the box: a single block eight blocks away is a small target.
            Optional<Vec3> hit = body.box().inflate(0.25).clip(eye, end);
            if (hit.isEmpty() && !body.box().inflate(0.25).contains(eye)) continue;
            double distance = hit.map(eye::distanceToSqr).orElse(0.0);
            if (distance < bestDistance) {
                best = body;
                bestDistance = distance;
            }
        }
        if (best == null) return null;
        // Not through a wall. Sable answers this ray for bodies too, far away in their own block grid, so only a
        // hit that is in the world and clearly nearer than the body counts as a wall.
        HitResult wall = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (wall.getType() != HitResult.Type.MISS) {
            Vec3 at = wall.getLocation();
            boolean inWorld = at.distanceToSqr(eye) <= (PhysicsTuning.GRAB_RANGE + 1.0) * (PhysicsTuning.GRAB_RANGE + 1.0);
            if (inWorld && at.distanceToSqr(eye) + 0.6 < bestDistance) return null;
        }
        return best;
    }

    static boolean grabbable(ServerLevel level, SableBridge.Body body) {
        return !body.pinned() && !KinematicMover.isPlatform(level, body.id());
    }

    // ---- Hold: once per physics substep --------------------------------------------------------

    static void physicsTick(ServerLevel level, double seconds) {
        if (HOLDS.isEmpty()) return;
        for (Iterator<Map.Entry<UUID, Hold>> it = HOLDS.entrySet().iterator(); it.hasNext();) {
            Map.Entry<UUID, Hold> entry = it.next();
            Hold hold = entry.getValue();
            if (hold.level != level.dimension()) continue;
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(entry.getKey());
            SableBridge.Body body = SableBridge.info(level, hold.body);
            if (player == null || !player.isAlive() || player.level() != level || body == null || !grabbable(level, body)) {
                it.remove();
                announce(level, ToolHoldPayload.letGo(hold.holder));
                continue;
            }
            Vec3 point = holdPoint(player);
            Vec3 gap = point.subtract(body.position());
            if (gap.length() > PhysicsTuning.GRIP_BREAK || body.position().distanceTo(player.getEyePosition()) > PhysicsTuning.GRIP_BREAK_HOLDER) {
                it.remove();
                announce(level, ToolHoldPayload.letGo(hold.holder));
                continue;
            }
            int holders = holders(hold.body);
            if (body.mass() > PhysicsTuning.DRAG_MASS * holders) continue;
            boolean carry = body.mass() <= PhysicsTuning.LIFT_MASS * holders;
            if (carry) gap = overStep(level, body, point).subtract(body.position());
            Vec3 wanted = gap.scale(PhysicsTuning.HOLD_GAIN);
            if (wanted.length() > PhysicsTuning.HOLD_MAX_SPEED) wanted = wanted.normalize().scale(PhysicsTuning.HOLD_MAX_SPEED);
            SableBridge.steer(level, hold.body, wanted, carry ? PhysicsTuning.HOLD_PULL : PhysicsTuning.DRAG_PULL, carry, PhysicsTuning.HOLD_CALM);
        }
    }

    /**
     * The hold point, raised so that the body goes over a step on its way there: held low, it would push against the step's side and
     * stay behind. Only a step of up to {@link PhysicsTuning#HOLD_STEP} from where the body is; anything higher is a wall and stops it.
     */
    private static Vec3 overStep(ServerLevel level, SableBridge.Body body, Vec3 point) {
        Vec3 at = body.position(), ahead = point.subtract(at).multiply(1, 0, 1);
        double half = body.box().getYsize() / 2, bottom = Math.max(point.y - half, body.box().minY), floor = Double.NEGATIVE_INFINITY;
        if (ahead.length() > 0.2) floor = stepAt(level, at.add(ahead.normalize().scale(Math.min(ahead.length(), body.box().getXsize() / 2 + 0.3))), bottom);
        floor = Math.max(floor, stepAt(level, point, bottom));
        return point.y - half >= floor + PhysicsTuning.HOLD_CLEAR ? point : new Vec3(point.x, floor + half + PhysicsTuning.HOLD_CLEAR, point.z);
    }

    /** The top of what stands in this column between the bottom of a body and a step above it, or minus infinity: nothing, or a wall. */
    private static double stepAt(ServerLevel level, Vec3 at, double bottom) {
        double top = Double.NEGATIVE_INFINITY;
        for (int y = (int) Math.floor(bottom - 0.01); y <= Math.floor(bottom + PhysicsTuning.HOLD_STEP); y++) {
            net.minecraft.core.BlockPos pos = net.minecraft.core.BlockPos.containing(at.x, y, at.z);
            var shape = level.getBlockState(pos).getCollisionShape(level, pos);
            if (!shape.isEmpty()) top = y + shape.max(net.minecraft.core.Direction.Axis.Y);
        }
        return top > bottom + PhysicsTuning.HOLD_STEP ? Double.NEGATIVE_INFINITY : top;
    }

    static Vec3 holdPoint(ServerPlayer player) {
        return player.getEyePosition().add(player.getLookAngle().scale(PhysicsTuning.HOLD_DISTANCE));
    }

    // ---- Launch and shove ----------------------------------------------------------------------

    /**
     * Where the player's look ends: on a wall, on a body, on somebody, or {@code far} blocks off. One body is looked through.
     *
     * @param half half the height of what will be thrown there: somebody small is aimed at that far above their feet
     */
    static Vec3 lookEnds(ServerPlayer player, @Nullable UUID through, double far, double half) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition(), end = eye.add(player.getLookAngle().scale(far));
        BlockHitResult wall = SableBridge.clip(level, eye, end, player, id -> id.equals(through));
        Vec3 at = wall.getType() == HitResult.Type.MISS ? end : SableBridge.toWorld(level, wall.getLocation());
        // Somebody with one place to hit comes before whoever stands between, as long as it is that place that is looked at.
        for (net.minecraft.world.entity.Entity big : level.getEntities(player, new AABB(eye, at).inflate(6), entity -> entity instanceof ThrowTarget && entity.isAlive())) {
            Vec3 there = ((ThrowTarget) big).thrownAt(eye, at);
            if (there != null) return there;
        }
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, player, eye, at, new AABB(eye, at).inflate(1), entity -> entity.isPickable() && !entity.isSpectator(), 0f);
        if (hit == null) return at;
        if (hit.getEntity() instanceof ThrowTarget big) return big.throwPoint();
        // Its middle, but never so low that what is thrown meets the floor before it meets them.
        Vec3 middle = hit.getEntity().getBoundingBox().getCenter();
        return new Vec3(middle.x, Math.max(middle.y, hit.getEntity().getY() + half + 0.1), middle.z);
    }

    /**
     * Throws the held body at what the player looks at ({@link #lookEnds}). A body of mass 1 or less leaves at
     * full speed; heavier ones get proportionally less.
     *
     * @return false if the player holds nothing
     */
    public static boolean launch(ServerPlayer player) {
        Hold hold = HOLDS.remove(player.getUUID());
        if (hold == null) return false;
        letGo(player.server, hold);
        ServerLevel level = player.serverLevel();
        SableBridge.Body body = SableBridge.info(level, hold.body);
        if (body == null) return false;
        hurl(player, level, body);
        return true;
    }

    /**
     * For a helper that throws for a player, the Carry (docs/SUBAGENTS.md §2): the loose body their crosshair is on, or else the nearest
     * one to them, goes where they look as if they had thrown it, and what it hits is their doing.
     *
     * @param range how far from the player a body may be that they don't look at
     * @return where the body was, or null if there is none to throw
     */
    public static @Nullable Vec3 throwFor(ServerPlayer player, double range) {
        ServerLevel level = player.serverLevel();
        SableBridge.Body body = aimedAt(level, player);
        if (body == null || isHeld(body.id()) || tooHeavy(body)) {
            UUID under = SableBridge.bodyUnder(player);
            body = null;
            for (SableBridge.Body other : SableBridge.bodies(level)) {
                if (!grabbable(level, other) || other.id().equals(under) || isHeld(other.id()) || tooHeavy(other)) continue;
                double far = other.position().distanceToSqr(player.position());
                if (far <= range * range && (body == null || far < body.position().distanceToSqr(player.position()))) body = other;
            }
        }
        if (body == null) return null;
        hurl(player, level, body);
        return body.position();
    }

    private static void hurl(ServerPlayer player, ServerLevel level, SableBridge.Body body) {
        UUID id = body.id();
        double speed = PhysicsTuning.LAUNCH_SPEED / Math.max(1.0, body.mass());
        Vec3 look = player.getLookAngle(), ends = lookEnds(player, id, PhysicsTuning.LAUNCH_AIM_RANGE, body.box().getYsize() / 2), way = ends.subtract(body.position());
        // What is nearer than the body, or beside it, is not thrown at: then it goes as the look does.
        if (way.lengthSqr() < 9.0 || way.normalize().dot(look) < 0.7) way = look;
        else if (ends.distanceTo(player.getEyePosition()) > PhysicsTuning.LAUNCH_AIM_RANGE - 0.5) way = way.normalize();
        else way = lobbed(level, body.position(), ends, speed, atItsPlace(level, player, ends));
        // Replace the speed it had: a throw goes where you look, whatever the body was doing.
        SableBridge.steer(level, id, way.scale(speed), 1.0, true, 0.0);
        ToolFx.thrown(level, body.position(), way);
        PhysicsDamage.credit(level, id, player);
    }

    /**
     * The way to throw so that the body comes down on {@code to}: a little above the straight line, by what it falls on the way. Far things get
     * less of it and the farthest none, so nothing is ever lobbed high: there the throw is straight, and falls short as a throw does.
     */
    static Vec3 lobbed(ServerLevel level, Vec3 from, Vec3 to, double speed) {
        return lobbed(level, from, to, speed, false);
    }

    /** Whether a throw goes at the one place of a {@link ThrowTarget}: then it gets there from anywhere. */
    private static boolean atItsPlace(ServerLevel level, ServerPlayer player, Vec3 to) {
        return !level.getEntities(player, new AABB(to, to).inflate(6), entity -> entity instanceof ThrowTarget big && big.throwPoint().distanceToSqr(to) < 1e-6).isEmpty();
    }

    private static Vec3 lobbed(ServerLevel level, Vec3 from, Vec3 to, double speed, boolean whole) {
        Vec3 gap = to.subtract(from), straight = gap.normalize();
        double flat = gap.horizontalDistance(), g = Math.abs(SableBridge.gravity(level).y);
        double share = whole ? 1 : Math.min(1.0, (PhysicsTuning.LAUNCH_LOB_NONE - gap.length()) / (PhysicsTuning.LAUNCH_LOB_NONE - PhysicsTuning.LAUNCH_LOB_FULL));
        double root = speed * speed * speed * speed - g * (g * flat * flat + 2 * gap.y * speed * speed);
        if (share <= 0 || flat < 0.5 || g < 1e-6 || root < 0) return straight;
        double level0 = Math.atan2(gap.y, flat), lob = Math.atan((speed * speed - Math.sqrt(root)) / (g * flat));
        double pitch = level0 + (lob - level0) * share;
        return new Vec3(gap.x / flat * Math.cos(pitch), Math.sin(pitch), gap.z / flat * Math.cos(pitch));
    }

    /**
     * A short cone in front of the player: loose bodies get a push, light enemies are knocked back.
     * No damage of its own.
     *
     * @return how many things were pushed
     */
    public static int shove(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        int pushed = 0;
        for (SableBridge.Body body : SableBridge.bodies(level)) {
            if (!grabbable(level, body) || !inCone(eye, look, body.box().getCenter(), body.box())) continue;
            double speed = PhysicsTuning.SHOVE_SPEED / Math.max(1.0, body.mass());
            SableBridge.addVelocity(level, body.id(), look.scale(speed));
            PhysicsDamage.credit(level, body.id(), player);
            pushed++;
        }
        List<LivingEntity> near = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(PhysicsTuning.SHOVE_RANGE), e -> e != player && e.isAlive() && !(e instanceof Player)));
        for (LivingEntity enemy : near) {
            if (enemy.getMaxHealth() > PhysicsTuning.SHOVE_ENEMY_MAX_HEALTH) continue;
            if (!inCone(eye, look, enemy.getBoundingBox().getCenter(), enemy.getBoundingBox())) continue;
            Vec3 flat = new Vec3(look.x, 0.0, look.z);
            if (flat.lengthSqr() < 1.0e-6) continue;
            flat = flat.normalize().scale(PhysicsTuning.SHOVE_ENEMY_PUSH);
            enemy.push(flat.x, PhysicsTuning.SHOVE_ENEMY_LIFT, flat.z);
            enemy.hurtMarked = true;
            pushed++;
        }
        return pushed;
    }

    private static boolean inCone(Vec3 eye, Vec3 look, Vec3 centre, net.minecraft.world.phys.AABB box) {
        if (box.contains(eye)) return true;
        Vec3 to = centre.subtract(eye);
        // Measured to the nearest face, so a wide body right in front counts even if its centre is far.
        double distance = Math.sqrt(box.distanceToSqr(eye));
        return distance <= PhysicsTuning.SHOVE_RANGE && to.normalize().dot(look) >= PhysicsTuning.SHOVE_CONE;
    }
}
