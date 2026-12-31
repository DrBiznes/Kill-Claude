package com.killclaude.ranch.play.client;

import com.killclaude.ranch.Building;
import com.killclaude.ranch.RanchLook;
import com.killclaude.ranch.play.Pads;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.RanchTrampoline;
import com.killclaude.subagent.Ranch;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The mats, which go down under whoever lands on them, the springs that hold them, the springboards, and the flags and pennants of the
 * yard. The blocks of the mats and boards are only barriers (see {@code RanchTrampoline}), so this is all there is to see of them.
 */
final class TrampolineView {
    private TrampolineView() {}

    /** Squares of cloth to the block, and how far the cloth stays off the frame for the springs. */
    private static final int FINE = 8;
    private static final double GAP = 0.24, DEEPEST = 0.6;
    private static final int CREAM = 0xFFF3E4C4, WHITE = 0xFFFFFFFF;

    static void init(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> render(event));
    }

    private static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft game = Minecraft.getInstance();
        LocalPlayer player = game.player;
        ClientLevel level = game.level;
        if (player == null || level == null || !Ranch.at(player)) return;
        int built = RanchLook.level(level, Building.TRAMPOLINE);
        if (built <= 0) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float time = level.getGameTime() % 24000 + partial;
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = game.renderBuffers().bufferSource();
        VertexConsumer to = StandIn.solid(buffers);
        List<Pads.Pad> pads = Pads.of(Building.TRAMPOLINE, built);
        for (int i = 0; i < pads.size(); i++) {
            AABB top = HubLayout.LAND.world(pads.get(i).top());
            Vec3 above = new Vec3(top.getCenter().x, top.maxY + 0.5, top.getCenter().z);
            int light = StandIn.light(level, above);
            float down = Bouncing.down(Building.TRAMPOLINE, i, partial);
            Vec3 where = Bouncing.where(Building.TRAMPOLINE, i);
            pose.pushPose();
            pose.translate(top.minX - camera.x, top.maxY - camera.y, top.minZ - camera.z);
            if (pads.get(i).board()) board(pose, to, down, light);
            else mat(pose, to, top.getXsize(), top.getZsize(), down, where == null ? null : where.subtract(top.minX, top.maxY, top.minZ), light);
            pose.popPose();
        }
        flags(pose, to, level, built, camera, time);
        buffers.endBatch(RenderType.entityCutout(TextureAtlas.LOCATION_BLOCKS));
    }

    // ---- The mats ----------------------------------------------------------------------------------

    /** How far down the cloth is there: nothing at its edges, the most where somebody stood. */
    private static double sag(double u, double v, double peakU, double peakV, float down) {
        return -down * DEEPEST * Math.sin(Math.PI * stretch(u, peakU)) * Math.sin(Math.PI * stretch(v, peakV));
    }

    /** 0 to 1 again, with {@code peak} brought to the middle. */
    private static double stretch(double t, double peak) {
        t = Mth.clamp(t, 0, 1);
        return t < peak ? 0.5 * t / peak : 0.5 + 0.5 * (t - peak) / (1 - peak);
    }

    /** A dark blue cloth with a sun of clay in the middle and a white seam round its edge. From its corner at the pose, {@code wide} by {@code deep}. */
    private static void mat(PoseStack pose, VertexConsumer to, double wide, double deep, float down, Vec3 where, int light) {
        double w = wide - 2 * GAP, d = deep - 2 * GAP;
        double peakU = where == null ? 0.5 : Mth.clamp((where.x - GAP) / w, 0.2, 0.8), peakV = where == null ? 0.5 : Mth.clamp((where.z - GAP) / d, 0.2, 0.8);
        int nx = (int) Math.ceil(w * FINE), nz = (int) Math.ceil(d * FINE);
        TextureAtlasSprite blue = StandIn.sprite(Blocks.BLUE_WOOL), clay = StandIn.sprite(Blocks.ORANGE_TERRACOTTA), sun = StandIn.sprite(Blocks.ORANGE_WOOL), white = StandIn.sprite(Blocks.WHITE_WOOL);
        double reach = Math.min(w, d) / 2;
        for (int i = 0; i < nx; i++) for (int k = 0; k < nz; k++) {
            double u0 = (double) i / nx, u1 = (double) (i + 1) / nx, v0 = (double) k / nz, v1 = (double) (k + 1) / nz;
            double x = (u0 + u1) / 2 * w - w / 2, z = (v0 + v1) / 2 * d - d / 2;
            double edge = Math.min(w / 2 - Math.abs(x), d / 2 - Math.abs(z)), far = Math.hypot(x, z) / reach;
            double turn = Math.atan2(z, x) / (Math.PI * 2);
            TextureAtlasSprite picture = blue;
            int tint = WHITE;
            if (edge < 0.13) picture = white;
            else if (far < 0.3) picture = sun;
            else if (far < 0.4) {
                picture = white;
                tint = CREAM;
            } else if (far < 0.92 && Math.floorMod((int) Math.floor(turn * 16 + 0.5), 2) == 0) picture = clay;
            float pu = (i % FINE) / (float) FINE, pv = (k % FINE) / (float) FINE;
            double[][] p = new double[4][];
            double[][] corners = {{u0, v0}, {u0, v1}, {u1, v1}, {u1, v0}};
            for (int c = 0; c < 4; c++) {
                double u = corners[c][0], v = corners[c][1];
                p[c] = new double[] {GAP + u * w, sag(u, v, peakU, peakV, down) + 0.002, GAP + v * d};
            }
            float[][] uv = {{pu, pv}, {pu, pv + 1f / FINE}, {pu + 1f / FINE, pv + 1f / FINE}, {pu + 1f / FINE, pv}};
            float[][] n = new float[4][];
            for (int c = 0; c < 4; c++) n[c] = normal(corners[c][0], corners[c][1], w, d, peakU, peakV, down);
            for (int c = 0; c < 4; c++) vertex(pose, to, picture, tint, p[c], uv[c], n[c][0], n[c][1], n[c][2], light);
            // And from below.
            for (int c = 3; c >= 0; c--) vertex(pose, to, picture, 0xFFB0B0B0, new double[] {p[c][0], p[c][1] - 0.02, p[c][2]}, uv[c], 0, -1, 0, light);
        }
        springs(pose, to, wide, deep, light);
    }

    private static float[] normal(double u, double v, double w, double d, double peakU, double peakV, float down) {
        double e = 0.02;
        double dx = (sag(u + e, v, peakU, peakV, down) - sag(u - e, v, peakU, peakV, down)) / (2 * e * w);
        double dz = (sag(u, v + e, peakU, peakV, down) - sag(u, v - e, peakU, peakV, down)) / (2 * e * d);
        double length = Math.sqrt(dx * dx + 1 + dz * dz);
        return new float[] {(float) (-dx / length), (float) (1 / length), (float) (-dz / length)};
    }

    /** Little springs from the seam to the frame, all round. */
    private static void springs(PoseStack pose, VertexConsumer to, double wide, double deep, int light) {
        int nx = (int) Math.round((wide - 2 * GAP) / 0.26), nz = (int) Math.round((deep - 2 * GAP) / 0.26);
        for (int i = 0; i <= nx; i++) {
            double x = GAP + (wide - 2 * GAP) * i / nx;
            spring(pose, to, x, 0, x, GAP, light);
            spring(pose, to, x, deep - GAP, x, deep, light);
        }
        for (int k = 0; k <= nz; k++) {
            double z = GAP + (deep - 2 * GAP) * k / nz;
            spring(pose, to, 0, z, GAP, z, light);
            spring(pose, to, wide - GAP, z, wide, z, light);
        }
    }

    /** A wire from the frame to the seam with the turns of a coil on it. */
    private static void spring(PoseStack pose, VertexConsumer to, double x0, double z0, double x1, double z1, int light) {
        boolean alongX = z0 == z1;
        double thin = 0.012, fat = 0.045;
        box(pose, to, Blocks.IRON_BLOCK, alongX ? x0 : x0 - thin, -0.042, alongX ? z0 - thin : z0, alongX ? x1 : x0 + thin, -0.018, alongX ? z0 + thin : z1, light);
        double from = alongX ? x0 : z0, length = (alongX ? x1 : z1) - from;
        for (int i = 0; i < 3; i++) {
            double a = from + length * (0.2 + i * 0.22), b = a + length * 0.1;
            box(pose, to, Blocks.IRON_BLOCK, alongX ? a : x0 - fat, -0.065, alongX ? z0 - fat : a, alongX ? b : x0 + fat, 0, alongX ? z0 + fat : b, light);
        }
    }

    // ---- The springboards --------------------------------------------------------------------------

    private static double bend(double x, float down) {
        double t = Mth.clamp((x - 0.2) / 1.8, 0, 1);
        return -down * DEEPEST * t * t;
    }

    /**
     * A red plank fixed at its west end, with a cream mat at the other, lying on a copper roller and two coil springs that stand on the
     * bracket a block below. The pose is at its corner, its walking side.
     */
    private static void board(PoseStack pose, VertexConsumer to, float down, int light) {
        for (int i = 0; i < 10; i++) {
            double x0 = i * 0.2, x1 = x0 + 0.2;
            plank(pose, to, Blocks.MANGROVE_PLANKS, WHITE, x0, x1, bend(x0, down), bend(x1, down), 0.1, 0.9, -0.12, 0, light);
            for (double z : new double[] {0.06, 0.9}) plank(pose, to, Blocks.WAXED_CUT_COPPER, WHITE, x0, x1, bend(x0, down), bend(x1, down), z, z + 0.04, -0.13, 0.01, light);
        }
        for (int i = 0; i < 4; i++) {
            double x0 = 1.15 + i * 0.2, x1 = x0 + 0.2;
            plank(pose, to, Blocks.WHITE_WOOL, CREAM, x0, x1, bend(x0, down), bend(x1, down), 0.14, 0.86, -0.02, 0.012, light);
        }
        box(pose, to, Blocks.STRIPPED_SPRUCE_LOG, -0.02, -0.2, 0.06, 0.16, 0.012, 0.94, light);
        // The roller, round enough, on two cheeks.
        box(pose, to, Blocks.WAXED_COPPER_BLOCK, 0.3, -0.34, 0.1, 0.46, -0.12, 0.9, light);
        box(pose, to, Blocks.WAXED_COPPER_BLOCK, 0.27, -0.31, 0.11, 0.49, -0.15, 0.89, light);
        for (double z : new double[] {0.14, 0.78}) box(pose, to, Blocks.DARK_OAK_PLANKS, 0.33, -1, z, 0.43, -0.24, z + 0.08, light);
        double under = bend(0.82, down) - 0.12;
        for (double z : new double[] {0.16, 0.62}) coil(pose, to, 0.7, z, -1, under, light);
    }

    /** Rings of iron round a thin core, from {@code y0} up to {@code y1}: pressed together when the plank comes down. */
    private static void coil(PoseStack pose, VertexConsumer to, double x, double z, double y0, double y1, int light) {
        box(pose, to, Blocks.IRON_BLOCK, x + 0.09, y0, z + 0.09, x + 0.13, y1, z + 0.13, light);
        int rings = 5;
        double step = (y1 - y0) / rings;
        for (int i = 0; i < rings; i++) box(pose, to, Blocks.IRON_BLOCK, x, y0 + step * i + step * 0.25, z, x + 0.22, y0 + step * i + step * 0.6, z + 0.22, light);
    }

    /** A piece of a board whose two ends are at different heights: {@code lift0} at x0, {@code lift1} at x1. */
    private static void plank(PoseStack pose, VertexConsumer to, Block block, int tint, double x0, double x1, double lift0, double lift1, double z0, double z1, double low, double high, int light) {
        TextureAtlasSprite picture = StandIn.sprite(block);
        double[] a = {x0, low + lift0, z0}, b = {x0, low + lift0, z1}, c = {x1, low + lift1, z1}, d = {x1, low + lift1, z0};
        double[] e = {x0, high + lift0, z0}, f = {x0, high + lift0, z1}, g = {x1, high + lift1, z1}, h = {x1, high + lift1, z0};
        float wide = (float) Math.min(1, x1 - x0), deep = (float) Math.min(1, z1 - z0), thick = (float) (high - low);
        face(pose, to, picture, tint, new double[][] {e, f, g, h}, wide, deep, 0, 1, 0, light);
        face(pose, to, picture, tint, new double[][] {b, a, d, c}, wide, deep, 0, -1, 0, light);
        face(pose, to, picture, tint, new double[][] {h, d, a, e}, wide, thick, 0, 0, -1, light);
        face(pose, to, picture, tint, new double[][] {f, b, c, g}, wide, thick, 0, 0, 1, light);
        face(pose, to, picture, tint, new double[][] {e, a, b, f}, deep, thick, -1, 0, 0, light);
        face(pose, to, picture, tint, new double[][] {g, c, d, h}, deep, thick, 1, 0, 0, light);
    }

    // ---- Flags and pennants ------------------------------------------------------------------------

    private static void flags(PoseStack pose, VertexConsumer to, ClientLevel level, int built, Vec3 camera, float time) {
        TextureAtlasSprite cloth = StandIn.sprite(Blocks.WHITE_WOOL);
        int[] colours = {0xFFE8782E, 0xFF3B4CB0, 0xFFF3E4C4};
        for (Vec3 point : RanchTrampoline.flags(built)) {
            Vec3 at = HubLayout.LAND.world(point);
            int light = StandIn.light(level, at);
            pose.pushPose();
            pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
            // A long triangle that waves the more the further it is from the pole.
            int parts = 8;
            for (int i = 0; i < parts; i++) {
                double x0 = i * 1.5 / parts, x1 = (i + 1) * 1.5 / parts, h0 = 0.35 * (1 - x0 / 1.6), h1 = 0.35 * (1 - x1 / 1.6);
                double z0 = wave(time, x0), z1 = wave(time, x1);
                both(pose, to, cloth, colours[i / 2 % 2], new double[][] {{x0, -0.35 + h0, z0}, {x0, -0.35 - h0, z0}, {x1, -0.35 - h1, z1}, {x1, -0.35 + h1, z1}}, light);
            }
            pose.popPose();
        }
        List<Vec3> strings = RanchTrampoline.strings(built);
        for (int i = 0; i + 1 < strings.size(); i += 2) {
            Vec3 a = HubLayout.LAND.world(strings.get(i)), b = HubLayout.LAND.world(strings.get(i + 1)), along = b.subtract(a);
            int count = (int) (along.length() / 0.55);
            Vec3 way = along.normalize(), across = new Vec3(-way.z, 0, way.x);
            int light = StandIn.light(level, a.add(along.scale(0.5)));
            pose.pushPose();
            pose.translate(a.x - camera.x, a.y - camera.y, a.z - camera.z);
            for (int k = 0; k < count; k++) {
                double s = (k + 0.5) * along.length() / count;
                Vec3 middle = way.scale(s), half = way.scale(0.19);
                Vec3 sway = across.scale(Math.sin(time * 0.08 + k * 1.3) * 0.09);
                Vec3 tip = middle.add(sway).add(0, -0.42, 0), l = middle.subtract(half), r = middle.add(half);
                both(pose, to, cloth, colours[k % 3], new double[][] {{l.x, l.y, l.z}, {tip.x, tip.y, tip.z}, {tip.x, tip.y, tip.z}, {r.x, r.y, r.z}}, light);
            }
            pose.popPose();
        }
    }

    private static double wave(float time, double x) {
        return Math.sin(time * 0.2 - x * 3.5) * 0.14 * x;
    }

    // ---- Hands --------------------------------------------------------------------------------------

    private static void box(PoseStack pose, VertexConsumer to, Block block, double x0, double y0, double z0, double x1, double y1, double z1, int light) {
        StandIn.box(pose, to, block, x0, y0, z0, x1, y1, z1, light);
    }

    /** Cloth, seen from either side. */
    private static void both(PoseStack pose, VertexConsumer to, TextureAtlasSprite picture, int tint, double[][] c, int light) {
        float[] n = facing(c);
        face(pose, to, picture, tint, c, 0.5f, 0.5f, n[0], n[1], n[2], light);
        face(pose, to, picture, tint, new double[][] {c[3], c[2], c[1], c[0]}, 0.5f, 0.5f, -n[0], -n[1], -n[2], light);
    }

    private static float[] facing(double[][] c) {
        Vec3 a = new Vec3(c[1][0] - c[0][0], c[1][1] - c[0][1], c[1][2] - c[0][2]), b = new Vec3(c[3][0] - c[0][0], c[3][1] - c[0][1], c[3][2] - c[0][2]);
        Vec3 n = a.cross(b).normalize();
        return new float[] {(float) n.x, (float) n.y, (float) n.z};
    }

    /** Four corners against the clock, the first at the picture's upper left. */
    private static void face(PoseStack pose, VertexConsumer to, TextureAtlasSprite picture, int tint, double[][] c, float u, float v, float nx, float ny, float nz, int light) {
        float[][] uv = {{0, 0}, {0, v}, {u, v}, {u, 0}};
        for (int i = 0; i < 4; i++) vertex(pose, to, picture, tint, c[i], uv[i], nx, ny, nz, light);
    }

    private static void vertex(PoseStack pose, VertexConsumer to, TextureAtlasSprite picture, int tint, double[] at, float[] uv, float nx, float ny, float nz, int light) {
        to.addVertex(pose.last(), (float) at[0], (float) at[1], (float) at[2]).setColor(tint).setUv(picture.getU(uv[0]), picture.getV(uv[1]))
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose.last(), nx, ny, nz);
    }
}
