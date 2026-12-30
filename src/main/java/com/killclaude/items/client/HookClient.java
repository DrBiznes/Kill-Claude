package com.killclaude.items.client;

import com.killclaude.client.ClientCombatState;
import com.killclaude.combat.CombatZones;
import com.killclaude.items.tool.HookAim;
import com.killclaude.items.tool.HookEntity;
import com.killclaude.items.tool.HookMotion;
import com.killclaude.items.tool.HookshotItem;
import com.killclaude.net.AirJumpPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Moves the local player along the rope. The server owns the hook; this reels toward wherever the
 * hook entity is, which keeps up with moving platforms. Letting go of RMB, jumping or sneaking ends
 * it at once here, and the server hears of it through the normal inputs. Client thread only.
 */
final class HookClient {
    private HookClient() {}

    private static final int SCAN_EVERY = 10;
    /** Anchors this far out are shown as too far, so you know to walk closer. */
    private static final double SEEN_RANGE = 40;
    private static final double FAR_CONE = 5;
    /** How much the view widens at full speed. */
    private static final float FOV_KICK = 0.14f;
    private static final double CLICK_EVERY = 1.6;

    private static int releasedHook = -1;
    private static boolean jumpWasDown;
    private static boolean sneakWasDown;
    /** Last real speed on this rope, and how many ticks ago the player came to rest at the grip. */
    private static Vec3 carried = Vec3.ZERO;
    private static int hanging;
    private static int glide;
    private static boolean pulling;
    /** The anchor just let go of, while the block is still in the way, and the upward speed waiting until it is not. */
    private static @Nullable Vec3 passing;
    private static double owed;
    private static double sinceClick;
    private static float rush, rushOld;

    /** What the hook would take now, for the crosshair. */
    static @Nullable HookAim.Target aimed;
    /** An anchor under the crosshair but out of range. */
    static @Nullable BlockPos tooFar;
    /** Every other anchor that could be hooked from here. */
    static List<BlockPos> others = List.of();
    private static List<BlockPos> anchors = List.of();
    private static int scanIn;

    static void reset() {
        releasedHook = -1;
        jumpWasDown = false;
        sneakWasDown = false;
        carried = Vec3.ZERO;
        hanging = glide = 0;
        passing = null;
        rush = rushOld = 0;
        clearAim();
    }

    private static void clearAim() {
        aimed = null;
        tooFar = null;
        others = List.of();
        anchors = List.of();
        scanIn = 0;
    }

    /** Seen from behind: where the look should go so that the hook takes what is nearest the crosshair ({@link HookAim#lookFor}). */
    static @Nullable Vec3 lookFor(LocalPlayer player, Vec3 camera, Vec3 way, @Nullable BlockPos on, boolean somebody, double far) {
        return holding(player) ? HookAim.lookFor(player, anchors, camera, way, on, somebody) : null;
    }

    static boolean holding(@Nullable LocalPlayer player) {
        return player != null && player.isAlive() && !player.isSpectator() && CombatZones.isCombatZone(player)
                && player.getMainHandItem().getItem() instanceof HookshotItem;
    }

    private static @Nullable HookEntity hookOf(LivingEntity owner) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof HookEntity hook && !hook.isRemoved() && hook.ownerPlayer() == owner) return hook;
        }
        return null;
    }

    /** For the item model: the hook is out, so the launcher is empty. */
    static float fired(ItemStack stack, @Nullable LivingEntity holder) {
        return holder != null && holder.getMainHandItem() == stack && hookOf(holder) != null ? 1 : 0;
    }

    /** This client let go; the server's word is still on its way. */
    static boolean letGo(HookEntity hook) {
        return hook.getId() == releasedHook;
    }

    /** Before the player moves this tick. */
    static void preTick() {
        pulling = false;
        move();
        ClientCombatState.roped = pulling || glide > 0;
    }

    private static void move() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (mc.isPaused() || player == null) return;
        boolean jump = player.input.jumping;
        boolean sneak = player.input.shiftKeyDown;
        boolean freshJump = jump && !jumpWasDown;
        boolean freshSneak = sneak && !sneakWasDown;
        jumpWasDown = jump;
        sneakWasDown = sneak;

        Vec3 wish = HookMotion.wish(player.getYRot(), player.input.leftImpulse, player.input.forwardImpulse);
        HookEntity hook = holding(player) ? hookOf(player) : null;
        boolean roped = hook != null && hook.mode() == HookEntity.Mode.REEL_PLAYER && hook.getId() != releasedHook;
        rushOld = rush;
        double speed = roped || glide > 0 ? player.getDeltaMovement().length() : 0;
        rush += ((float) Mth.clamp((speed - 0.4) / (HookMotion.REEL_MAX - 0.4), 0, 1) - rush) * 0.35f;
        if (!roped) {
            hanging = 0;
            carried = Vec3.ZERO;
            pass(player);
            glide(player, wish);
            return;
        }

        glide = 0;
        passing = null;
        boolean button = mc.options.keyUse.isDown() && mc.screen == null;
        if (freshJump || freshSneak || !button) {
            releasedHook = hook.getId();
            // Sneaking off is the way to just stop and drop (or Slam).
            if (freshSneak) return;
            player.setDeltaMovement(HookMotion.release(hanging <= HookMotion.LATE_RELEASE_TICKS ? carried : player.getDeltaMovement(), wish, freshJump));
            glide = HookMotion.GLIDE_TICKS;
            passing = hook.onAnchor() ? hook.position() : null;
            owed = 0;
            pass(player);
            if (freshJump) {
                ClientCombatState.jumpTaken = true;
                PacketDistributor.sendToServer(AirJumpPayload.INSTANCE);
                player.playSound(SoundEvents.CHAIN_BREAK, 0.5f, 1.5f);
            }
            return;
        }
        pulling = true;
        HookMotion.reel(player, hook.position(), hook.onAnchor(), wish);
        Vec3 now = player.getDeltaMovement();
        // The last tick before the grip is cut short; the speed worth keeping is the one before it.
        if (now.length() > 0 && now.length() >= carried.length() * 0.75) {
            carried = now;
            hanging = 0;
        } else {
            hanging++;
        }
        sinceClick += now.length();
        if (sinceClick >= CLICK_EVERY) {
            sinceClick = 0;
            player.playSound(SoundEvents.CHAIN_STEP, 0.35f, 0.9f + 0.6f * rush);
        }
        ClientCombatState.airJumpsLeft = ClientCombatState.airJumpsMax;
    }

    /** Slips under the anchor just let go of, then gives back the height held off meanwhile. */
    private static void pass(LocalPlayer player) {
        if (passing == null) return;
        Vec3 v = player.getDeltaMovement();
        double most = HookMotion.under(player, passing, v);
        if (glide <= 0 || player.onGround()) {
            passing = null;
        } else if (Double.isInfinite(most)) {
            passing = null;
            player.setDeltaMovement(v.x, Math.max(v.y, owed), v.z);
        } else if (v.y > most) {
            owed = Math.max(owed, v.y);
            player.setDeltaMovement(v.x, most, v.z);
        } else {
            owed = Math.max(0, owed - player.getGravity());
        }
    }

    /** Off the rope, keys held the way you fly keep the speed up, and keys held against it brake. */
    private static void glide(LocalPlayer player, Vec3 wish) {
        if (glide <= 0) return;
        glide--;
        if (player.onGround() || player.isInWater() || player.getAbilities().flying) {
            glide = 0;
            return;
        }
        Vec3 v = player.getDeltaMovement();
        // Grazing something ends the boost, not the brake: that is when you most want to stop.
        double with = v.x * wish.x + v.z * wish.z;
        if (with < 0) {
            player.setDeltaMovement(v.x * HookMotion.BRAKE, v.y, v.z * HookMotion.BRAKE);
        } else if (with > 0 && !player.horizontalCollision && v.horizontalDistance() < HookMotion.RELEASE_MAX_SIDE) {
            player.setDeltaMovement(v.x * HookMotion.GLIDE, v.y, v.z * HookMotion.GLIDE);
        }
    }

    static void fov(ComputeFovModifierEvent event) {
        if (rush <= 0.01f) return;
        float effect = Minecraft.getInstance().options.fovEffectScale().get().floatValue();
        event.setNewFovModifier(event.getNewFovModifier() * (1 + FOV_KICK * rush * effect));
    }

    static void updateAim() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!holding(player)) {
            clearAim();
            return;
        }
        Vec3 eye = player.getEyePosition();
        if (--scanIn <= 0) {
            scanIn = SCAN_EVERY;
            anchors = HookAim.anchorsNear(player.level(), eye, SEEN_RANGE + 4);
        }
        aimed = HookAim.find(player, anchors);
        // No mark on what already holds you: it is for the next shot.
        HookEntity hook = hookOf(player);
        BlockPos held = null;
        if (hook != null && hook.mode() == HookEntity.Mode.REEL_PLAYER && aimed != null && aimed.point(player.level()).distanceTo(hook.position()) < 1) {
            held = aimed.pos();
            aimed = null;
        }
        tooFar = null;
        double nearest = FAR_CONE;
        List<BlockPos> inReach = new ArrayList<>();
        for (BlockPos pos : anchors) {
            if (HookAim.see(player, eye, pos, HookMotion.RANGE) != null) {
                if (!pos.equals(held) && (aimed == null || !aimed.pos().equals(pos))) inReach.add(pos);
            } else if (aimed == null && held == null) {
                double angle = HookAim.angle(eye, player.getLookAngle(), HookAim.centre(player.level(), pos));
                if (angle < nearest && HookAim.see(player, eye, pos, SEEN_RANGE) != null) {
                    nearest = angle;
                    tooFar = pos;
                }
            }
        }
        others = inReach;
    }
}
