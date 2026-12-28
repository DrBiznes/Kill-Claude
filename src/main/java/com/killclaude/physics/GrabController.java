package com.killclaude.physics;

import com.killclaude.net.KcNetwork;
import com.killclaude.net.ToolGripPayload;
import com.killclaude.net.ToolGripPayload.Grip;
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
 * <p>Memory only. Server thread only.
 */
public final class GrabController {
    private GrabController() {}

    private record Hold(UUID body, net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> level) {}

    private static final Map<UUID, Hold> HOLDS = new HashMap<>();
    /** What each player with the tool in hand was last told ({@link #tell}). */
    private static final Map<UUID, Grip> TOLD = new HashMap<>();
    private static final int TELL_EVERY = 2;

    static void clear() {
        HOLDS.clear();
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
        SableBridge.Body body = aimedAt(level, player);
        if (body == null || tooHeavy(body)) return false;
        HOLDS.put(player.getUUID(), new Hold(body.id(), level.dimension()));
        return true;
    }

    /** Too heavy even to drag with everyone already on it plus one more: the tool finds no grip. */
    private static boolean tooHeavy(SableBridge.Body body) {
        return body.mass() > PhysicsTuning.DRAG_MASS * (holders(body.id()) + 1);
    }

    /** What {@link #grab} would do now, or that it already has. */
    private static Grip grip(ServerPlayer player) {
        if (held(player) != null) return Grip.HELD;
        SableBridge.Body body = aimedAt(player.serverLevel(), player);
        return body == null || tooHeavy(body) ? Grip.NOTHING : Grip.IN_REACH;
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
        return HOLDS.remove(player.getUUID()) != null;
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
                continue;
            }
            Vec3 point = holdPoint(player);
            Vec3 gap = point.subtract(body.position());
            if (gap.length() > PhysicsTuning.GRIP_BREAK || body.position().distanceTo(player.getEyePosition()) > PhysicsTuning.GRIP_BREAK_HOLDER) {
                it.remove();
                continue;
            }
            int holders = holders(hold.body);
            if (body.mass() > PhysicsTuning.DRAG_MASS * holders) continue;
            boolean carry = body.mass() <= PhysicsTuning.LIFT_MASS * holders;
            Vec3 wanted = gap.scale(PhysicsTuning.HOLD_GAIN);
            if (wanted.length() > PhysicsTuning.HOLD_MAX_SPEED) wanted = wanted.normalize().scale(PhysicsTuning.HOLD_MAX_SPEED);
            SableBridge.steer(level, hold.body, wanted, carry ? PhysicsTuning.HOLD_PULL : PhysicsTuning.DRAG_PULL, carry, PhysicsTuning.HOLD_CALM);
        }
    }

    static Vec3 holdPoint(ServerPlayer player) {
        return player.getEyePosition().add(player.getLookAngle().scale(PhysicsTuning.HOLD_DISTANCE));
    }

    // ---- Launch and shove ----------------------------------------------------------------------

    /**
     * Throws the held body along the player's look direction. A body of mass 1 or less leaves at
     * full speed; heavier ones get proportionally less.
     *
     * @return false if the player holds nothing
     */
    public static boolean launch(ServerPlayer player) {
        Hold hold = HOLDS.remove(player.getUUID());
        if (hold == null) return false;
        ServerLevel level = player.serverLevel();
        SableBridge.Body body = SableBridge.info(level, hold.body);
        if (body == null) return false;
        double speed = PhysicsTuning.LAUNCH_SPEED / Math.max(1.0, body.mass());
        // Replace the speed it had: a throw goes where you look, whatever the body was doing.
        SableBridge.steer(level, hold.body, player.getLookAngle().scale(speed), 1.0, true, 0.0);
        PhysicsDamage.credit(level, hold.body, player);
        return true;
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
