package com.killclaude.enemy.client;

import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.enemy.boss.CollectorArmEntity;
import com.killclaude.enemy.boss.CollectorArmEntity.Phase;
import com.killclaude.enemy.boss.CollectorArmEntity.Thing;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** An arm of The Collector out of plain boxes, along a curve from the floor to its hand, with what it holds and what that does. */
public class CollectorArmRenderer extends EntityRenderer<CollectorArmEntity> {
    private static final int COPPER = 0xC0714A, COPPER_DARK = 0xA2583A, SUCKER = 0xEFE3CE, IRON = 0x5B636B, IRON_DARK = 0x454B52, BRASS = 0xD9A441, GOLD = 0xFFD24A, RING = 0x2E9BFF, WATER = 0x8FD4F2;
    private static final int PIECES = 14;
    private static final Component CUE = Component.translatable("killclaude.boss.collector.cue");

    public CollectorArmRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(CollectorArmEntity arm) {
        return net.minecraft.client.renderer.texture.MissingTextureAtlasSprite.getLocation();
    }

    /** Its ring, its jet and its gold are far from it. */
    @Override
    public boolean shouldRender(CollectorArmEntity arm, Frustum frustum, double x, double y, double z) {
        return arm.distanceToSqr(x, y, z) < 64 * 64;
    }

    /** Where its hand is, and which way the curve bends on the way there. From the foot of the arm. */
    private record Pose(Vec3 hand, Vec3 bend) {
        Pose to(Pose other, float t) {
            float s = Mth.clamp(t, 0, 1);
            s = s * s * (3 - 2 * s);
            return new Pose(hand.lerp(other.hand, s), bend.lerp(other.bend, s));
        }
    }

    private static Pose pose(CollectorArmEntity arm, float partialTick) {
        float t = arm.ticks(partialTick), time = arm.tickCount + partialTick + arm.getId() * 17;
        Vec3 ahead = KcEnemyEntity.dirOfYaw(arm.aim()), up = new Vec3(0, 1, 0);
        Vec3 sway = new Vec3(Mth.sin(time * 0.07f) * 0.7, Mth.sin(time * 0.11f) * 0.15, Mth.cos(time * 0.06f) * 0.7);
        Pose rest = new Pose(up.scale(4.3).add(sway), up.scale(2.8).subtract(sway.scale(1.3)));
        Pose ready = switch (arm.thing()) {
            case ANCHOR -> new Pose(ahead.scale(-3.5).add(0, 5, 0), new Vec3(0, 5.5, 0));
            case BELL -> new Pose(up.scale(5.4), ahead.scale(0.6).add(0, 3, 0));
            case HOSE -> new Pose(ahead.scale(1.8).add(0, 2.6, 0), ahead.scale(-1.6).add(0, 3.6, 0));
            case IDOL -> new Pose(ahead.scale(0.9).add(0, 2.4, 0), ahead.scale(-1.2).add(0, 4.2, 0));
        };
        return switch (arm.phase()) {
            case UNDER -> null;
            case RISING -> new Pose(rest.hand.scale(t / CollectorArmEntity.RISE).add(0, -0.4, 0), rest.bend.scale(t / CollectorArmEntity.RISE));
            case UP -> rest;
            case SINKING -> new Pose(rest.hand.scale(1 - t / CollectorArmEntity.SINK).add(0, -0.4, 0), rest.bend.scale(1 - t / CollectorArmEntity.SINK));
            case TELEGRAPH -> rest.to(ready, t / 10);
            case ATTACK -> {
                float back = (t - arm.thing().attack + 9) / 9;
                Pose does = switch (arm.thing()) {
                    case ANCHOR -> ready.to(new Pose(ahead.scale(CollectorArmEntity.ANCHOR_LENGTH - 1).add(0, 0.5, 0), ahead.scale(6).add(0, t < 4 ? 7 : 1.6, 0)), t / 4);
                    case BELL -> new Pose(ready.hand.add(Mth.sin(t * 1.4f) * Math.max(0, 1 - t / 20), 0, 0), ready.bend);
                    case HOSE -> {
                        Vec3 way = KcEnemyEntity.dirOfYaw(arm.hoseYaw(t));
                        yield new Pose(way.scale(1.8 + 0.12 * Mth.sin(t * 2)).add(0, 2.6, 0), way.scale(-1.6).add(0, 3.6, 0));
                    }
                    case IDOL -> ready.to(new Pose(up.scale(5.2 + 0.35 * Mth.sin(t * 1.6f)), ahead.scale(0.8).add(0, 3, 0)), t / 5);
                };
                yield does.to(rest, back);
            }
            // Limp, and down through the floor.
            case LIES -> t > 18 ? null : rest.to(new Pose(ahead.scale(-2.5).add(0, -1, 0), ahead.scale(-1.5).add(0, 1.6, 0)), t / 18);
            case FELT_FOR -> {
                Vec3 side = KcEnemyEntity.dirOfYaw(arm.getId() * 77);
                yield new Pose(side.scale(0.9 + Mth.sin(time * 0.3f) * 0.3).add(0, 0.6, 0), side.scale(2.2).add(0, 1.8 * Math.min(1, t / 15), 0));
            }
        };
    }

    private static Vec3 along(Pose pose, Vec3 foot, float t) {
        // A cubic whose first part goes straight up out of the floor.
        Vec3 first = foot.add(0, Math.max(0.3, pose.bend.y * 0.5), 0);
        double u = 1 - t;
        return foot.scale(u * u * u).add(first.scale(3 * u * u * t)).add(pose.bend.scale(3 * u * t * t)).add(pose.hand.scale(t * t * t));
    }

    @Override
    public void render(CollectorArmEntity arm, float yaw, float partialTick, PoseStack stack, MultiBufferSource buffers, int light) {
        super.render(arm, yaw, partialTick, stack, buffers, light);
        VertexConsumer out = buffers.getBuffer(KcRenderTypes.SOLID);
        Pose pose = pose(arm, partialTick);
        float time = arm.tickCount + partialTick;
        // It flinches, and is pale for a moment.
        float hurt = Math.max(0, arm.hurtTime - partialTick) / 10f;
        if (pose != null) {
            if (hurt > 0) pose = new Pose(pose.hand.add(Mth.sin(time * 2.5f) * 0.5 * hurt, 0, Mth.cos(time * 2.1f) * 0.5 * hurt), pose.bend);
            Vec3 foot = arm.phase() == Phase.FELT_FOR ? KcEnemyEntity.dirOfYaw(arm.getId() * 77).scale(2.6).add(0, -0.3, 0) : new Vec3(0, -0.3, 0);
            Vec3 last = along(pose, foot, 0), way = new Vec3(0, 1, 0);
            for (int i = 1; i <= PIECES; i++) {
                Vec3 next = along(pose, foot, i / (float) PIECES);
                way = next.subtract(last);
                float half = Mth.lerp(i / (float) PIECES, 0.46f, 0.2f);
                int colour = FastColor.ARGB32.lerp(hurt * 0.6f, i % 2 == 0 ? COPPER : COPPER_DARK, 0xFFFFFF) & 0xFFFFFF;
                if (way.length() > 0.01) piece(last, way, half, colour, stack, out);
                last = next;
            }
            hand(arm, last, way, 1 - arm.grip(), time, stack, buffers);
        }
        if (arm.isEmpty()) lying(arm, partialTick, stack, buffers);
        if (arm.thing() == Thing.BELL && arm.phase() == Phase.ATTACK) ring((float) CollectorArmEntity.ringOut(arm.ticks(partialTick)), stack, out);
        float falls = arm.goldFalls(partialTick);
        if (falls > 0) for (Vec3 spot : arm.spotsAt()) gold(spot.subtract(arm.getPosition(partialTick)), falls, stack, out);
        if (arm.asks() && isNearest(arm)) Cues.words(CUE, true, time, 6.6, stack, buffers, entityRenderDispatcher, getFont());
    }

    /** One set of words is enough. */
    private static boolean isNearest(CollectorArmEntity arm) {
        LocalPlayer viewer = Minecraft.getInstance().player;
        if (viewer == null) return false;
        return viewer.level().getEntitiesOfClass(CollectorArmEntity.class, arm.getBoundingBox().inflate(40), CollectorArmEntity::asks).stream()
                .allMatch(other -> other == arm || other.distanceToSqr(viewer) >= arm.distanceToSqr(viewer));
    }

    /** Turns so that what is drawn upwards goes along {@code way}. */
    private static void turn(PoseStack stack, Vec3 at, Vec3 way) {
        stack.translate(at.x, at.y, at.z);
        stack.mulPose(Axis.YP.rotation((float) Mth.atan2(way.x, way.z)));
        stack.mulPose(Axis.XP.rotation((float) Mth.atan2(way.horizontalDistance(), way.y)));
    }

    private static void piece(Vec3 at, Vec3 way, float half, int colour, PoseStack stack, VertexConsumer out) {
        stack.pushPose();
        turn(stack, at, way);
        float length = (float) way.length();
        KcRenderTypes.box(out, stack.last(), -half, -0.04f, -half, half, length + 0.04f, half, colour, 255);
        float small = half * 0.5f;
        KcRenderTypes.box(out, stack.last(), -small, length * 0.25f, -half - 0.07f, small, length * 0.75f, -half, SUCKER, 255);
        stack.popPose();
    }

    /** @param open 0 to 1: how far its fingers have come off */
    private static void hand(CollectorArmEntity arm, Vec3 at, Vec3 way, float open, float time, PoseStack stack, MultiBufferSource buffers) {
        VertexConsumer out = buffers.getBuffer(KcRenderTypes.SOLID);
        boolean empty = arm.isEmpty();
        stack.pushPose();
        turn(stack, at, way.length() < 0.01 ? new Vec3(0, 1, 0) : way);
        for (int i = 0; i < 3; i++) {
            stack.pushPose();
            stack.mulPose(Axis.YP.rotationDegrees(120 * i));
            stack.translate(0, 0, 0.16);
            stack.mulPose(Axis.XP.rotationDegrees(empty ? 70 : 12 + 48 * open));
            KcRenderTypes.box(out, stack.last(), -0.12f, 0, -0.1f, 0.12f, 0.75f, 0.1f, COPPER, 255);
            stack.popPose();
        }
        stack.popPose();
        if (empty) return;
        stack.pushPose();
        if (arm.thing() == Thing.ANCHOR) {
            turn(stack, at, way);
            anchor(stack, out);
        } else if (arm.thing() == Thing.HOSE) {
            stack.translate(at.x, at.y, at.z);
            boolean sprays = arm.phase() == Phase.ATTACK;
            float yaw = sprays ? arm.hoseYaw(arm.ticks(0)) : arm.aim();
            stack.mulPose(Axis.YP.rotationDegrees(-yaw));
            hose(stack, out);
            if (sprays && arm.ticks(0) < Thing.HOSE.attack - 8) jet(time, (float) at.y, stack, buffers.getBuffer(KcRenderTypes.GLOW));
        } else {
            stack.translate(at.x, at.y, at.z);
            if (arm.thing() == Thing.BELL) bell(stack, out, -1.1f);
            else idol(stack, out);
        }
        stack.popPose();
    }

    private static void anchor(PoseStack stack, VertexConsumer out) {
        KcRenderTypes.box(out, stack.last(), -0.18f, 0, -0.18f, 0.18f, 2.4f, 0.18f, IRON, 255);
        KcRenderTypes.box(out, stack.last(), -0.7f, 0.3f, -0.14f, 0.7f, 0.55f, 0.14f, IRON_DARK, 255);
        KcRenderTypes.box(out, stack.last(), -1.1f, 2.1f, -0.2f, 1.1f, 2.5f, 0.2f, IRON, 255);
        for (int side = -1; side <= 1; side += 2) {
            float a = side * 1.35f, b = side * 0.95f;
            KcRenderTypes.box(out, stack.last(), Math.min(a, b), 1.5f, -0.26f, Math.max(a, b), 2.3f, 0.26f, IRON_DARK, 255);
        }
    }

    private static void bell(PoseStack stack, VertexConsumer out, float y) {
        KcRenderTypes.box(out, stack.last(), -0.2f, y + 1, -0.2f, 0.2f, y + 1.25f, 0.2f, IRON_DARK, 255);
        KcRenderTypes.box(out, stack.last(), -0.45f, y + 0.35f, -0.45f, 0.45f, y + 1, 0.45f, BRASS, 255);
        KcRenderTypes.box(out, stack.last(), -0.65f, y + 0.1f, -0.65f, 0.65f, y + 0.35f, 0.65f, GOLD, 255);
        KcRenderTypes.box(out, stack.last(), -0.14f, y - 0.1f, -0.14f, 0.14f, y + 0.1f, 0.14f, IRON_DARK, 255);
    }

    /** Points along z. */
    private static void hose(PoseStack stack, VertexConsumer out) {
        KcRenderTypes.box(out, stack.last(), -0.3f, -0.3f, -0.5f, 0.3f, 0.3f, 0.3f, IRON_DARK, 255);
        KcRenderTypes.box(out, stack.last(), -0.2f, -0.2f, 0.3f, 0.2f, 0.2f, 1.1f, BRASS, 255);
        KcRenderTypes.box(out, stack.last(), -0.28f, -0.28f, 1.1f, 0.28f, 0.28f, 1.3f, GOLD, 255);
    }

    private static void jet(float time, float high, PoseStack stack, VertexConsumer out) {
        for (int i = 0; i < 13; i++) {
            float z = 1.3f + i, half = 0.15f + 0.19f * i * 0.9f, fall = (high - 0.4f) * i * i / 144f, wave = 0.12f * Mth.sin(time * 1.9f - i);
            KcRenderTypes.box(out, stack.last(), -half, -fall - 0.25f - i * 0.05f + wave, z, half, -fall + 0.25f + i * 0.05f + wave, z + 1, WATER, 170 - 7 * i);
        }
    }

    private static void idol(PoseStack stack, VertexConsumer out) {
        KcRenderTypes.box(out, stack.last(), -0.45f, -0.2f, -0.35f, 0.45f, 0, 0.35f, BRASS, 255);
        KcRenderTypes.box(out, stack.last(), -0.32f, 0, -0.26f, 0.32f, 0.6f, 0.26f, GOLD, 255);
        KcRenderTypes.box(out, stack.last(), -0.42f, 0.6f, -0.36f, 0.42f, 1.2f, 0.36f, GOLD, 255);
        for (int side = -1; side <= 1; side += 2) KcRenderTypes.box(out, stack.last(), side * 0.22f - 0.08f, 0.82f, -0.4f, side * 0.22f + 0.08f, 1, 0.4f, 0x3A2A1E, 255);
        KcRenderTypes.box(out, stack.last(), -0.5f, 1.2f, -0.2f, 0.5f, 1.35f, 0.2f, BRASS, 255);
    }

    /** What it let go, and how long nobody has come back for it. */
    private void lying(CollectorArmEntity arm, float partialTick, PoseStack stack, MultiBufferSource buffers) {
        VertexConsumer out = buffers.getBuffer(KcRenderTypes.SOLID);
        float t = arm.phase() == Phase.LIES ? Math.min(1, arm.ticks(partialTick) / 9) : 1, high = 3.5f * (1 - t * t);
        stack.pushPose();
        stack.translate(0, high, 0);
        stack.mulPose(Axis.YP.rotationDegrees(arm.getId() * 77));
        switch (arm.thing()) {
            case ANCHOR -> {
                stack.translate(0, 0.25, -1.2);
                stack.mulPose(Axis.XP.rotationDegrees(90));
                anchor(stack, out);
            }
            case BELL -> {
                stack.mulPose(Axis.ZP.rotationDegrees(70));
                stack.translate(0.55, 0, 0);
                bell(stack, out, -0.6f);
            }
            case HOSE -> {
                stack.translate(0, 0.3, 0);
                hose(stack, out);
            }
            case IDOL -> {
                stack.mulPose(Axis.ZP.rotationDegrees(80));
                stack.translate(0.4, -0.4, 0);
                idol(stack, out);
            }
        }
        stack.popPose();
        float left = arm.lying(partialTick);
        if (left >= 0) Cues.ring(0, 0.06f, 0, 1.2f + 1.8f * left, 1.5f + 1.8f * left, 0, 230, stack, buffers);
    }

    /** Low enough to jump over. */
    private static void ring(float radius, PoseStack stack, VertexConsumer out) {
        if (radius < 0) return;
        int parts = 56;
        float half = radius * Mth.PI / parts + 0.02f;
        for (int i = 0; i < parts; i++) {
            stack.pushPose();
            stack.mulPose(Axis.YP.rotationDegrees(i * 360f / parts));
            stack.translate(0, 0, radius);
            KcRenderTypes.box(out, stack.last(), -half, 0, -0.22f, half, 0.5f, 0.22f, i % 2 == 0 ? RING : 0x7CC0FF, 255);
            stack.popPose();
        }
    }

    private static void gold(Vec3 at, float falls, PoseStack stack, VertexConsumer out) {
        float high = 12 * (1 - falls * falls);
        for (int i = 0; i < 9; i++) {
            float x = (float) at.x + Mth.sin(i * 2.4f) * 0.35f * (i % 4), z = (float) at.z + Mth.cos(i * 2.4f) * 0.35f * (i % 4), y = (float) at.y + high + (i % 3) * 0.7f;
            KcRenderTypes.box(out, stack.last(), x - 0.18f, y, z - 0.18f, x + 0.18f, y + 0.1f, z + 0.18f, i % 2 == 0 ? GOLD : BRASS, 255);
        }
    }
}
