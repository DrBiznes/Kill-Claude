package com.killclaude.camera.client;

import com.killclaude.client.hud.Crosshair;
import com.killclaude.client.hud.ScreenPoint;
import com.killclaude.physics.SableBridge;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.jetbrains.annotations.Nullable;

/**
 * Aiming from behind (docs/CAMERA.md §3). The crosshair is the middle of the picture, and everything still flies from the player's own eyes. So
 * the camera has angles of its own, which the mouse turns, and the player's look is turned onto whatever the middle of the picture is on: before
 * every tick and every frame. Guns, the Hookshot, a click on a board in the world: all of them go by the player's look and need to know nothing
 * of this.
 *
 * <p>Minecraft and Iron's Arms only draw a crosshair in first person, so for that one layer it is. Seen from the side (§3b) the camera can't
 * turn, and there the crosshair goes to what the eyes look at instead.
 */
final class ShoulderAim {
    private ShoulderAim() {}

    /** As far as anything is aimed at. With nothing there, the look goes to a point this far off. */
    private static final double FAR = 96;
    /** Nothing nearer than this beyond the player counts: the look would turn right round to it. */
    private static final double NEAR = 0.6;
    /** The eyes' line ends this much short of what the crosshair is on before that is shown. */
    private static final double SHORT = 0.4;

    /** Who turns the look to something else than what stops a shot under the crosshair ({@link CameraClient#pull}). */
    static final List<CameraClient.Pull> PULLS = new ArrayList<>();

    /** Bodies the crosshair's line goes through, as if they were not there ({@link CameraClient#through}). */
    static final List<java.util.function.Predicate<java.util.UUID>> THROUGH = new ArrayList<>();

    private static @Nullable CameraType before;
    private static boolean held, told;
    /** The camera's own angles, and the player's as we left them: what they have turned since is the mouse's, or a recoil's. */
    private static float yaw, pitch, leftYaw, leftPitch;
    private static double distance = FAR;
    /** Where the eyes' line ends, if something is in its way that isn't in the camera's. */
    private static @Nullable Vec3 stopped;
    private static long last;

    // ---- The camera's angles and the player's look ----------------------------------------------

    /** Whether the camera has angles of its own just now. */
    static boolean held() {
        return held;
    }

    static float yaw() {
        return yaw;
    }

    static float pitch() {
        return pitch;
    }

    /** Another view has the camera. The player goes on looking at what the crosshair was on. */
    static void release() {
        held = false;
        stopped = null;
    }

    /** The server has turned the player to look somewhere: then that is what the crosshair should be on. */
    static void told() {
        told = true;
    }

    /** Takes whatever has turned the player since last time into the camera's angles. */
    static void follow(LocalPlayer player, Vec3 eye) {
        if (!held || told) {
            // The crosshair onto what the eyes look at.
            Vec3 way = player.getLookAngle(), on = seen(player, eye, way, FAR, false).at;
            yaw = player.getYRot();
            pitch = player.getXRot();
            for (int i = 0; i < 3; i++) {
                Vec3 to = on.subtract(ShoulderView.INSTANCE.spot(eye, yaw, pitch));
                if (to.lengthSqr() < 0.01) break;
                yaw = player.getYRot() + Mth.wrapDegrees(yawOf(to) - player.getYRot());
                pitch = pitchOf(to);
            }
            held = true;
            told = false;
        } else {
            yaw += player.getYRot() - leftYaw;
            pitch = Mth.clamp(pitch + player.getXRot() - leftPitch, -90, 90);
        }
        leftYaw = player.getYRot();
        leftPitch = player.getXRot();
    }

    /** Turns the player's look onto what the middle of the picture is on. */
    static void converge(LocalPlayer player, Vec3 eye, Vec3 camera) {
        Vec3 way = Vec3.directionFromRotation(pitch, yaw);
        // From beside the player on: what stands between the camera and them is not aimed at.
        Seen middle = seen(player, camera.add(way.scale(Math.max(0, eye.subtract(camera).dot(way)) + NEAR)), way, FAR, true);
        Vec3 on = middle.at;
        double nearest = 2, far = middle.at.distanceTo(camera);
        for (CameraClient.Pull pull : PULLS) {
            Vec3 pulled = pull.at(player, camera, way, middle.block, middle.somebody, far);
            if (pulled == null || pulled.distanceToSqr(eye) < 0.25) continue;
            double off = 1 - pulled.subtract(camera).normalize().dot(way);
            if (off >= nearest) continue;
            nearest = off;
            on = pulled;
        }
        Vec3 to = on.subtract(eye);
        float wantYaw = yaw + Mth.wrapDegrees(yawOf(to) - yaw), wantPitch = pitchOf(to);
        // As a turn of the mouse does it: then and now alike, so nothing in between swings.
        player.yRotO += wantYaw - player.getYRot();
        player.xRotO += wantPitch - player.getXRot();
        player.setYRot(wantYaw);
        player.setXRot(wantPitch);
        leftYaw = wantYaw;
        leftPitch = wantPitch;
        distance = to.length();
        Vec3 ends = seen(player, eye, to.normalize(), distance, false).at;
        stopped = ends.distanceTo(eye) < distance - SHORT ? ends : null;
    }

    /** The keys go by the picture, not by a look that is turned a little to one side of it. */
    static void steer(Input input, float playerYaw) {
        double by = Math.toRadians(Mth.wrapDegrees(playerYaw - yaw));
        if (Math.abs(by) < 1e-3) return;
        float ahead = input.forwardImpulse, left = input.leftImpulse;
        float aheadNow = (float) (ahead * Math.cos(by) - left * Math.sin(by));
        input.leftImpulse = (float) (left * Math.cos(by) + ahead * Math.sin(by));
        // A step to the side must not count as one forward, or it could be sprinted.
        input.forwardImpulse = ahead <= 0 ? Math.min(0, aheadNow) : aheadNow;
    }

    /**
     * The first thing on a line: what stops a shot, or somebody.
     *
     * @param things also what can only be clicked and stops no shot, within the player's reach: a button that stands free
     */
    private static Seen seen(LocalPlayer player, Vec3 from, Vec3 way, double far, boolean things) {
        Level level = player.level();
        BlockHitResult stops = SableBridge.clip(level, from, from.add(way.scale(far)), player, ShoulderAim::through);
        Seen end = new Seen(SableBridge.toWorld(level, stops.getLocation()), stops.getType() == HitResult.Type.BLOCK ? stops.getBlockPos() : null, false);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, from, end.at, new AABB(from, end.at).inflate(1), entity -> !entity.isSpectator() && entity.isPickable(), from.distanceToSqr(end.at));
        if (hit != null) end = new Seen(hit.getLocation(), null, true);
        if (!things) return end;
        double reach = Math.min(from.distanceTo(end.at), player.blockInteractionRange() + from.distanceTo(player.getEyePosition()));
        BlockHitResult thing = level.clip(new ClipContext(from, from.add(way.scale(reach)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (thing.getType() != HitResult.Type.BLOCK) return end;
        BlockPos pos = thing.getBlockPos();
        BlockState state = level.getBlockState(pos);
        // Grass and flowers are shot through. What takes a moment to break was put there to be used.
        if (!state.getCollisionShape(level, pos).isEmpty() || state.getDestroySpeed(level, pos) == 0) return end;
        Vec3 at = SableBridge.toWorld(level, thing.getLocation());
        return at.distanceTo(from) < end.at.distanceTo(from) - 0.05 ? new Seen(at, pos, false) : end;
    }

    private static boolean through(java.util.UUID body) {
        for (java.util.function.Predicate<java.util.UUID> one : THROUGH) if (one.test(body)) return true;
        return false;
    }

    /** Where a line ends, and on what: a block, somebody, or nothing. */
    private record Seen(Vec3 at, @Nullable BlockPos block, boolean somebody) {}

    private static float yawOf(Vec3 way) {
        return (float) Math.toDegrees(Math.atan2(-way.x, way.z));
    }

    private static float pitchOf(Vec3 way) {
        return (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance()));
    }

    /** How far off what the crosshair is on is, from the eyes. */
    static double distance() {
        return distance;
    }

    // ---- The crosshair --------------------------------------------------------------------------

    /** Runs last, so that nobody can cancel the layer after we have changed it. */
    static void onLayerPre(RenderGuiLayerEvent.Pre event) {
        if (!event.getName().equals(VanillaGuiLayers.CROSSHAIR) || !CameraClient.shoulder() && !CameraClient.side()) return;
        restore(event);
        Minecraft mc = Minecraft.getInstance();
        float dx = 0, dy = 0;
        if (CameraClient.side()) {
            float[] at = ScreenPoint.of(event.getGuiGraphics(), target(mc.player, event.getPartialTick().getGameTimeDeltaPartialTick(true)));
            if (at == null) return;
            dx = at[0] - event.getGuiGraphics().guiWidth() / 2f;
            dy = at[1] - event.getGuiGraphics().guiHeight() / 2f;
        }
        before = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        event.getGuiGraphics().pose().pushPose();
        event.getGuiGraphics().pose().translate(dx, dy, 0);
    }

    static void onLayerPost(RenderGuiLayerEvent.Post event) {
        if (!event.getName().equals(VanillaGuiLayers.CROSSHAIR)) return;
        boolean drawn = before != null;
        restore(event);
        // Something is in the way of the eyes that the camera sees past: a mark where the shot would end.
        Vec3 ends = stopped;
        Minecraft mc = Minecraft.getInstance();
        if (!drawn || ends == null || !CameraClient.shoulder() || mc.options.hideGui || mc.player == null || mc.player.isSpectator()) return;
        float[] at = ScreenPoint.of(event.getGuiGraphics(), ends);
        if (at != null) Crosshair.stopped(event.getGuiGraphics(), at[0], at[1]);
    }

    /** In case the layer threw. */
    static void onGuiPost(RenderGuiEvent.Post event) {
        if (before == null) return;
        event.getGuiGraphics().pose().popPose();
        reset();
    }

    private static void restore(RenderGuiLayerEvent event) {
        if (before == null) return;
        event.getGuiGraphics().pose().popPose();
        reset();
    }

    static void reset() {
        if (before == null) return;
        Minecraft.getInstance().options.setCameraType(before);
        before = null;
    }

    /** Seen from the side: what the eyes look at. */
    private static Vec3 target(LocalPlayer player, float partialTick) {
        Vec3 eye = player.getEyePosition(partialTick), way = player.getViewVector(partialTick);
        double wants = Math.max(1, seen(player, eye, way, 64, false).at.distanceTo(eye));
        // Glides over an edge instead of jumping. By how close things are: near ones move it most.
        long now = System.nanoTime();
        double t = 1 - Math.exp(-Mth.clamp((now - last) / 1e9, 0, 0.1) * 22);
        last = now;
        distance = 1 / Mth.lerp(t, 1 / distance, 1 / wants);
        return eye.add(way.scale(distance));
    }
}
