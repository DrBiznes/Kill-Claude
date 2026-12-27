package com.killclaude.client;

import com.killclaude.rooms.sculpt.Noise;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.jetbrains.annotations.Nullable;

/**
 * The sea of clouds every open level of layer 1 stands in (docs/STORY.md §5a). Blocky like the game's own
 * clouds, but closed: vanilla's have holes, and through a hole you see that there is nothing below.
 * Drawn with vanilla's cloud shader so that shader packs treat it as clouds.
 */
final class CloudSea {
    /** A block of cloud is this wide; the sea is {@code 2 * REACH} of them across. */
    private static final int CELL = 12, REACH = 48;
    private static final float SWELL = 10, STEP = 2;
    /** One plain white pixel: the shader wants a texture. */
    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

    private @Nullable VertexBuffer buffer;
    private int builtX = Integer.MIN_VALUE, builtZ;

    /** @param level the world height the sea lies around */
    void render(float level, float time, PoseStack pose, double camX, double camY, double camZ, Matrix4f modelView, Matrix4f projection, Vec3 color) {
        double drift = time * 0.03;
        int cellX = (int) Math.floor((camX + drift) / CELL), cellZ = (int) Math.floor(camZ / CELL);
        if (buffer == null || cellX != builtX || cellZ != builtZ) {
            builtX = cellX;
            builtZ = cellZ;
            if (buffer != null) buffer.close();
            buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
            buffer.bind();
            buffer.upload(mesh(cellX, cellZ));
            VertexBuffer.unbind();
        }
        FogRenderer.levelFogColor();
        float fogStart = RenderSystem.getShaderFogStart(), fogEnd = RenderSystem.getShaderFogEnd();
        // Past the terrain's own haze, or the sea would end where the chunks do.
        RenderSystem.setShaderFogStart(CELL * REACH * 0.25f);
        RenderSystem.setShaderFogEnd(CELL * REACH * 0.97f);
        RenderSystem.setShaderTexture(0, WHITE);
        RenderSystem.setShaderColor((float) color.x, (float) color.y, (float) color.z, 1);
        RenderSystem.setShader(GameRenderer::getRendertypeCloudsShader);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        pose.pushPose();
        pose.mulPose(modelView);
        pose.translate(cellX * CELL - camX - drift, level - camY, cellZ * CELL - camZ);
        ShaderInstance shader = RenderSystem.getShader();
        buffer.bind();
        if (shader != null) buffer.drawWithShader(pose.last().pose(), projection, shader);
        VertexBuffer.unbind();
        pose.popPose();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShaderFogStart(fogStart);
        RenderSystem.setShaderFogEnd(fogEnd);
    }

    private static float height(int x, int z) {
        double n = Noise.fbm(0xC10D, x / 5.5, z / 5.5, 3);
        return (float) (Math.round(Math.max(-1, Math.min(1, (n - 0.5) * 4.5)) * SWELL / STEP) * STEP);
    }

    private static MeshData mesh(int cx, int cz) {
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL);
        for (int i = -REACH; i < REACH; i++) {
            for (int j = -REACH; j < REACH; j++) {
                float h = height(cx + i, cz + j), x0 = i * CELL, z0 = j * CELL, x1 = x0 + CELL, z1 = z0 + CELL;
                // Troughs are a little darker, so the swell reads from above.
                float lit = Math.min(1, 0.91f + h / SWELL * 0.09f);
                quad(out, lit, 0, 1, 0, x0, h, z0, x0, h, z1, x1, h, z1, x1, h, z0);
                side(out, h, height(cx + i - 1, cz + j), lit * 0.9f, -1, 0, x0, z0, x0, z1);
                side(out, h, height(cx + i + 1, cz + j), lit * 0.97f, 1, 0, x1, z1, x1, z0);
                side(out, h, height(cx + i, cz + j - 1), lit * 0.87f, 0, -1, x1, z0, x0, z0);
                side(out, h, height(cx + i, cz + j + 1), lit * 0.87f, 0, 1, x0, z1, x1, z1);
            }
        }
        return out.buildOrThrow();
    }

    private static void side(BufferBuilder out, float h, float next, float lit, float nx, float nz, float ax, float az, float bx, float bz) {
        if (next < h) quad(out, lit, nx, 0, nz, ax, h, az, ax, next, az, bx, next, bz, bx, h, bz);
    }

    private static void quad(BufferBuilder out, float lit, float nx, float ny, float nz, float... p) {
        for (int i = 0; i < 12; i += 3) out.addVertex(p[i], p[i + 1], p[i + 2]).setUv(0.5f, 0.5f).setColor(lit, lit, Math.min(1, lit * 1.01f), 1).setNormal(nx, ny, nz);
    }
}
