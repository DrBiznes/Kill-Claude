package com.killclaude.world.hub.study.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.Vec3;

/** What the hub's holograms are drawn with, in the study and the storage hall: lit boxes and text on an upright sheet that turns to face whoever looks. One block is one unit. */
public final class Holo {
    /** Light: adds to what is behind it, hides nothing. */
    private static final RenderType LIGHT = type("light", RenderStateShard.LIGHTNING_TRANSPARENCY, false);
    /** Covers what is behind it, so that text and bars can be read before a bright wall. */
    private static final RenderType SHEET = type("sheet", RenderStateShard.TRANSLUCENT_TRANSPARENCY, false);
    private static final RenderType SOLID = type("solid", RenderStateShard.TRANSLUCENT_TRANSPARENCY, true);

    private static RenderType type(String name, RenderStateShard.TransparencyStateShard blend, boolean depth) {
        return RenderType.create("killclaude_holo_" + name, DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
                RenderType.CompositeState.builder()
                        .setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
                        .setTransparencyState(blend)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setWriteMaskState(depth ? RenderStateShard.COLOR_DEPTH_WRITE : RenderStateShard.COLOR_WRITE)
                        .createCompositeState(false));
    }

    public final PoseStack pose;
    private final MultiBufferSource.BufferSource buffers;
    private final Vec3 camera;
    private final Font font = Minecraft.getInstance().font;

    public Holo(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera) {
        this.pose = pose;
        this.buffers = buffers;
        this.camera = camera;
    }

    /** Opens a space of its own at {@code at}, x to the viewer's right and z towards them. Close it with {@link #end}. */
    public void facing(Vec3 at) {
        pose.pushPose();
        pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
        pose.mulPose(Axis.YP.rotation(turn(at)));
    }

    /** The same without turning. */
    public void still(Vec3 at) {
        pose.pushPose();
        pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
    }

    public void end() {
        pose.popPose();
    }

    private float turn(Vec3 at) {
        return (float) Math.atan2(camera.x - at.x, camera.z - at.z);
    }

    /** Where a look meets the sheet that faces it from {@code at}, as x and y on it, or null. */
    double[] pointed(Vec3 at, Vec3 look) {
        double a = turn(at), dist = Math.hypot(camera.x - at.x, camera.z - at.z);
        double toward = look.x * Math.sin(a) + look.z * Math.cos(a), side = look.x * Math.cos(a) - look.z * Math.sin(a);
        if (toward > -0.05) return null;
        double t = -dist / toward;
        return new double[] {side * t, camera.y - at.y + look.y * t};
    }

    public void light(double x0, double y0, double z0, double x1, double y1, double z1, int argb) {
        box(LIGHT, x0, y0, z0, x1, y1, z1, argb, false);
    }

    /** With sides a little darker than the front, so that it reads as a body. */
    public void solid(double x0, double y0, double z0, double x1, double y1, double z1, int argb) {
        box(SOLID, x0, y0, z0, x1, y1, z1, argb, true);
    }

    public void sheet(double x0, double y0, double x1, double y1, double z, int argb) {
        VertexConsumer to = buffers.getBuffer(SHEET);
        quad(to, x0, y0, z, x1, y0, z, x1, y1, z, x0, y1, z, argb);
    }

    /** A dark sheet with a thin edge, as every box of our HUD. */
    public void panel(double x0, double y0, double x1, double y1, double z, int edge) {
        double e = 0.018;
        sheet(x0, y0, x1, y1, z, 0xB41F1E1D);
        sheet(x0, y0, x1, y0 + e, z + 0.002, edge);
        sheet(x0, y1 - e, x1, y1, z + 0.002, edge);
        sheet(x0, y0 + e, x0 + e, y1 - e, z + 0.002, edge);
        sheet(x1 - e, y0 + e, x1, y1 - e, z + 0.002, edge);
    }

    private void box(RenderType type, double x0, double y0, double z0, double x1, double y1, double z1, int c, boolean shade) {
        VertexConsumer to = buffers.getBuffer(type);
        int side = shade ? dim(c, 0.72f) : c, dark = shade ? dim(c, 0.5f) : c, top = shade ? dim(c, 1.15f) : c;
        quad(to, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, dark);
        quad(to, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, side);
        quad(to, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, side);
        quad(to, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, top);
        quad(to, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, dark);
        quad(to, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, c);
    }

    /** A flat ray from the origin, thin at its end, lying in the sheet. */
    void ray(double angle, double from, double to, double wide, double deep, int argb) {
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotation((float) angle));
        solid(from, -wide / 2, -deep / 2, to * 0.8, wide / 2, deep / 2, argb);
        solid(to * 0.8, -wide / 3.4, -deep / 3.4, to, wide / 3.4, deep / 3.4, argb);
        pose.popPose();
    }

    private void quad(VertexConsumer to, double ax, double ay, double az, double bx, double by, double bz, double cx, double cy, double cz, double dx, double dy, double dz, int argb) {
        PoseStack.Pose p = pose.last();
        to.addVertex(p, (float) ax, (float) ay, (float) az).setColor(argb);
        to.addVertex(p, (float) bx, (float) by, (float) bz).setColor(argb);
        to.addVertex(p, (float) cx, (float) cy, (float) cz).setColor(argb);
        to.addVertex(p, (float) dx, (float) dy, (float) dz).setColor(argb);
    }

    public double width(Component text, double size) {
        return font.width(text) * size / 9;
    }

    /** @param size how tall a line is; {@code y} is its middle */
    public void text(Component text, double x, double y, double z, double size, int argb) {
        write(text.getVisualOrderText(), x - width(text, size) / 2, y, z, size, argb);
    }

    public void textFrom(Component text, double left, double y, double z, double size, int argb) {
        write(text.getVisualOrderText(), left, y, z, size, argb);
    }

    public void textTo(Component text, double right, double y, double z, double size, int argb) {
        write(text.getVisualOrderText(), right - width(text, size), y, z, size, argb);
    }

    /** Broken into lines no wider than {@code wide}, the first at {@code y}. @return how many */
    public java.util.List<FormattedCharSequence> split(Component text, double wide, double size) {
        return font.split(text, (int) (wide / size * 9));
    }

    public void line(FormattedCharSequence line, double y, double z, double size, int argb) {
        write(line, -font.width(line) * size / 18, y, z, size, argb);
    }

    private void write(FormattedCharSequence text, double left, double y, double z, double size, int argb) {
        float s = (float) (size / 9);
        pose.pushPose();
        pose.translate(left, y + size * 0.45, z);
        pose.scale(s, -s, s);
        font.drawInBatch(text, 0, 0, argb, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    /** Puts what was drawn so far on the screen, so that what comes now lies over it. */
    public void flush() {
        buffers.endBatch(SHEET);
        buffers.endBatch(SOLID);
        buffers.endBatch(LIGHT);
        buffers.endBatch();
    }

    public static int dim(int argb, float by) {
        int r = Math.min(255, (int) ((argb >> 16 & 255) * by)), g = Math.min(255, (int) ((argb >> 8 & 255) * by)), b = Math.min(255, (int) ((argb & 255) * by));
        return argb & 0xFF000000 | r << 16 | g << 8 | b;
    }

    public static int alpha(int argb, double alpha) {
        return argb & 0xFFFFFF | (int) (Math.clamp(alpha, 0, 1) * 255) << 24;
    }
}
