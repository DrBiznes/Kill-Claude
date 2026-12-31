package com.killclaude.ranch.play.client;

import com.killclaude.ranch.Building;
import com.killclaude.ranch.RanchLook;
import com.killclaude.ranch.play.Pads;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.RanchTrampoline;
import com.killclaude.subagent.Ranch;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The mats and springboards, which give under whoever lands on them, and the flags and pennants of the yard. The blocks of the mats and
 * boards are only barriers (see {@code RanchTrampoline}), so their models are all there is to see of them.
 */
final class TrampolineView {
    private TrampolineView() {}

    /** As modelled: how high a mat is, how high a springboard's plank, and how long it is. */
    private static final double MAT_HIGH = 0.3, BOARD_TOP = 0.4, LONG = 3;

    private static final class Moving {
        final RanchModel model;
        Vec3 seen;

        Moving(RanchModel model) {
            this.model = model;
        }
    }

    private static final Map<String, Moving> MOVING = new HashMap<>();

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
        List<Pads.Pad> pads = Pads.of(Building.TRAMPOLINE, built);
        for (int i = 0; i < pads.size(); i++) model(pose, buffers, level, built, i, pads.get(i), camera, partial);
        flags(pose, StandIn.solid(buffers), level, built, camera, time);
        buffers.endBatch();
    }

    // ---- The mats and the springboards ------------------------------------------------------------

    private static void model(PoseStack pose, MultiBufferSource buffers, ClientLevel level, int built, int i, Pads.Pad pad, Vec3 camera, float partial) {
        AABB top = HubLayout.LAND.world(pad.top());
        boolean board = pad.board();
        String name = board ? "ranch_springboard" : "ranch_mat_" + Math.round(top.getXsize()) + "x" + Math.round(top.getZsize());
        Moving one = MOVING.computeIfAbsent(name + i, k -> new Moving(new RanchModel(name)));
        // A new bounce is a new place where somebody stood.
        Vec3 where = Bouncing.where(Building.TRAMPOLINE, i);
        if (where != one.seen && Bouncing.down(Building.TRAMPOLINE, i, partial) != 0) {
            one.seen = where;
            one.model.play(board ? "spring" : "bounce");
        }
        pose.pushPose();
        if (board) {
            // Its free end is its front, which looks east over the mat, and it is three blocks long: the rest lies on the platform.
            pose.translate(top.maxX - LONG / 2 - camera.x, top.maxY - BOARD_TOP + 0.004 - camera.y, top.getCenter().z - camera.z);
            pose.mulPose(Axis.YP.rotationDegrees(-90));
        } else {
            pose.translate(top.getCenter().x - camera.x, top.maxY - MAT_HIGH - camera.y, top.getCenter().z - camera.z);
        }
        one.model.draw(pose, buffers, StandIn.light(level, new Vec3(top.getCenter().x, top.maxY + 0.5, top.getCenter().z)), partial);
        pose.popPose();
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
