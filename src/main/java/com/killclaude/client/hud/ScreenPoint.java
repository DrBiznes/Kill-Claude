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
    private static final Matrix4f BACK = new Matrix4f();
    private static Vec3 camera = Vec3.ZERO;
    private static boolean seen;

    static void capture(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        VIEW.set(event.getProjectionMatrix()).mul(event.getModelViewMatrix());
        camera = event.getCamera().getPosition();
        VIEW.invert(BACK);
        seen = true;
    }

    /** Where a place in the world is in the picture last drawn: 0 to 1 from its left and from its top. Null behind the camera. */
    public static double @Nullable [] fraction(Vec3 world) {
        if (!seen) return null;
        Vector4f p = new Vector4f((float) (world.x - camera.x), (float) (world.y - camera.y), (float) (world.z - camera.z), 1).mul(VIEW);
        if (p.w <= 0.05f) return null;
        return new double[] {p.x / p.w * 0.5 + 0.5, 0.5 - p.y / p.w * 0.5};
    }

    /**
     * The line into the world behind a point of the picture last drawn: where the camera was, and the way. The other way round from
     * {@link #fraction}.
     *
     * @param u,v 0 to 1 from the picture's left and from its top
     */
    public static Vec3 @Nullable [] line(double u, double v) {
        if (!seen) return null;
        float x = (float) (u * 2 - 1), y = (float) (1 - v * 2);
        Vector4f near = new Vector4f(x, y, -1, 1).mul(BACK), far = new Vector4f(x, y, 1, 1).mul(BACK);
        if (Math.abs(near.w) < 1e-9f || Math.abs(far.w) < 1e-9f) return null;
        Vec3 way = new Vec3(far.x / far.w - near.x / near.w, far.y / far.w - near.y / near.w, far.z / far.w - near.z / near.w);
        return way.lengthSqr() < 1e-12 ? null : new Vec3[] {camera, way.normalize()};
    }

    /** In gui pixels, or null behind the camera or off screen. */
    public static float @Nullable [] of(GuiGraphics g, Vec3 world) {
        Vector4f p = new Vector4f((float) (world.x - camera.x), (float) (world.y - camera.y), (float) (world.z - camera.z), 1).mul(VIEW);
        if (p.w <= 0.05f || Math.abs(p.x) > p.w || Math.abs(p.y) > p.w) return null;
        return new float[] {(p.x / p.w * 0.5f + 0.5f) * g.guiWidth(), (0.5f - p.y / p.w * 0.5f) * g.guiHeight()};
    }
}
