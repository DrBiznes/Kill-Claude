package com.killclaude.world.tube.client;

import com.killclaude.KcIds;
import com.killclaude.world.tube.TubeNet;
import com.killclaude.world.tube.TubeNets;
import com.killclaude.world.tube.TubePath;
import com.killclaude.world.tube.TubeRideEntity;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;

/** Draws the mail tubes: copper, messages and carriers with the world, the glass after the water. Textures by {@code art/tube/tube_textures.py}. */
final class TubeRenderer {
    private TubeRenderer() {}

    private static final RenderType COPPER = RenderType.entityCutoutNoCull(KcIds.id("textures/entity/mail_tube.png"));
    private static final RenderType GLASS = Glass.of();
    /** Blocks a tick a request card flies, blocks between two of them, and how far away one is still drawn. */
    private static final double CARD_SPEED = 1.1, CARD_GAP = 9, CARD_SEEN = 110;
    /** A card that lost its way comes by this often, in ticks. Only where things are slightly off. */
    private static final int LOST_EVERY = 500;

    /** Most of what people send is a few lines. */
    private static final TubeMesh.Tile[] KINDS = {TubeMesh.Tile.TEXT, TubeMesh.Tile.QUESTION, TubeMesh.Tile.TEXT, TubeMesh.Tile.CODE, TubeMesh.Tile.TEXT, TubeMesh.Tile.PICTURE};

    private static @Nullable TubeNet drawn;
    private static @Nullable TubeMesh mesh;
    private static @Nullable WorkshopRings rings;

    static void render(RenderLevelStageEvent event) {
        boolean solid = event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES;
        ClientLevel level = Minecraft.getInstance().level;
        if (!solid && event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || level == null) return;
        TubeNet net = TubeNets.of(level);
        if (net == null) return;
        if (net != drawn) {
            mesh = new TubeMesh(net);
            rings = net.id().equals("hub") ? new WorkshopRings(mesh.pipes) : null;
            drawn = net;
        }
        Vec3 camera = event.getCamera().getPosition();
        PoseStack.Pose pose = event.getPoseStack().last();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        double far = Minecraft.getInstance().options.getEffectiveRenderDistance() * 16;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        double time = level.getGameTime() + partial;
        VertexConsumer out = buffers.getBuffer(solid ? COPPER : GLASS);
        for (TubeMesh.Piece piece : mesh.pieces) {
            if (piece.box().distanceToSqr(camera) > far * far || !event.getFrustum().isVisible(piece.box())) continue;
            for (TubeMesh.Part part : solid ? piece.copper() : piece.glass()) {
                if (part.rattle() == TubeMesh.FOOT && level.getBlockState(BlockPos.containing(part.middle()).below()).isAir()) continue;
                Vec3 shift = camera.reverse();
                if (net.wrong() && part.rattle() == 3) shift = shift.add(Math.sin(time * 2.9) * 0.03, Math.sin(time * 3.7) * 0.04, 0);
                draw(pose, out, part.faces(), shift, light(level, part.middle()));
            }
        }
        List<TubeRideEntity> rides = new ArrayList<>();
        for (Entity entity : level.entitiesForRendering()) if (entity instanceof TubeRideEntity ride) rides.add(ride);
        if (solid) TubeDoors.move(level, net, rides, time, partial);
        if (solid && rings != null && rings.middle().distanceToSqr(camera) < far * far) draw(pose, out, rings.faces(time, net.wrong(), rides, partial), camera.reverse(), light(level, rings.middle().add(0, 8, 0)));
        for (int i = 0; i < net.stops().size(); i++) {
            TubeNet.Stop stop = net.stops().get(i);
            if (stop.feet().distanceToSqr(camera) > 80 * 80) continue;
            draw(pose, out, TubeMesh.door(stop, TubeDoors.open(i), solid), camera.reverse(), light(level, stop.feet().add(0, 1.5, 0)));
        }
        if (solid) {
            cards(event, level, net, pose, out, camera, time);
            for (TubeRideEntity ride : rides) carrier(level, ride, pose, out, camera, partial);
        }
        buffers.endBatch(solid ? COPPER : GLASS);
        if (solid) TubeBoard.draw(net, camera, time, partial, event.getPoseStack(), buffers);
    }

    /** What people ask, on every line, all on its way to Claude. */
    private static void cards(RenderLevelStageEvent event, ClientLevel level, TubeNet net, PoseStack.Pose pose, VertexConsumer out, Vec3 camera, double time) {
        for (int i = 0; i < mesh.pipes.size(); i++) {
            TubePath pipe = mesh.pipes.get(i);
            TubeNet.Line line = net.lines().get(i);
            boolean forward = net.route(line.from(), net.home()).contains(line.to());
            int n = Math.max(1, (int) Math.round(pipe.length / CARD_GAP));
            for (int k = 0; k < n; k++) {
                // Not all the same distance apart: it is mail, not a conveyor.
                double at = Mth.positiveModulo(time * CARD_SPEED + pipe.length * (k + 0.35 * Math.sin(k * 5.1 + i)) / n, pipe.length);
                card(event, level, pipe, forward ? at : pipe.length - at, k + i * 7, 1, pose, out, camera, time);
            }
            double lost = Mth.positiveModulo(time + i * 130, LOST_EVERY) * CARD_SPEED * 0.6;
            if (net.wrong() && lost < pipe.length) card(event, level, pipe, forward ? pipe.length - lost : lost, -1, 1, pose, out, camera, time);
        }
        for (TubePath chute : mesh.chutes) {
            int n = Math.max(1, (int) Math.round(chute.length / 5));
            for (int k = 0; k < n; k++) card(event, level, chute, Mth.positiveModulo(time * CARD_SPEED * 0.5 + chute.length * k / n, chute.length), k, 0.6, pose, out, camera, time);
        }
    }

    private static void card(RenderLevelStageEvent event, ClientLevel level, TubePath pipe, double s, int which, double size, PoseStack.Pose pose, VertexConsumer out, Vec3 camera, double time) {
        Vec3 way = pipe.direction(s), side = way.cross(new Vec3(0, 1, 0)).normalize(), up = side.cross(way);
        TubeMesh.Tile tile = which < 0 ? TubeMesh.Tile.LOST : KINDS[Math.floorMod(which * 7 + which / 4, KINDS.length)];
        double drift = time * 0.11 + which * 2.3, turn = time * (0.16 + which % 3 * 0.05) + which;
        Vec3 at = pipe.at(s).add(side.scale(Math.sin(drift) * (size - 0.6))).add(up.scale(Math.cos(drift * 1.3) * (size - 0.6)));
        if (at.distanceToSqr(camera) > CARD_SEEN * CARD_SEEN || !event.getFrustum().isVisible(new AABB(at, at).inflate(0.6))) return;
        // It flies long side first and rolls over. Lit from above whichever way it turns, and it glows a little: these are messages, not paper.
        Vec3 along = way.scale(0.55 * size), across = side.scale(Math.cos(turn) * 0.4 * size).add(up.scale(Math.sin(turn) * 0.4 * size));
        Vec3[] corners = {at.subtract(along).subtract(across), at.add(along).subtract(across), at.add(along).add(across), at.subtract(along).add(across)};
        draw(pose, out, List.of(new TubeMesh.Face(corners, new Vec3(0, 1, 0), tile.u, tile.v, tile.u + 0.25f, tile.v + 0.25f)), camera.reverse(),
                LightTexture.pack(tile == TubeMesh.Tile.LOST ? 4 : 13, level.getBrightness(LightLayer.SKY, BlockPos.containing(at))));
    }

    /** Two felt rings and the bars between them, round whoever sits in the middle. */
    private static void carrier(ClientLevel level, TubeRideEntity ride, PoseStack.Pose pose, VertexConsumer out, Vec3 camera, float partial) {
        TubePath path = ride.path();
        if (path == null) return;
        Vec3 at = ride.getPosition(partial).add(0, TubeRideEntity.SEAT, 0), way = path.direction(ride.along(partial));
        Vec3 up = Math.abs(way.y) > 0.98 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        up = up.subtract(way.scale(up.dot(way))).normalize();
        int light = light(level, at);
        for (int end = -1; end <= 1; end += 2) {
            TubeMesh.Frame ring = new TubeMesh.Frame(at.add(way.scale(end * 0.95)), way, up);
            draw(pose, out, TubeMesh.band(ring, 0.1, 1.17, 1.02, TubeMesh.Tile.FELT), camera.reverse(), light);
            draw(pose, out, TubeMesh.band(new TubeMesh.Frame(ring.at().subtract(way.scale(end * 0.16)), way, up), 0.06, 1.12, 1.02, TubeMesh.Tile.COPPER), camera.reverse(), light);
        }
        for (int i = 0; i < 4; i++) {
            Vec3 bar = new TubeMesh.Frame(at, way, up).around(Math.PI / 4 + i * Math.PI / 2, 1.05);
            draw(pose, out, TubeMesh.ring(new TubeMesh.Frame(bar.subtract(way.scale(0.85)), way, up), 0.06, new TubeMesh.Frame(bar.add(way.scale(0.85)), way, up), 0.06, TubeMesh.Tile.DARK), camera.reverse(), light);
        }
    }

    private static void draw(PoseStack.Pose pose, VertexConsumer out, List<TubeMesh.Face> faces, Vec3 shift, int light) {
        for (TubeMesh.Face face : faces) {
            Vec3 n = face.normal();
            for (int i = 0; i < 4; i++) {
                Vec3 p = face.at()[i];
                out.addVertex(pose, (float) (p.x + shift.x), (float) (p.y + shift.y), (float) (p.z + shift.z)).setColor(255, 255, 255, 255)
                        .setUv(i == 0 || i == 3 ? face.u0() : face.u1(), i < 2 ? face.v1() : face.v0()).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                        .setNormal(pose, (float) n.x, (float) n.y, (float) n.z);
            }
        }
    }

    private static int light(ClientLevel level, Vec3 at) {
        return LevelRenderer.getLightColor(level, BlockPos.containing(at));
    }

    /** See-through without a place in the depth: the far side of a pipe, a card in it and the water behind all stay visible, in any order. */
    private static final class Glass extends RenderType {
        private Glass(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
            super(name, format, mode, size, crumbling, sort, setup, clear);
        }

        static RenderType of() {
            return create("killclaude_tube_glass", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, false, CompositeState.builder()
                    .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER).setTextureState(new TextureStateShard(KcIds.id("textures/entity/mail_tube_glass.png"), false, false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).setLightmapState(LIGHTMAP).setOverlayState(OVERLAY)
                    .setWriteMaskState(COLOR_WRITE).createCompositeState(false));
        }
    }
}
