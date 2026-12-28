package com.killclaude.camera.client;

import com.killclaude.client.hud.ScreenPoint;
import com.killclaude.physics.SableBridge;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.jetbrains.annotations.Nullable;

/**
 * The crosshair of the view over the shoulder. Everything still flies from the player's own eyes, so the middle of the screen would lie: the
 * crosshair goes to what those eyes look at. Minecraft and Iron's Arms only draw one in first person, so for that one layer it is.
 */
final class ShoulderAim {
    private ShoulderAim() {}

    private static final double FAR = 64;

    private static @Nullable CameraType before;
    private static double distance = FAR;
    private static long last;

    /** Runs last, so that nobody can cancel the layer after we have moved it. */
    static void onLayerPre(RenderGuiLayerEvent.Pre event) {
        if (!event.getName().equals(VanillaGuiLayers.CROSSHAIR) || !CameraClient.shoulder() && !CameraClient.side()) return;
        restore(event);
        Minecraft mc = Minecraft.getInstance();
        float[] at = ScreenPoint.of(event.getGuiGraphics(), target(mc.player, event.getPartialTick().getGameTimeDeltaPartialTick(true)));
        if (at == null) return;
        before = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        event.getGuiGraphics().pose().pushPose();
        event.getGuiGraphics().pose().translate(at[0] - event.getGuiGraphics().guiWidth() / 2f, at[1] - event.getGuiGraphics().guiHeight() / 2f, 0);
    }

    static void onLayerPost(RenderGuiLayerEvent.Post event) {
        if (event.getName().equals(VanillaGuiLayers.CROSSHAIR)) restore(event);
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

    static double distance() {
        return distance;
    }

    private static Vec3 target(LocalPlayer player, float partialTick) {
        Vec3 eye = player.getEyePosition(partialTick), way = player.getViewVector(partialTick), end = eye.add(way.scale(FAR));
        end = SableBridge.toWorld(player.level(), player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation());
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, end, player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1),
                entity -> !entity.isSpectator() && entity.isPickable(), eye.distanceToSqr(end));
        double wants = Math.max(1, (hit == null ? end : hit.getLocation()).distanceTo(eye));
        // Glides over an edge instead of jumping. By how close things are: near ones move it most.
        long now = System.nanoTime();
        double t = 1 - Math.exp(-Mth.clamp((now - last) / 1e9, 0, 0.1) * 22);
        last = now;
        distance = 1 / Mth.lerp(t, 1 / distance, 1 / wants);
        return eye.add(way.scale(distance));
    }
}
