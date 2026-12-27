package com.killclaude.combat.weapon.client;

import com.killclaude.client.ClientCombatState;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTuning;
import com.killclaude.net.AirJumpPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Predicted double jump (CONTRACT design call 10). Works in any combat zone whatever is held. The
 * client moves itself at once and tells the server, which validates the count and fires ON_JUMP.
 */
final class AirJumpClient {
    private AirJumpClient() {}

    private static boolean jumpWasDown;
    /** On the ground when this tick began: a press this tick was the ordinary ground jump. */
    private static boolean groundedAtTickStart;

    static void reset() {
        jumpWasDown = false;
        groundedAtTickStart = false;
    }

    /** Rising slash refund. */
    static void refill() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && CombatZones.isCombatZone(player)) ClientCombatState.airJumpsLeft = ClientCombatState.airJumpsMax;
    }

    static void preTick() {
        LocalPlayer player = Minecraft.getInstance().player;
        groundedAtTickStart = player != null && player.onGround();
    }

    /** @param pressTaken a movement upgrade (Wall Kick) already used this tick's jump press */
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
            return;
        }
        if (player.onGround()) {
            ClientCombatState.airJumpsLeft = ClientCombatState.airJumpsMax;
            return;
        }
        // Holding space never fires it: only a new press, and not the press that left the ground.
        if (!freshPress || pressTaken || usedByRope || groundedAtTickStart || ClientCombatState.airJumpsLeft <= 0) return;
        if (!player.isAlive() || player.isSpectator() || player.getAbilities().flying || player.isFallFlying()
                || player.isPassenger() || player.isInWater() || player.isInLava() || player.onClimbable()) return;

        jump(player);
    }

    private static void jump(LocalPlayer player) {
        double up = KitTuning.AIR_JUMP_BASE * KitTuning.AIR_JUMP_SCALE + player.getJumpBoostPower();

        // Same rotation vanilla applies to movement input: x is left, z is forward.
        double left = player.input.leftImpulse;
        double forward = player.input.forwardImpulse;
        double length = Math.sqrt(left * left + forward * forward);
        double pushX = 0;
        double pushZ = 0;
        if (length > 1.0e-3) {
            double scale = KitTuning.AIR_JUMP_PUSH / Math.max(1.0, length);
            float yaw = player.getYRot() * Mth.DEG_TO_RAD;
            double sin = Mth.sin(yaw);
            double cos = Mth.cos(yaw);
            pushX = (left * cos - forward * sin) * scale;
            pushZ = (forward * cos + left * sin) * scale;
        }

        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x + pushX, up, motion.z + pushZ);
        player.hasImpulse = true;
        player.resetFallDistance();

        player.playSound(SoundEvents.ENDER_DRAGON_FLAP, 0.35f, 1.7f);
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4.0;
            player.level().addParticle(KitFx.TEAL_SMALL, player.getX() + Math.cos(angle) * 0.35, player.getY() + 0.05,
                    player.getZ() + Math.sin(angle) * 0.35, 0, 0, 0);
        }

        ClientCombatState.airJumpsLeft--;
        PacketDistributor.sendToServer(AirJumpPayload.INSTANCE);
    }
}
