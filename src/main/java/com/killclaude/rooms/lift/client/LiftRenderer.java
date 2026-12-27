package com.killclaude.rooms.lift.client;

import com.killclaude.KcIds;
import com.killclaude.rooms.lift.ChairliftEntity;
import com.killclaude.rooms.lift.Lift;
import com.killclaude.rooms.lift.LiftPath;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Draws every chairlift: the rope, the two wheels, the sheaves on the towers and the chairs. Models by {@code art/lift/chairlift_models.py}. */
final class LiftRenderer {
    private LiftRenderer() {}

    private static final ModelResourceLocation CHAIR = model("chair"), HANGER = model("hanger"), WHEEL = model("wheel"), SHEAVE = model("sheave");
    static final List<ModelResourceLocation> MODELS = List.of(CHAIR, HANGER, WHEEL, SHEAVE);
    private static final RenderType ROPE = RenderType.entitySolid(KcIds.id("textures/entity/lift_rope.png"));
    private static final float ROPE_HALF = 0.075f;
    private static final int WHEEL_PARTS = 12;
    /** Rope points per drawn joint on the line. Round the wheels every one counts. */
    private static final int SKIP = 3;

    private static ModelResourceLocation model(String name) {
        return ModelResourceLocation.standalone(KcIds.id("lift/" + name));
    }

    static void render(RenderLevelStageEvent event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || level == null) return;
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        boolean any = false;
        for (Entity entity : level.entitiesForRendering()) {
            if (!(entity instanceof ChairliftEntity lift)) continue;
            LiftPath path = lift.path();
            if (path == null || !event.getFrustum().isVisible(path.bounds)) continue;
            any = true;
            draw(event, level, buffers, path, lift.time(event.getPartialTick().getGameTimeDeltaPartialTick(false)));
        }
        if (!any) return;
        buffers.endBatch(ROPE);
        buffers.endBatch(Sheets.cutoutBlockSheet());
    }

    private static void draw(RenderLevelStageEvent event, ClientLevel level, MultiBufferSource buffers, LiftPath path, double time) {
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        double run = time * LiftPath.FAST;

        List<Vec3> rope = new ArrayList<>();
        List<Vec3> points = path.points();
        for (int i = 0; i < points.size(); i++) {
            Vec3 p = points.get(i), next = points.get((i + 1) % points.size());
            if (i % SKIP == 0 || p.distanceToSqr(next) < 0.1) rope.add(p.subtract(camera));
        }
        rope.add(points.get(0).subtract(camera));
        RopeMesh.draw(pose.last(), buffers.getBuffer(ROPE), rope, ROPE_HALF, run, p -> light(level, p.add(camera)));

        VertexConsumer out = buffers.getBuffer(Sheets.cutoutBlockSheet());
        Lift lift = path.lift;
        // Seen from above the rope goes round against the clock: up on the right, back on the left.
        float turn = (float) Math.toDegrees(run / Lift.GAUGE % (2 * Math.PI));
        wheel(level, pose, out, camera, lift.low(), turn);
        wheel(level, pose, out, camera, lift.high(), turn);

        Vec3 along = lift.along(), right = lift.right().scale(Lift.GAUGE);
        List<Vec3> held = new ArrayList<>(lift.supports());
        held.add(lift.low().add(along.scale(Lift.STATION)));
        held.add(lift.high().subtract(along.scale(Lift.STATION)));
        for (Vec3 at : held) for (int side = -1; side <= 1; side += 2) {
            Vec3 p = at.add(right.scale(side));
            if (!event.getFrustum().isVisible(new AABB(p, p).inflate(1))) continue;
            pose.pushPose();
            place(pose, camera, p, along);
            pose.translate(-0.5, 0, -0.5);
            part(pose, out, SHEAVE, light(level, p));
            pose.popPose();
        }

        for (int chair = 0; chair < path.chairs; chair++) {
            double s = path.chairAt(chair, time);
            Vec3 grip = path.at(s);
            if (!event.getFrustum().isVisible(new AABB(grip, grip.subtract(0, Lift.HANG + 1, 0)).inflate(1.5))) continue;
            int light = light(level, grip.subtract(0, Lift.HANG - 1, 0));
            pose.pushPose();
            place(pose, camera, grip, path.direction(s));
            // Barely: a rider's view does not swing with it.
            pose.mulPose(Axis.ZP.rotationDegrees(0.8f * Mth.sin((float) (time * 0.07 % (2 * Math.PI)) + chair * 1.7f)));
            pose.translate(-0.5, -67 / 16.0, -0.5);
            part(pose, out, CHAIR, light);
            pose.translate(0, 35 / 16.0, 0);
            part(pose, out, HANGER, light);
            pose.popPose();
        }
    }

    private static void wheel(ClientLevel level, PoseStack pose, VertexConsumer out, Vec3 camera, Vec3 at, float turn) {
        int light = light(level, at.subtract(0, 1, 0));
        for (int i = 0; i < WHEEL_PARTS; i++) {
            pose.pushPose();
            // Neighbours overlap at the corners: a hair of height keeps them from flickering.
            pose.translate(at.x - camera.x, at.y - camera.y + (i % 2) * 0.004, at.z - camera.z);
            pose.mulPose(Axis.YP.rotationDegrees(turn + i * 360f / WHEEL_PARTS));
            part(pose, out, WHEEL, light);
            pose.popPose();
        }
    }

    /** To a place, with north turned the way it goes. */
    private static void place(PoseStack pose, Vec3 camera, Vec3 at, Vec3 way) {
        pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(-way.x, -way.z)));
    }

    private static void part(PoseStack pose, VertexConsumer out, ModelResourceLocation model, int light) {
        Minecraft mc = Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), out, null, mc.getModelManager().getModel(model), 1, 1, 1, light,
                OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
    }

    private static int light(ClientLevel level, Vec3 at) {
        return LevelRenderer.getLightColor(level, BlockPos.containing(at));
    }
}
