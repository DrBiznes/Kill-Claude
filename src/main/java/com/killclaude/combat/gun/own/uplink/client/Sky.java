package com.killclaude.combat.gun.own.uplink.client;

import com.killclaude.combat.gun.own.client.GunDraw;
import com.killclaude.combat.gun.own.client.GunModel;
import com.killclaude.combat.gun.own.uplink.Uplink;
import com.killclaude.enemy.client.KcRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The satellite and its light. The pose always stands where the light meets the floor. */
final class Sky {
    private Sky() {}

    /** Where the satellite hangs over the floor: as high as whoever looks still has it in view, so lower from close by. Under a ceiling it comes as low as it has to. */
    private static final float HIGH = 13, LOW = 4.2f, SIZE = 2.2f, LENS = 0.5f * SIZE;
    static final int WHITE = 0xF2FCFF, BLUE = 0x74BCFF, DEEP = 0x2E68F0, SHINE = 0x3E78FF;

    private static final GunModel SATELLITE = new GunModel(Uplink.GUN, "satellite");
    private static final ResourceLocation STREAKS = GunDraw.texture(Uplink.GUN, "streaks"), GROUND = GunDraw.texture(Uplink.GUN, "ground"), SOFT = GunDraw.kit("soft"), RING = GunDraw.kit("ring");

    static float height(Level level, Vec3 foot, Entity whose) {
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(), from = foot.add(0, 1.5, 0);
        float seen = Mth.clamp((float) (eye.y - foot.y + 0.52 * eye.subtract(foot).horizontalDistance()) - 1.4f, LOW, HIGH);
        HitResult roof = level.clip(new ClipContext(from, from.add(0, seen + 1, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, whose));
        return roof.getType() == HitResult.Type.MISS ? seen : Mth.clamp((float) (roof.getLocation().y - foot.y) - 2, LOW, seen);
    }

    /**
     * @param there 0 far up and folded, 1 at its place
     * @param open  how far its wings are out and its claws apart
     */
    static void satellite(PoseStack pose, MultiBufferSource buffers, float high, float age, float there, float open) {
        pose.pushPose();
        pose.translate(0, high + (1 - there) * (1 - there) * 34 + 0.15 * Mth.sin(age * 0.18f), 0);
        pose.mulPose(Axis.YP.rotationDegrees(age * 2.2f + (1 - there) * 200));
        pose.mulPose(Axis.ZP.rotationDegrees(5 * Mth.sin(age * 0.13f)));
        pose.scale(SIZE, SIZE, SIZE);
        SATELLITE.draw(pose, buffers, LightTexture.FULL_BRIGHT, 0xFFFFFFFF, (bone, at) -> {
            // Folded, the wings lie zigzag against its sides.
            if (bone.startsWith("right_")) at.mulPose(Axis.ZP.rotationDegrees((bone.endsWith("0") ? -86 : bone.endsWith("1") ? 172 : -172) * (1 - open)));
            else if (bone.startsWith("left_")) at.mulPose(Axis.ZP.rotationDegrees((bone.endsWith("0") ? 86 : bone.endsWith("1") ? -172 : 172) * (1 - open)));
            else if (bone.startsWith("claw_")) {
                at.mulPose(Axis.YP.rotationDegrees(120 * (bone.charAt(5) - '0')));
                at.mulPose(Axis.XP.rotationDegrees(-34 * open));
                at.mulPose(Axis.YP.rotationDegrees(-120 * (bone.charAt(5) - '0')));
            }
        });
        pose.popPose();
    }

    /**
     * The light: a white core, a shell of threads that run down, a wide haze, and rings that fall.
     *
     * @param radius of the shell at the floor
     * @param part   how much of it is there, 0 to 1: it opens from its middle
     */
    static void light(PoseStack pose, MultiBufferSource buffers, float high, float radius, float part, float age) {
        if (part <= 0) return;
        float top = high - LENS, beat = 1 + 0.10f * Mth.sin(age * 1.57f), flow = age * 0.16f;
        VertexConsumer solid = buffers.getBuffer(KcRenderTypes.SOLID);
        for (int i = 0; i < 2; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(age * 8 + i * 45));
            float half = 0.13f * radius * part * beat;
            KcRenderTypes.box(solid, pose.last(), -half, 0, -half, half, top, half, WHITE, 255);
            pose.popPose();
        }
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-age * 3));
        // The colour first, or on a pale floor it would all go white.
        VertexConsumer cover = GunDraw.solid(buffers, STREAKS);
        cone(pose, cover, 0.35f * radius * part * beat, 0.13f * radius, top, flow * 1.7f, 2, (int) (190 * part) << 24 | BLUE);
        cone(pose, cover, radius * part, 0.24f * radius, top, flow, 3, (int) (120 * part) << 24 | DEEP);
        VertexConsumer lit = GunDraw.lit(buffers, STREAKS);
        cone(pose, lit, 0.62f * radius * part * beat, 0.2f * radius, top, flow * 1.3f, 2, (int) (150 * part) << 24 | SHINE);
        pose.popPose();
        for (int i = 0; i < 4; i++) {
            float down = (age * 0.09f + i / 4f) % 1, wide = Mth.lerp(down, 0.24f, 1) * radius * 2.35f * part;
            pose.pushPose();
            pose.translate(0, top * (1 - down), 0);
            GunDraw.floor(pose, GunDraw.solid(buffers, RING), wide, (int) (200 * part * (0.3f + 0.7f * down)) << 24 | 0xA8E8FF);
            pose.popPose();
        }
    }

    /** The finder on the floor, and the glow in it. */
    static void ground(PoseStack pose, MultiBufferSource buffers, float radius, float turned, float alpha, float glow) {
        pose.pushPose();
        pose.translate(0, 0.06, 0);
        if (glow > 0) GunDraw.floor(pose, GunDraw.solid(buffers, SOFT), radius * 3.2f, (int) (230 * glow) << 24 | BLUE);
        pose.translate(0, 0.02, 0);
        pose.mulPose(Axis.YP.rotationDegrees(turned));
        GunDraw.floor(pose, GunDraw.solid(buffers, GROUND), radius * 2.15f, (int) (255 * alpha) << 24 | 0x2A9CFF);
        pose.popPose();
    }

    /** Twelve sides, wider at the foot. The picture goes once round every four of them and runs down. */
    private static void cone(PoseStack pose, VertexConsumer to, float foot, float neck, float high, float flow, float along, int argb) {
        PoseStack.Pose p = pose.last();
        for (int i = 0; i < 12; i++) {
            float a = i * Mth.TWO_PI / 12, b = (i + 1) * Mth.TWO_PI / 12, u = i % 4 / 4f, v0 = -flow, v1 = along - flow;
            corner(to, p, Mth.cos(a) * neck, high, Mth.sin(a) * neck, u, v0, argb);
            corner(to, p, Mth.cos(b) * neck, high, Mth.sin(b) * neck, u + 0.25f, v0, argb);
            corner(to, p, Mth.cos(b) * foot, 0, Mth.sin(b) * foot, u + 0.25f, v1, argb);
            corner(to, p, Mth.cos(a) * foot, 0, Mth.sin(a) * foot, u, v1, argb);
        }
    }

    private static void corner(VertexConsumer to, PoseStack.Pose p, float x, float y, float z, float u, float v, int argb) {
        to.addVertex(p, x, y, z).setColor(argb).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0, 1, 0);
    }
}
