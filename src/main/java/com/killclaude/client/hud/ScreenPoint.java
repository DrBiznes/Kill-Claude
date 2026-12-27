package com.killclaude.client.hud;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/** Where things in the world are on the screen, for HUD marks that sit on them. */
public final class ScreenPoint {
    private ScreenPoint() {}

    private static final Matrix4f VIEW = new Matrix4f();
    private static Vec3 camera = Vec3.ZERO;

    static void capture(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        VIEW.set(event.getProjectionMatrix()).mul(event.getModelViewMatrix());
        camera = event.getCamera().getPosition();
    }

    /** In gui pixels, or null behind the camera or off screen. */
    public static float @Nullable [] of(GuiGraphics g, Vec3 world) {
        Vector4f p = new Vector4f((float) (world.x - camera.x), (float) (world.y - camera.y), (float) (world.z - camera.z), 1).mul(VIEW);
        if (p.w <= 0.05f || Math.abs(p.x) > p.w || Math.abs(p.y) > p.w) return null;
        return new float[] {(p.x / p.w * 0.5f + 0.5f) * g.guiWidth(), (0.5f - p.y / p.w * 0.5f) * g.guiHeight()};
    }
}
