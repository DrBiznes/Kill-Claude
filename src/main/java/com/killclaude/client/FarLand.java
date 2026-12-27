package com.killclaude.client;

import com.killclaude.rooms.content.hub.Homestead;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.sculpt.Noise;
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
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

/**
 * What lies round the hub's island where no chunks are (docs/HUB.md §5a): the sea on to the horizon, and blocky islands far
 * out that nobody gets to, pale with haze. Drawn right after the sky and behind everything else, so it is there at every render distance.
 */
final class FarLand {
    private FarLand() {}

    /** One block of far land is this wide. */
    private static final int CELL = 14, REACH = 70;
    private static final double NEAR = 470;
    /** The sea is drawn this far, in tiles this wide, just below where real water has its surface. */
    private static final int EDGE = 1280, TILE = 64;
    private static final float SURFACE = 0.8f;
    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

    /** Islands: x, z, how long along x and along z, height. */
    private static final double[][] ISLANDS = {{-120, 760, 150, 70, 78}, {260, 640, 95, 60, 40}, {620, 420, 110, 150, 112}, {760, 40, 80, 130, 60}, {600, -420, 130, 90, 84}, {-640, 380, 100, 140, 66}, {-780, -80, 90, 170, 128}, {-540, -520, 120, 90, 70}, {60, -800, 220, 80, 120}};

    private static @Nullable VertexBuffer buffer;

    static void init(IEventBus bus) {
        // The chunks' own haze is softer here, or it would lie on the water as a white ring, with blue behind it.
        bus.addListener((ViewportEvent.RenderFog event) -> {
            if (event.getMode() != FogRenderer.FogMode.FOG_TERRAIN || event.getType() != FogType.NONE || !here()) return;
            float far = event.getFarPlaneDistance();
            event.setNearPlaneDistance(far * 0.5f);
            event.setFarPlaneDistance(far * 1.35f);
            event.setCanceled(true);
        });
        bus.addListener((RenderLevelStageEvent event) -> {
            if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
            if (!here()) return;
            // Under water there is only water to see.
            if (event.getCamera().getFluidInCamera() != FogType.NONE) return;
            Vec3 eye = event.getCamera().getPosition();
            render(eye.x, eye.y, eye.z, event.getModelViewMatrix(), event.getProjectionMatrix());
        });
    }

    private static boolean here() {
        return HubLayout.of(Minecraft.getInstance().level) == HubLayout.LAND;
    }

    private static void render(double camX, double camY, double camZ, Matrix4f modelView, Matrix4f projection) {
        if (buffer == null) {
            buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
            buffer.bind();
            buffer.upload(mesh());
            VertexBuffer.unbind();
        }
        // Nothing further than this is drawn at all, so it is brought closer and made smaller, which looks the same.
        float scale = Math.min(1, Minecraft.getInstance().gameRenderer.getDepthFar() * 0.9f / (EDGE * 1.45f));
        FogRenderer.levelFogColor();
        float fogStart = RenderSystem.getShaderFogStart(), fogEnd = RenderSystem.getShaderFogEnd();
        RenderSystem.setShaderFogStart(-250 * scale);
        RenderSystem.setShaderFogEnd(EDGE * scale);
        RenderSystem.setShaderTexture(0, WHITE);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getRendertypeCloudsShader);
        // Its own depth is kept only while it is drawn: an island hides the one behind it, and the real world hides both.
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        PoseStack pose = new PoseStack();
        pose.mulPose(modelView);
        pose.scale(scale, scale, scale);
        pose.translate(-camX, Homestead.SEA - camY, -camZ);
        ShaderInstance shader = RenderSystem.getShader();
        buffer.bind();
        if (shader != null) buffer.drawWithShader(pose.last().pose(), projection, shader);
        VertexBuffer.unbind();
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.setShaderFogStart(fogStart);
        RenderSystem.setShaderFogEnd(fogEnd);
    }

    /** Height over the water at a cell, 0 for sea. */
    private static int height(int cx, int cz) {
        double x = (cx + 0.5) * CELL, z = (cz + 0.5) * CELL, best = 0;
        if (Math.hypot(x, z) < NEAR) return 0;
        for (double[] i : ISLANDS) {
            double d = Math.hypot((x - i[0]) / i[2], (z - i[1]) / i[3]) + (Noise.fbm(0xFA2, x / 90, z / 90, 3) - 0.5) * 0.9;
            if (d < 1) best = Math.max(best, i[4] * Math.pow(1 - d, 0.8) * (0.55 + Noise.fbm(0xFA3, x / 45, z / 45, 2) * 0.9));
        }
        return best < 3 ? 0 : (int) Math.round(best / 5) * 5 + 2;
    }

    private static MeshData mesh() {
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL);
        for (int cx = -REACH; cx < REACH; cx++) {
            for (int cz = -REACH; cz < REACH; cz++) {
                int h = height(cx, cz);
                if (h == 0) continue;
                float x0 = cx * CELL, z0 = cz * CELL, x1 = x0 + CELL, z1 = z0 + CELL;
                quad(out, h, 1, 0, 1, 0, x0, h, z0, x0, h, z1, x1, h, z1, x1, h, z0);
                side(out, h, height(cx - 1, cz), 0.8f, -1, 0, x0, z0, x0, z1);
                side(out, h, height(cx + 1, cz), 0.92f, 1, 0, x1, z1, x1, z0);
                side(out, h, height(cx, cz - 1), 0.74f, 0, -1, x1, z0, x0, z0);
                side(out, h, height(cx, cz + 1), 0.86f, 0, 1, x0, z1, x1, z1);
            }
        }
        for (int x = -EDGE; x < EDGE; x += TILE) for (int z = -EDGE; z < EDGE; z += TILE) if (Math.max(Math.abs(x + TILE / 2), Math.abs(z + TILE / 2)) > 192) level(out, x, z, TILE, false);
        // Where the island is, whatever is not loaded of it is at least green.
        for (int x = -192; x < 192; x += 16) for (int z = -192; z < 192; z += 16) level(out, x, z, 16, Homestead.out(x + 8, z + 8) + (Noise.at(0xFA4, x / 50.0, 0, z / 50.0) - 0.5) * 50 < -32);
        return out.buildOrThrow();
    }

    private static void level(BufferBuilder out, int x, int z, int wide, boolean land) {
        float y = SURFACE;
        for (int[] c : new int[][] {{0, 0}, {0, wide}, {wide, wide}, {wide, 0}}) {
            out.addVertex(x + c[0], y, z + c[1]).setUv(0.5f, 0.5f).setColor(land ? 0.27f : 0.13f, land ? 0.42f : 0.24f, land ? 0.22f : 0.55f, 1).setNormal(0, 1, 0);
        }
    }

    private static void side(BufferBuilder out, int h, int next, float lit, float nx, float nz, float ax, float az, float bx, float bz) {
        if (next < h) quad(out, h, lit, nx, 0, nz, ax, h, az, ax, next, az, bx, next, bz, bx, h, bz);
    }

    /** Sand at the water, woods, bare rock and snow, by the height of the column. */
    private static void quad(BufferBuilder out, int h, float lit, float nx, float ny, float nz, float... p) {
        float[] c = h > 92 ? new float[] {0.93f, 0.95f, 0.97f} : h > 62 ? new float[] {0.47f, 0.49f, 0.5f} : h > 4 ? new float[] {0.27f, 0.42f, 0.22f} : new float[] {0.8f, 0.75f, 0.56f};
        for (int i = 0; i < 12; i += 3) {
            out.addVertex(p[i], p[i + 1], p[i + 2]).setUv(0.5f, 0.5f).setColor(c[0] * lit, c[1] * lit, c[2] * lit, 1).setNormal(nx, ny, nz);
        }
    }
}
