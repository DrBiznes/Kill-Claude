package com.killclaude.combat.weapon.client;

import com.killclaude.client.ClientCombatState;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.Momentum;
import com.killclaude.combat.Move;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTuning;
import com.killclaude.items.Passive;
import com.killclaude.items.tool.HookMotion;
import com.killclaude.net.AirJumpPayload;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.ProcPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Predicted double jump (CONTRACT design call 10) and the momentum it carries ({@link Momentum}).
 * Works in any combat zone whatever is held. The client moves itself at once and tells the server,
 * which validates the count and fires ON_JUMP.
 */
final class AirJumpClient {
    private AirJumpClient() {}

    /** How much the view widens at the double jump's top speed. The Hookshot has its own. */
    private static final float FOV_KICK = 0.08f;

    private static boolean jumpWasDown;
    /** On the ground when this tick began: a press this tick was the ordinary ground jump. */
    private static boolean groundedAtTickStart;
    /** Ticks left in which speed is carried through the air. */
    private static int carry;
    /** Of those, the ticks in which a Leap's higher speed is held too. */
    private static int leaping;
    private static double landingSpeed;
    private static int sinceLanding;
    /** The flat velocity this tick's jump from the ground should leave with, once ground friction has had its turn. */
    private static Vec3 hop;
    /** A press just above the ground, waiting for it. */
    private static int buffered;
    private static float rush;
    /** Ticks since the player was in water, 0 while in it, and since the last jump off its surface. */
    private static int sinceWater = 100, sinceHop = 100;

    static void reset() {
        jumpWasDown = false;
        groundedAtTickStart = false;
        carry = leaping = 0;
        landingSpeed = 0;
        sinceLanding = 0;
        hop = null;
        buffered = 0;
        rush = 0;
    }

    /** A Leap has just set off. */
    static void leap() {
        hop = null;
        carry = leaping = Move.Tuning.LEAP_GLIDE_TICKS;
    }

    /** Rising slash and Wall Kick refund. */
    static void refill() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && CombatZones.isCombatZone(player)) ClientCombatState.airJumpsLeft = ClientCombatState.airJumpsMax;
    }

    private static boolean blocked(LocalPlayer player) {
        return !player.isAlive() || player.isSpectator() || player.getAbilities().flying || player.isFallFlying()
                || player.isPassenger() || player.isInWater() || player.isInLava() || player.onClimbable();
    }

    private static Vec3 wish(LocalPlayer player) {
        return HookMotion.wish(player.getYRot(), player.input.leftImpulse, player.input.forwardImpulse);
    }

    private static void setFlat(LocalPlayer player, Vec3 flat) {
        player.setDeltaMovement(flat.x, player.getDeltaMovement().y, flat.z);
    }

    static void preTick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        groundedAtTickStart = player != null && player.onGround();
        if (player == null || mc.isPaused()) return;
        sinceLanding++;
        hop = null;
        double speed = player.getDeltaMovement().horizontalDistance();
        double cap = Momentum.cap(ClientCombatState.tailCalls);
        boolean fast = carry > 0 && !ClientCombatState.roped;
        rush += ((fast ? (float) Mth.clamp((speed - Momentum.HOP_MIN) / (Momentum.TAIL_CAP - Momentum.HOP_MIN), 0, 1) : 0) - rush) * 0.3f;
        if (carry <= 0) return;
        carry--;
        boolean leap = leaping > 0;
        if (leap) leaping--;
        if (player.onGround() || player.horizontalCollision || blocked(player)) {
            // On the ground it waits for the next jump, which starts it again.
            carry = leaping = 0;
        } else if (!ClientCombatState.roped && !player.input.shiftKeyDown) {
            setFlat(player, Momentum.carry(player.getDeltaMovement(), wish(player),
                    leap ? Move.Tuning.LEAP_SPEED : cap, leap ? Move.Tuning.LEAP_GLIDE : Momentum.GLIDE));
        }
    }

    /** Holds the jump key down for a press that came a moment before the ground did. */
    static void onInput(MovementInputUpdateEvent event) {
        if (buffered > 0 && event.getEntity() == Minecraft.getInstance().player) event.getInput().jumping = true;
    }

    /** Leaving the ground: soon after a fast landing, the speed comes along. */
    static void onGroundJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() != Minecraft.getInstance().player) return;
        LocalPlayer player = (LocalPlayer) event.getEntity();
        buffered = 0;
        if (!CombatZones.isCombatZone(player) || blocked(player)) return;
        Vec3 now = Momentum.flat(player.getDeltaMovement()), wish = wish(player);
        double kept = Momentum.hop(landingSpeed, sinceLanding, now, wish, ClientCombatState.tailCalls), keep = Math.max(kept, MoveClient.slamDash(now, wish));
        if (keep <= 0) return;
        // The server never hears of this one, so the player's own client tells the HUD.
        if (kept > 0) KcNetwork.onProc.accept(new ProcPayload(Passive.TAIL_CALL.ordinal()));
        Vec3 way = wish.normalize();
        hop = way.scale(keep);
        // This tick still walks: leave room for the step it adds.
        setFlat(player, way.scale(Math.max(now.length(), keep - Momentum.GROUND_STEP)));
    }

    /** @param pressTaken a movement upgrade (Wall Kick, Leap) already used this tick's jump press */
    static void postTick(boolean pressTaken) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            reset();
            return;
        }
        // input.jumping is the jump key as the player's movement saw it this tick (false under a screen).
        boolean jumpDown = player.input != null && player.input.jumping;
        boolean freshPress = jumpDown && !jumpWasDown;
        jumpWasDown = jumpDown;
        boolean usedByRope = ClientCombatState.jumpTaken;
        ClientCombatState.jumpTaken = false;

        if (!CombatZones.isCombatZone(player)) {
            ClientCombatState.airJumpsLeft = 0;
            carry = leaping = buffered = 0;
            return;
        }
        // Water is as good as ground: it gives the double jump back, and a press at its surface jumps off it.
        boolean wet = player.isInWater();
        sinceWater = wet ? 0 : Math.min(100, sinceWater + 1);
        sinceHop = Math.min(100, sinceHop + 1);
        if (wet) ClientCombatState.airJumpsLeft = ClientCombatState.airJumpsMax;
        double depth = player.getFluidHeight(FluidTags.WATER);
        // Standing in a puddle, the ordinary jump works.
        boolean puddle = groundedAtTickStart && depth <= player.getFluidJumpThreshold();
        if (freshPress && !pressTaken && !usedByRope && !puddle && !player.getAbilities().flying && !player.isSpectator() && !player.isPassenger() && !player.onClimbable()
                && (wet || !player.onGround()) && Momentum.offWater(sinceWater, deep(player), player.getDeltaMovement().y, sinceHop)) {
            offWater(player, depth);
            return;
        }
        if (player.onGround()) {
            ClientCombatState.airJumpsLeft = ClientCombatState.airJumpsMax;
            if (!groundedAtTickStart) {
                landingSpeed = player.getDeltaMovement().horizontalDistance();
                sinceLanding = 0;
            } else if (buffered > 0) {
                buffered--;
            }
            return;
        }
        if (hop != null && !pressTaken && !player.horizontalCollision) {
            if (hop.length() > player.getDeltaMovement().horizontalDistance()) setFlat(player, hop);
            carry = Momentum.CARRY_TICKS;
            player.playSound(SoundEvents.ENDER_DRAGON_FLAP, 0.2f, 1.9f);
            puff(player, 4);
        }
        if (blocked(player) || pressTaken || usedByRope) {
            buffered = 0;
            return;
        }
        if (buffered > 0) {
            // The ground was not where it seemed: the press becomes the double jump after all.
            if (--buffered == 0 && ClientCombatState.airJumpsLeft > 0) jump(player);
            return;
        }
        // Holding space never fires it: only a new press, and not the press that left the ground.
        if (!freshPress || groundedAtTickStart) return;
        boolean left = ClientCombatState.airJumpsLeft > 0;
        int soon = left ? Momentum.BUFFER_TICKS : Momentum.BUFFER_TICKS_SPENT;
        if (landsWithin(player, soon)) buffered = soon + 1;
        else if (left) jump(player);
    }

    private static boolean landsWithin(LocalPlayer player, int ticks) {
        Vec3 v = player.getDeltaMovement();
        if (v.y >= 0) return false;
        AABB box = player.getBoundingBox();
        double dy = 0, vy = v.y;
        for (int i = 1; i <= ticks; i++) {
            dy += vy;
            vy = (vy - player.getGravity()) * 0.98;
            // Free where the feet are now and not at the lower height: a floor, not a wall.
            if (!player.level().noCollision(player, box.move(v.x * i, 0, v.z * i))) return false;
            if (!player.level().noCollision(player, box.move(v.x * i, 0, v.z * i).expandTowards(0, dy, 0))) return true;
        }
        return false;
    }

    private static boolean deep(LocalPlayer player) {
        return player.isUnderWater() && player.level().getFluidState(net.minecraft.core.BlockPos.containing(player.getX(), player.getEyeY() + 0.5, player.getZ())).is(FluidTags.WATER);
    }

    private static void offWater(LocalPlayer player, double depth) {
        sinceHop = 0;
        buffered = 0;
        Vec3 wish = wish(player), flat = Momentum.flat(player.getDeltaMovement());
        if (wish.length() > 1.0e-3) flat = wish.normalize().scale(Math.max(flat.length(), Momentum.SURFACE_SPEED));
        player.setDeltaMovement(flat.x, Momentum.offWaterUp(depth) + player.getJumpBoostPower(), flat.z);
        player.hasImpulse = true;
        player.playSound(SoundEvents.PLAYER_SPLASH, 0.25f, 1.6f);
    }

    private static void jump(LocalPlayer player) {
        double up = KitTuning.AIR_JUMP_BASE * KitTuning.AIR_JUMP_SCALE + player.getJumpBoostPower();
        Vec3 flat = Momentum.airJump(player.getDeltaMovement(), wish(player), ClientCombatState.tailCalls);
        player.setDeltaMovement(flat.x, up, flat.z);
        player.hasImpulse = true;
        player.resetFallDistance();
        carry = Momentum.CARRY_TICKS;

        // The faster you go, the higher it sounds.
        float pitch = 1.5f + 0.4f * (float) Math.min(1, flat.length() / Momentum.TAIL_CAP);
        player.playSound(SoundEvents.ENDER_DRAGON_FLAP, 0.35f, pitch);
        puff(player, 8);

        ClientCombatState.airJumpsLeft--;
        PacketDistributor.sendToServer(AirJumpPayload.INSTANCE);
    }

    private static void puff(LocalPlayer player, int count) {
        for (int i = 0; i < count; i++) {
            double angle = i * 2 * Math.PI / count;
            player.level().addParticle(KitFx.TEAL_SMALL, player.getX() + Math.cos(angle) * 0.35, player.getY() + 0.05,
                    player.getZ() + Math.sin(angle) * 0.35, 0, 0, 0);
        }
    }

    static void fov(ComputeFovModifierEvent event) {
        if (rush <= 0.01f || event.getPlayer() != Minecraft.getInstance().player) return;
        float effect = Minecraft.getInstance().options.fovEffectScale().get().floatValue();
        event.setNewFovModifier(event.getNewFovModifier() * (1 + FOV_KICK * rush * effect));
    }
}
