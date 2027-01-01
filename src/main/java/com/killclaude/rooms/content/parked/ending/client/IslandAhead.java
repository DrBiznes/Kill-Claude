package com.killclaude.rooms.content.parked.ending.client;

import com.killclaude.KcIds;
import com.killclaude.rooms.content.parked.ending.road.LongWay;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

/**
 * Claude's island at the end of The Long Way Home, seen from every step of it, long before its chunks are there. From far off it hangs
 * higher and is bigger than it really is, or the road would hide it. By the time the gate breaks it is where it belongs.
 */
final class IslandAhead {
    private IslandAhead() {}

    private static final int CELL = 3, WIDE = 57, LONG = 144;
    /** Added to its height and to its size at the start of the road. */
    private static final double LIFT = 290, SWELL = 2.5;
    /** From here on the real one is enough. */
    private static final double HERE = 110;
    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    private static final float[] SAND = {0.86f, 0.8f, 0.63f}, GRASS = {0.4f, 0.55f, 0.28f}, ROCK = {0.62f, 0.55f, 0.5f}, WALL = {0.85f, 0.75f, 0.62f}, ROOF = {0.66f, 0.38f, 0.28f}, GRAY = {0.24f, 0.25f, 0.27f}, LIGHT = {1.0f, 0.86f, 0.55f};

    private static @Nullable VertexBuffer buffer;

    static void init(IEventBus bus) {
        bus.addListener((RenderLevelStageEvent event) -> {
            if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || mc.level.dimension() != KcIds.RUN) return;
            Vec3 eye = event.getCamera().getPosition().subtract(Vec3.atLowerCornerOf(LongWay.ORIGIN));
            if (Math.abs(eye.x) > 300 || eye.z > 100 || eye.z < LongWay.SHORE_AT + HERE) return;
            render(eye, event.getModelViewMatrix(), event.getProjectionMatrix());
        });
    }

    private static void render(Vec3 eye, Matrix4f modelView, Matrix4f projection) {
        if (buffer == null) {
            buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
            buffer.bind();
            buffer.upload(mesh());
            VertexBuffer.unbind();
        }
        double far = Mth.clamp((eye.z - LongWay.GATE_AT) / -LongWay.GATE_AT, 0, 1);
        float size = (float) (1 + SWELL * far);
        double distance = eye.z - LongWay.SHORE_AT + LONG * size;
        // Nothing further than this is drawn at all, so it is brought closer and made smaller, which looks the same.
        float scale = (float) Math.min(1, Minecraft.getInstance().gameRenderer.getDepthFar() * 0.9 / (distance * 1.1));
        FogRenderer.levelFogColor();
        float fogStart = RenderSystem.getShaderFogStart(), fogEnd = RenderSystem.getShaderFogEnd();
        RenderSystem.setShaderFogStart(300 * scale);
        RenderSystem.setShaderFogEnd(4200 * scale);
        RenderSystem.setShaderTexture(0, WHITE);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getRendertypeCloudsShader);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        PoseStack pose = new PoseStack();
        pose.mulPose(modelView);
        pose.scale(scale, scale, scale);
        pose.translate(-eye.x, LIFT * far - eye.y, LongWay.SHORE_AT - eye.z);
        pose.scale(size, size, size);
        ShaderInstance shader = RenderSystem.getShader();
        buffer.bind();
        if (shader != null) buffer.drawWithShader(pose.last().pose(), projection, shader);
        VertexBuffer.unbind();
        // The real world is drawn over it.
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.setShaderFogStart(fogStart);
        RenderSystem.setShaderFogEnd(fogEnd);
    }

    /** In blocks, with the shore's edge at z 0. */
    private static MeshData mesh() {
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL);
        for (int x = -WIDE; x < WIDE; x += CELL) for (int z = -LONG; z < 6; z += CELL) {
            int top = top(x, z);
            if (top == Integer.MIN_VALUE) continue;
            // It hangs from the sky, so it tapers towards the bottom.
            int near = 0;
            while (near < 9 && top(x - near * 4, z) != Integer.MIN_VALUE && top(x + near * 4, z) != Integer.MIN_VALUE && top(x, z - near * 4) != Integer.MIN_VALUE && top(x, z + near * 4) != Integer.MIN_VALUE) near++;
            box(out, x, top - 5 - near * 3, z, x + CELL, top, z + CELL, ROCK);
            box(out, x, top, z, x + CELL, top + 1, z + CELL, z > -22 ? SAND : GRASS);
        }
        for (Vec3 home : LongWay.islandHomes()) {
            float x = (float) home.x, y = (float) home.y, z = (float) home.z;
            box(out, x, y, z, x + 9, y + 5, z + 8, WALL);
            box(out, x - 1, y + 5, z - 1, x + 10, y + 7, z + 9, ROOF);
            box(out, x + 2, y + 7, z - 1, x + 7, y + 9, z + 9, ROOF);
            if (Math.floorMod((int) home.z, 2) == 0) box(out, x + 6, y, z - 1, x + 10, y + 13, z + 3, GRAY);
        }
        Vec3 door = LongWay.islandDoor();
        float y = (float) door.y, z = (float) door.z;
        box(out, -9, y, z - 14, 9, y + 10, z - 5, WALL);
        for (int i = 0; i < 5; i++) box(out, -10 + i * 2, y + 10 + i * 2, z - 14, 10 - i * 2, y + 12 + i * 2, z - 3, ROOF);
        // The only light on it.
        box(out, -7, y + 3, z - 5, -4, y + 6, z - 4, LIGHT);
        box(out, 4, y + 3, z - 5, 7, y + 6, z - 4, LIGHT);
        box(out, -3, y + 10, z - 3, 3, y + 16, z - 2, LIGHT);
        return out.buildOrThrow();
    }

    private static int top(int x, int z) {
        return LongWay.islandGround(x, z + LongWay.SHORE_AT);
    }

    private static void box(BufferBuilder out, float x0, float y0, float z0, float x1, float y1, float z1, float[] c) {
        quad(out, c, 1, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        quad(out, c, 0.55f, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        quad(out, c, 0.86f, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1);
        quad(out, c, 0.74f, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1);
        quad(out, c, 0.8f, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0);
    }

    private static void quad(BufferBuilder out, float[] c, float lit, float... p) {
        for (int i = 0; i < 12; i += 3) out.addVertex(p[i], p[i + 1], p[i + 2]).setUv(0.5f, 0.5f).setColor(Math.min(1, c[0] * lit), Math.min(1, c[1] * lit), Math.min(1, c[2] * lit), 1).setNormal(0, 1, 0);
    }
}
