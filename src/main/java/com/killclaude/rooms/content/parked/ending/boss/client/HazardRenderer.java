package com.killclaude.rooms.content.parked.ending.boss.client;

import com.killclaude.rooms.content.parked.ending.boss.HazardEntity;
import com.killclaude.rooms.content.parked.ending.boss.LastTown;
import com.killclaude.rooms.content.parked.ending.boss.HazardEntity.Falls;
import com.killclaude.rooms.content.parked.ending.boss.HazardEntity.Sweeps;
import com.killclaude.enemy.client.KcRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** White is where something will be, red is where it hurts. */
public final class HazardRenderer extends EntityRenderer<HazardEntity> {
    private static final int ROUND = 48;
    private static final int[] WHITE = {245, 246, 250}, RED = {255, 62, 48};
    /** Over the floor, so that it is not lost in it. */
    private static final float UP = 0.06f;

    public HazardRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(HazardEntity hazard) {
        return InventoryMenu.BLOCK_ATLAS;
    }

    @Override
    public void render(HazardEntity hazard, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = hazard.tickCount + partialTick;
        pose.pushPose();
        switch (hazard.kind()) {
            case STRIP -> strip(hazard, age, pose, buffers);
            case RING -> ring(hazard, age, pose, buffers);
            case DISC -> disc(hazard, age, pose, buffers, light);
            case SQUARES -> squares(hazard, age, pose, buffers);
            case BEAM -> beam(hazard, age, pose, buffers);
        }
        pose.popPose();
    }

    private static void flat(VertexConsumer out, PoseStack pose, float x0, float z0, float x1, float z1, float y, int[] rgb, int alpha) {
        KcRenderTypes.quad(out, pose.last(), x0, y, z0, x0, y, z1, x1, y, z1, x1, y, z0, rgb[0], rgb[1], rgb[2], alpha);
    }

    /** It lies along z, from where the thing hangs to where its end comes down. */
    private static void strip(HazardEntity hazard, float age, PoseStack pose, MultiBufferSource buffers) {
        float length = hazard.a().x, half = hazard.a().y / 2, full = length * Mth.clamp(age / hazard.a().z, 0, 1);
        pose.mulPose(Axis.YP.rotationDegrees(-hazard.getYRot()));
        VertexConsumer out = buffers.getBuffer(KcRenderTypes.FLOOR);
        flat(out, pose, -half, 0, half, length, UP, WHITE, 70);
        flat(out, pose, -half, 0, half, full, UP + 0.01f, WHITE, 150);
        for (int side = -1; side <= 1; side += 2) flat(out, pose, side * half - 0.12f, 0, side * half + 0.12f, length, UP + 0.02f, WHITE, 255);
        flat(out, pose, -half, length - 0.12f, half, length + 0.12f, UP + 0.02f, WHITE, 255);
    }

    private static void circle(VertexConsumer out, PoseStack pose, float inner, float outer, float y, int[] rgb, int alpha) {
        for (int i = 0; i < ROUND; i++) {
            float a = Mth.TWO_PI * i / ROUND, b = Mth.TWO_PI * (i + 1) / ROUND;
            float ca = Mth.cos(a), sa = Mth.sin(a), cb = Mth.cos(b), sb = Mth.sin(b);
            KcRenderTypes.quad(out, pose.last(), ca * inner, y, sa * inner, ca * outer, y, sa * outer, cb * outer, y, sb * outer, cb * inner, y, sb * inner, rgb[0], rgb[1], rgb[2], alpha);
        }
    }

    /** A low wall on its way out. */
    private static void ring(HazardEntity hazard, float age, PoseStack pose, MultiBufferSource buffers) {
        float r = (float) hazard.ring(age), high = 0.75f;
        circle(buffers.getBuffer(KcRenderTypes.FLOOR), pose, Math.max(0, r - 1.2f), r + 0.4f, UP, RED, 110);
        VertexConsumer out = buffers.getBuffer(KcRenderTypes.GLOW);
        for (int i = 0; i < ROUND * 2; i++) {
            float a = Mth.PI * i / ROUND, b = Mth.PI * (i + 1) / ROUND;
            float ca = Mth.cos(a) * r, sa = Mth.sin(a) * r, cb = Mth.cos(b) * r, sb = Mth.sin(b) * r;
            KcRenderTypes.quad(out, pose.last(), ca, 0, sa, ca, high, sa, cb, high, sb, cb, 0, sb, RED[0], RED[1], RED[2], 150);
            KcRenderTypes.quad(out, pose.last(), ca, high - 0.12f, sa, ca, high, sa, cb, high, sb, cb, high - 0.12f, sb, 255, 235, 225, 240);
        }
    }

    private static void disc(HazardEntity hazard, float age, PoseStack pose, MultiBufferSource buffers, int light) {
        float r = hazard.a().x, delay = hazard.a().y, full = Mth.clamp(age / delay, 0, 1);
        Falls falls = Falls.values()[(int) hazard.a().z];
        VertexConsumer out = buffers.getBuffer(KcRenderTypes.FLOOR);
        if (age > delay) {
            circle(out, pose, 0, r + (age - delay) * 0.2f, UP, RED, 130);
            return;
        }
        circle(out, pose, 0, r, UP, WHITE, 70);
        circle(out, pose, 0, r * full, UP + 0.01f, WHITE, 140);
        circle(out, pose, r - 0.18f, r, UP + 0.02f, WHITE, 255);
        float up = hazard.fall(age);
        if (up < 0 || falls == Falls.FIST || falls == Falls.DELETE) return;
        if (falls == Falls.CRATE) box(LastTown.CRATE, 0, up + 1, 0, 2, 2, 2, pose, buffers, light);
        else box(Blocks.LIGHT_GRAY_CONCRETE, 0, up + 0.4f, 0, r * 1.5f, 0.8f, r * 1.5f, pose, buffers, light);
    }

    private static void squares(HazardEntity hazard, float age, PoseStack pose, MultiBufferSource buffers) {
        float size = hazard.a().x, far = hazard.a().y, warn = hazard.b().x;
        boolean fire = age >= warn;
        float beat = fire ? 1 : 0.5f + 0.5f * Mth.sin(age * (0.25f + age / warn * 0.35f));
        VertexConsumer out = buffers.getBuffer(KcRenderTypes.FLOOR);
        int n = Mth.ceil(far / size);
        for (int column = -n; column < n; column++) {
            for (int row = -n; row < n; row++) {
                if (!hazard.burns(column, row) || Math.hypot((column + 0.5) * size, (row + 0.5) * size) > far) continue;
                flat(out, pose, column * size + 0.06f, row * size + 0.06f, (column + 1) * size - 0.06f, (row + 1) * size - 0.06f, UP, RED, fire ? 210 : (int) (60 + 90 * beat));
            }
        }
        if (!fire) return;
        VertexConsumer glow = buffers.getBuffer(KcRenderTypes.GLOW);
        for (int column = -n; column < n; column++) {
            for (int row = -n; row < n; row++) {
                if (!hazard.burns(column, row) || Math.hypot((column + 0.5) * size, (row + 0.5) * size) > far) continue;
                for (int i = 0; i < 6; i++) {
                    float x = (column + 0.15f + 0.7f * Mth.frac(i * 0.618f + column * 0.37f)) * size, z = (row + 0.15f + 0.7f * Mth.frac(i * 0.414f + row * 0.53f)) * size;
                    float high = 0.5f + 0.5f * Mth.abs(Mth.sin(age * 0.6f + i * 1.7f + column));
                    KcRenderTypes.box(glow, pose.last(), x - 0.12f, 0, z - 0.12f, x + 0.12f, high, z + 0.12f, 0xFF7A30, 170);
                }
            }
        }
    }

    private static void beam(HazardEntity hazard, float age, PoseStack pose, MultiBufferSource buffers) {
        float now = hazard.beam(age), high = hazard.a().y;
        boolean hand = (int) hazard.b().z == Sweeps.HAND.ordinal();
        float from = (float) HazardEntity.BEAM_FROM, to = hand ? hazard.a().x : (float) hazard.reach(now, 0.6);
        pose.mulPose(Axis.YP.rotationDegrees(-now));
        VertexConsumer glow = buffers.getBuffer(KcRenderTypes.GLOW);
        if (hand) {
            KcRenderTypes.box(glow, pose.last(), -0.5f, 0, 2, 0.5f, high - 0.2f, to, 0xF5F6FA, 110);
            KcRenderTypes.box(glow, pose.last(), -0.55f, high - 0.35f, 2, 0.55f, high - 0.2f, to, 0xFF3E30, 220);
            return;
        }
        // From his eye down to the floor, and then along it.
        Vec3 eye = new Vec3(0, 17.8, 4.5);
        float w = 0.16f;
        KcRenderTypes.quad(glow, pose.last(), -w, (float) eye.y, (float) eye.z, w, (float) eye.y, (float) eye.z, w, 0.6f, from, -w, 0.6f, from, 255, 120, 105, 200);
        KcRenderTypes.quad(glow, pose.last(), 0, (float) eye.y - w, (float) eye.z, 0, (float) eye.y + w, (float) eye.z, 0, 0.6f + w, from, 0, 0.6f - w, from, 255, 120, 105, 200);
        KcRenderTypes.box(glow, pose.last(), -0.3f, 0.25f, from, 0.3f, 0.85f, to, 0xFF3E30, 130);
        KcRenderTypes.box(glow, pose.last(), -0.12f, 0.43f, from, 0.12f, 0.67f, to, 0xFFE8E0, 255);
        flat(buffers.getBuffer(KcRenderTypes.FLOOR), pose, -0.9f, from, 0.9f, to, UP, RED, 120);
    }

    /** One block's texture on a box of any size round a point. */
    private static void box(Block block, float x, float y, float z, float w, float h, float d, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(x - w / 2, y - h / 2, z - d / 2);
        pose.scale(w, h, d);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(block.defaultBlockState(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
