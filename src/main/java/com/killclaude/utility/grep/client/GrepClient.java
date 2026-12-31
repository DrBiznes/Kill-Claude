package com.killclaude.utility.grep.client;

import com.killclaude.utility.grep.GrepPayload;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.List;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * What Grep draws: a ring that goes out from where it was used, and then outlines through every wall, each lit once the ring has
 * passed it. Red is an enemy, gold a chest, violet a hidden one, teal a secret; chests and secrets also send up a line.
 */
public final class GrepClient {
    private GrepClient() {}

    /** Lines that no wall hides. */
    private static final RenderType THROUGH = RenderType.create("killclaude_grep", DefaultVertexFormat.POSITION_COLOR_NORMAL,
            VertexFormat.Mode.LINES, 1536, false, false,
            RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_LINES_SHADER)
                    .setLineState(new RenderStateShard.LineStateShard(OptionalDouble.of(3)))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false));

    /** Blocks a tick the ring goes, and how far. */
    private static final float SPEED = 3f, REACH = 64;
    private static final int[] COLOURS = {0xCE3E3A, 0xECB848, 0x9C74CC, 0x1FD4C0};

    private static List<GrepPayload.Mark> marks = List.of();
    private static long ends, pulsed;
    private static Vec3 from = Vec3.ZERO;

    public static void init(IEventBus modBus) {
        GrepPayload.onReceive = payload -> Minecraft.getInstance().execute(() -> {
            var level = Minecraft.getInstance().level;
            if (level == null) return;
            marks = payload.marks();
            ends = payload.left() <= 0 ? 0 : level.getGameTime() + payload.left();
            if (payload.pulse()) {
                pulsed = level.getGameTime();
                from = new Vec3(payload.x(), payload.y(), payload.z());
            }
        });
        NeoForge.EVENT_BUS.addListener(GrepClient::render);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            marks = List.of();
            ends = 0;
        });
    }

    private static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || ends == 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float left = ends - (mc.level.getGameTime() + partial);
        if (left <= 0) return;
        float ring = (mc.level.getGameTime() + partial - pulsed) * SPEED;
        Vec3 camera = event.getCamera().getPosition();

        // This late the level's own matrices are gone, so the camera's turn goes back on.
        var view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.mul(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        PoseStack pose = new PoseStack();
        pose.translate(-camera.x, -camera.y, -camera.z);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(THROUGH);

        if (ring < REACH) {
            float alpha = 1 - ring / REACH;
            for (int up = -1; up <= 1; up++) circle(lines, pose, from.add(0, up * 1.2 - 0.8, 0), ring - Math.abs(up), alpha);
        }
        // The last two seconds fade.
        float alpha = Math.min(1, left / 40f);
        for (GrepPayload.Mark mark : marks) {
            Vec3 at = new Vec3(mark.x(), mark.y(), mark.z());
            Entity entity = mark.entity() < 0 ? null : mc.level.getEntity(mark.entity());
            if (entity != null) at = entity.getPosition(partial);
            if (at.distanceTo(from) > ring) continue;
            int rgb = COLOURS[Math.clamp(mark.kind(), 0, COLOURS.length - 1)];
            float r = (rgb >> 16 & 255) / 255f, g = (rgb >> 8 & 255) / 255f, b = (rgb & 255) / 255f;
            AABB box = mark.kind() == GrepPayload.ENEMY
                    ? entity != null ? entity.getBoundingBox().move(at.subtract(entity.position())) : new AABB(at.x - 0.4, at.y, at.z - 0.4, at.x + 0.4, at.y + 1.8, at.z + 0.4)
                    : new AABB(at, at).inflate(0.5);
            LevelRenderer.renderLineBox(pose, lines, box, r, g, b, alpha);
            if (mark.kind() != GrepPayload.ENEMY) line(lines, pose, at.add(0, 0.5, 0), at.add(0, 3, 0), r, g, b, alpha);
        }
        buffers.endBatch(THROUGH);
        view.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    private static void circle(VertexConsumer lines, PoseStack pose, Vec3 centre, float radius, float alpha) {
        if (radius <= 0) return;
        int parts = 48;
        Vec3 last = centre.add(radius, 0, 0);
        for (int i = 1; i <= parts; i++) {
            double a = Math.PI * 2 * i / parts;
            Vec3 next = centre.add(Math.cos(a) * radius, 0, Math.sin(a) * radius);
            line(lines, pose, last, next, 0.66f, 1f, 0.94f, alpha);
            last = next;
        }
    }

    private static void line(VertexConsumer lines, PoseStack pose, Vec3 a, Vec3 b, float r, float g, float bl, float alpha) {
        Vec3 way = b.subtract(a).normalize();
        PoseStack.Pose at = pose.last();
        lines.addVertex(at, (float) a.x, (float) a.y, (float) a.z).setColor(r, g, bl, alpha).setNormal(at, (float) way.x, (float) way.y, (float) way.z);
        lines.addVertex(at, (float) b.x, (float) b.y, (float) b.z).setColor(r, g, bl, alpha).setNormal(at, (float) way.x, (float) way.y, (float) way.z);
    }
}
