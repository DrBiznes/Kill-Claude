package com.killclaude.combat.weapon.client;

import com.killclaude.client.ClientCombatState;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.Momentum;
import com.killclaude.combat.Move;
import com.killclaude.combat.Move.Tuning;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.net.MovePayload;
import com.killclaude.physics.SableBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * The predicted moves that come from items (COMBAT_AND_ITEMS §2.5): Wall Kick, Slam, Leap. Same model as the
 * double jump: the client moves itself at once and tells the server, which checks ownership and
 * deals the landing damage. Each tick it also works out which moves the inputs would perform right
 * now, for the HUD's mobility strip. Client thread only.
 */
final class MoveClient {
    private MoveClient() {}

    /** How far down to look for the floor; anything higher counts as this high. */
    private static final double FLOOR_SCAN = 32.0;

    private static boolean jumpWasDown;
    private static boolean sneakWasDown;
    private static boolean groundedAtTickStart;
    private static boolean sprintingAtTickStart;
    private static boolean slamming;
    private static int kickSlowTicks;
    /** The wall face kicked last; the same face can't be kicked again until landing. */
    @Nullable
    private static Direction lastKickWall;
    private static int ticks;
    private static int leapReadyTick;
    private static double slamFromY;
    private static double slamHeight;
    private static int slamLandedTick = Integer.MIN_VALUE / 2;

    static void reset() {
        jumpWasDown = false;
        sneakWasDown = false;
        groundedAtTickStart = false;
        sprintingAtTickStart = false;
        slamming = false;
        kickSlowTicks = 0;
        lastKickWall = null;
        leapReadyTick = 0;
        slamLandedTick = Integer.MIN_VALUE / 2;
        clearHud();
    }

    private static void clearHud() {
        ClientCombatState.wallKickReady = false;
        ClientCombatState.slamReady = false;
        ClientCombatState.leapReady = false;
        ClientCombatState.heightAboveFloor = 0;
        ClientCombatState.leapCooldown = 0;
    }

    static void preTick() {
        LocalPlayer player = Minecraft.getInstance().player;
        groundedAtTickStart = player != null && player.onGround();
        sprintingAtTickStart = player != null && player.isSprinting();
    }

    /** @return true if this tick's jump press was used by a move (so the air jump must not use it too) */
    static boolean postTick() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            reset();
            return false;
        }
        ticks++;
        boolean jumpDown = player.input != null && player.input.jumping;
        boolean sneakDown = player.input != null && player.input.shiftKeyDown;
        boolean freshJump = jumpDown && !jumpWasDown;
        boolean freshSneak = sneakDown && !sneakWasDown;
        jumpWasDown = jumpDown;
        sneakWasDown = sneakDown;

        if (!CombatZones.isCombatZone(player)) {
            slamming = false;
            kickSlowTicks = 0;
            clearHud();
            return false;
        }
        int mask = ClientCombatState.moveMask;
        boolean blocked = !player.isAlive() || player.isSpectator() || player.getAbilities().flying || player.isFallFlying()
                || player.isPassenger() || player.isInWater() || player.isInLava() || player.onClimbable();
        boolean onGround = player.onGround();

        if (slamming && onGround) {
            slamHeight = Math.max(0, slamFromY - player.getY());
            slamLandedTick = ticks;
        }
        if (onGround || blocked) {
            slamming = false;
            kickSlowTicks = 0;
            if (onGround) lastKickWall = null;
        }
        if (slamming) {
            Vec3 m = player.getDeltaMovement();
            player.setDeltaMovement(m.x * 0.2, -Tuning.SLAM_SPEED, m.z * 0.2);
        } else if (kickSlowTicks > 0) {
            kickSlowTicks--;
            Vec3 m = player.getDeltaMovement();
            if (m.y < -Tuning.WALL_KICK_FALL_CAP) player.setDeltaMovement(m.x, -Tuning.WALL_KICK_FALL_CAP, m.z);
        }

        // What the inputs would do right now (also drives the HUD).
        double height = onGround ? 0 : heightAboveFloor(player);
        Direction wall = !onGround && !blocked && Move.WALL_KICK.in(mask) ? touchingWall(player) : null;
        boolean wallKick = wall != null && wall != lastKickWall;
        boolean slam = Move.SLAM.in(mask) && !onGround && !blocked && !slamming && height >= Tuning.SLAM_MIN_HEIGHT;
        int leapLeft = Math.max(0, leapReadyTick - ticks);
        boolean leap = Move.LEAP.in(mask) && onGround && !blocked && player.isSprinting() && leapLeft == 0;
        ClientCombatState.wallKickReady = wallKick;
        ClientCombatState.slamReady = slam;
        ClientCombatState.leapReady = leap;
        ClientCombatState.heightAboveFloor = height;
        ClientCombatState.leapCooldown = Math.min(1, leapLeft / (float) ClientCombatState.leapCooldownTicks);

        if (blocked) return false;
        // Leap: a sprint jump. The vanilla jump already left the ground this tick; turn it into a lunge.
        if (Move.LEAP.in(mask) && freshJump && groundedAtTickStart && sprintingAtTickStart && leapLeft == 0) {
            leap(player);
            return true;
        }
        if (wallKick && freshJump && !groundedAtTickStart) {
            wallKick(player, wall);
            return true;
        }
        if (slam && freshSneak) slam(player);
        return false;
    }

    /** The speed a jump now leaves with because a Slam has just landed, or 0. */
    static double slamDash(Vec3 leaving, Vec3 wish) {
        double speed = Momentum.slamDash(slamHeight, ticks - slamLandedTick, leaving, wish);
        if (speed > 0) slamLandedTick = Integer.MIN_VALUE / 2;
        return speed;
    }

    private static void slam(LocalPlayer player) {
        slamming = true;
        slamFromY = player.getY();
        kickSlowTicks = 0;
        player.setDeltaMovement(0, -Tuning.SLAM_SPEED, 0);
        player.playSound(SoundEvents.ENDER_DRAGON_FLAP, 0.5f, 0.6f);
        PacketDistributor.sendToServer(new MovePayload(Move.SLAM));
    }

    private static void wallKick(LocalPlayer player, Direction wall) {
        lastKickWall = wall;
        kickSlowTicks = Tuning.WALL_KICK_SLOW_TICKS;
        Direction away = wall.getOpposite();
        // Off the wall at a fixed speed; what you had along it comes with you.
        Vec3 m = player.getDeltaMovement();
        double along = Mth.clamp(away.getStepX() != 0 ? m.z : m.x, -Tuning.WALL_KICK_ALONG, Tuning.WALL_KICK_ALONG);
        player.setDeltaMovement(away.getStepX() != 0 ? away.getStepX() * Tuning.WALL_KICK_PUSH : along, Tuning.WALL_KICK_UP,
                away.getStepZ() != 0 ? away.getStepZ() * Tuning.WALL_KICK_PUSH : along);
        AirJumpClient.refill();
        player.hasImpulse = true;
        player.resetFallDistance();
        player.playSound(SoundEvents.STONE_STEP, 0.8f, 1.4f);
        Vec3 at = player.position().add(wall.getStepX() * 0.35, 0.8, wall.getStepZ() * 0.35);
        for (int i = 0; i < 6; i++) {
            player.level().addParticle(KitFx.TEAL_SMALL, at.x, at.y + (i - 3) * 0.12, at.z, 0, 0, 0);
        }
        PacketDistributor.sendToServer(new MovePayload(Move.WALL_KICK));
    }

    private static void leap(LocalPlayer player) {
        leapReadyTick = ticks + ClientCombatState.leapCooldownTicks;
        Vec3 look = player.getLookAngle().multiply(1, 0, 1);
        Vec3 dir = look.lengthSqr() < 1.0e-4 ? Vec3.ZERO : look.normalize();
        player.setDeltaMovement(dir.x * Tuning.LEAP_SPEED, Tuning.LEAP_UP, dir.z * Tuning.LEAP_SPEED);
        player.hasImpulse = true;
        AirJumpClient.leap();
        player.playSound(SoundEvents.ENDER_DRAGON_FLAP, 0.4f, 1.2f);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4.0;
            player.level().addParticle(KitFx.TEAL_SMALL, player.getX() + Math.cos(a) * 0.35, player.getY() + 0.05,
                    player.getZ() + Math.sin(a) * 0.35, 0, 0, 0);
        }
        PacketDistributor.sendToServer(new MovePayload(Move.LEAP));
    }

    private static double heightAboveFloor(LocalPlayer player) {
        Vec3 from = player.position();
        Vec3 to = from.subtract(0, FLOOR_SCAN, 0);
        BlockHitResult hit = player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player));
        return hit.getType() == HitResult.Type.MISS ? FLOOR_SCAN : from.y - SableBridge.toWorld(player.level(), hit.getLocation()).y;
    }

    /** The wall beside the player, preferring the one they face; null if none within reach. */
    @Nullable
    private static Direction touchingWall(LocalPlayer player) {
        AABB box = player.getBoundingBox().deflate(0, 0.1, 0);
        Vec3 look = player.getLookAngle();
        Direction best = null;
        double bestDot = -2;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            AABB probe = box.move(d.getStepX() * Tuning.WALL_REACH, 0, d.getStepZ() * Tuning.WALL_REACH);
            if (player.level().noCollision(player, probe)) continue;
            double dot = look.x * d.getStepX() + look.z * d.getStepZ();
            if (dot > bestDot) {
                bestDot = dot;
                best = d;
            }
        }
        return best;
    }
}
