package com.killclaude.combat.gun.own.ducklauncher.client;

import com.killclaude.combat.gun.own.ducklauncher.DuckShot;
import com.killclaude.combat.gun.shot.client.ShotRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A bath duck, beak first, that tumbles a little and looks where it goes. Its collar is ours, so nobody takes it for an enemy's. */
final class DuckRenderer extends ShotRenderer<DuckShot> {
    private static final int YELLOW = 0xFFD83A, LIGHT = 0xFFE86B, BEAK = 0xF07A28, EYE = 0x1D1A16;
    /** The beak points at +Z. */
    private static final float[][] BOXES = {
            {-3, -3, -4, 3, 1, 3}, {-2, -3.5f, -3, 2, -3, 2}, {-1.5f, 0, -5.5f, 1.5f, 2.5f, -3.5f},
            {-3.6f, -1.8f, -3, -3, 0.6f, 1.5f}, {3, -1.8f, -3, 3.6f, 0.6f, 1.5f},
            {-2.2f, 1, 0, 2.2f, 1.7f, 4}, {-2.3f, 1.7f, 0, 2.3f, 6, 4.4f},
            {-1.5f, 2.6f, 4.4f, 1.5f, 3.6f, 6.4f}, {-2.5f, 4, 2.6f, -2.3f, 5, 3.6f}, {2.3f, 4, 2.6f, 2.5f, 5, 3.6f}};
    private static final int[] COLOURS = {YELLOW, YELLOW, LIGHT, LIGHT, LIGHT, TEAL, YELLOW, BEAK, EYE, EYE};

    DuckRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void draw(DuckShot duck, float age, float partial, PoseStack pose, MultiBufferSource buffers) {
        Vec3 way = duck.getDeltaMovement();
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(way.x, way.z)));
        pose.mulPose(Axis.XP.rotation((float) -Mth.atan2(way.y, way.horizontalDistance()) * 0.6f));
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(age * 0.9f) * 16));
        boxes(pose, buffers, BOXES, COLOURS);
    }
}
