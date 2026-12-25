package com.killclaude.items.client;

import com.killclaude.client.ClientCombatState;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.tool.HookEntity;
import com.killclaude.items.tool.HookMotion;
import com.killclaude.items.tool.HookshotItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Moves the local player along the rope. The server owns the hook; this reels toward wherever the
 * hook entity is, which keeps up with moving platforms. Letting go of RMB, jumping or sneaking ends
 * it at once here, and the server hears of it through the normal inputs. Client thread only.
 */
final class HookClient {
    private HookClient() {}

    private static int releasedHook = -1;
    private static boolean jumpWasDown;
    private static boolean sneakWasDown;
    /** The crosshair is on something the hook would hold, within range. */
    static boolean aimed;

    static void reset() {
        releasedHook = -1;
        jumpWasDown = false;
        sneakWasDown = false;
        aimed = false;
    }

    private static boolean holding(@Nullable LocalPlayer player) {
        return player != null && player.isAlive() && !player.isSpectator() && CombatZones.isCombatZone(player)
                && player.getMainHandItem().getItem() instanceof HookshotItem;
    }

    private static @Nullable HookEntity ownHook(LocalPlayer player) {
        for (Entity entity : player.clientLevel.entitiesForRendering()) {
            if (entity instanceof HookEntity hook && hook.ownerPlayer() == player) return hook;
        }
        return null;
    }

    /** Before the player moves this tick. */
    static void preTick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (mc.isPaused() || player == null) return;
        boolean jump = player.input.jumping;
        boolean sneak = player.input.shiftKeyDown;
        boolean freshJump = jump && !jumpWasDown;
        boolean freshSneak = sneak && !sneakWasDown;
        jumpWasDown = jump;
        sneakWasDown = sneak;
        if (!holding(player)) return;
        HookEntity hook = ownHook(player);
        if (hook == null || hook.mode() != HookEntity.Mode.REEL_PLAYER || hook.getId() == releasedHook) return;

        if (freshJump || freshSneak) {
            // The air jump (or a Slam) has already set the new velocity.
            releasedHook = hook.getId();
            return;
        }
        if (!mc.options.keyUse.isDown() || mc.screen != null) {
            releasedHook = hook.getId();
            player.setDeltaMovement(player.getDeltaMovement().scale(HookMotion.RELEASE_KEEP));
            return;
        }
        HookMotion.reel(player, hook.position());
        ClientCombatState.airJumpsLeft = ClientCombatState.airJumpsMax;
    }

    static void updateAim() {
        LocalPlayer player = Minecraft.getInstance().player;
        aimed = holding(player) && aimedAt(player);
    }

    private static boolean aimedAt(LocalPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(HookMotion.RANGE));
        BlockHitResult block = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        boolean solid = block.getType() != HitResult.Type.MISS;
        if (solid) end = com.killclaude.physics.SableBridge.toWorld(player.level(), block.getLocation());
        if (ProjectileUtil.getEntityHitResult(player.level(), player, eye, end, player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1),
                e -> KitTargeting.isValidTarget(player, e), 0.3f) != null) return true;
        // A block on a physics body sits at far-away plot coordinates; everything on a body can be hooked.
        return solid && (player.level().getBlockState(block.getBlockPos()).is(HookshotItem.ANCHORS)
                || block.getLocation().distanceToSqr(eye) > HookMotion.RANGE * HookMotion.RANGE * 4);
    }
}
