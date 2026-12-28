package com.killclaude.enemy.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;

/** Untextured, unlit (always full-bright) colour render types for projectiles and floor telegraphs. */
public final class KcRenderTypes {
    private KcRenderTypes() {}

    /** Opaque colour, writes depth. Projectile cores. */
    public static final RenderType SOLID = RenderType.create("killclaude_solid_color", DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS, 1536, false, false,
            RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
                    .setCullState(RenderStateShard.NO_CULL)
                    .createCompositeState(false));

    /** Translucent colour, depth-tested but not depth-writing. Projectile rims and glow shells. */
    public static final RenderType GLOW = RenderType.create("killclaude_glow_color", DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS, 1536, false, false,
            RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false));

    /** Like GLOW with a polygon offset, for quads lying on the floor. */
    public static final RenderType FLOOR = RenderType.create("killclaude_floor_telegraph", DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS, 1536, false, false,
            RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLayeringState(RenderStateShard.POLYGON_OFFSET_LAYERING)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false));

    /** One quad; vertex order does not matter for visibility (all types here are NO_CULL). */
    public static void quad(VertexConsumer buffer, PoseStack.Pose pose,
                     float x0, float y0, float z0, float x1, float y1, float z1,
                     float x2, float y2, float z2, float x3, float y3, float z3,
                     int r, int g, int b, int a) {
        buffer.addVertex(pose, x0, y0, z0).setColor(r, g, b, a);
        buffer.addVertex(pose, x1, y1, z1).setColor(r, g, b, a);
        buffer.addVertex(pose, x2, y2, z2).setColor(r, g, b, a);
        buffer.addVertex(pose, x3, y3, z3).setColor(r, g, b, a);
    }

    /** A box with a corner at each of the two points, its sides a little darker than its top. */
    public static void box(VertexConsumer buffer, PoseStack.Pose pose, float x0, float y0, float z0, float x1, float y1, float z1, int rgb, int alpha) {
        side(buffer, pose, rgb, 0.8f, alpha, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        side(buffer, pose, rgb, 0.8f, alpha, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
        side(buffer, pose, rgb, 0.62f, alpha, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        side(buffer, pose, rgb, 1f, alpha, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        side(buffer, pose, rgb, 0.9f, alpha, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
        side(buffer, pose, rgb, 0.9f, alpha, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
    }

    private static void side(VertexConsumer buffer, PoseStack.Pose pose, int rgb, float shade, int alpha, float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3) {
        quad(buffer, pose, x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3,
                (int) ((rgb >> 16 & 0xFF) * shade), (int) ((rgb >> 8 & 0xFF) * shade), (int) ((rgb & 0xFF) * shade), alpha);
    }
}
