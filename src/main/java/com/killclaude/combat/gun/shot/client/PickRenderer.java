package com.killclaude.combat.gun.shot.client;

import com.killclaude.combat.thrown.PickShot;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A thin steel pick with a line of light down it, two cherries at its end. */
final class PickRenderer extends ShotRenderer<PickShot> {
    private static final int STEEL = 0xC9D3DC, DARK = 0x4A5364, CHERRY = 0xD2323E, SHINE = 0xFF8A8A, STEM = 0x4F8A3C;
    /** The point is at +Z. */
    private static final float[][] BOXES = {
            {-0.5f, -0.5f, 3, 0.5f, 0.5f, 7}, {-0.9f, -0.9f, -3, 0.9f, 0.9f, 3}, {-0.4f, 0.9f, -3, 0.4f, 1.3f, 5}, {-1.4f, -1.4f, -4, 1.4f, 1.4f, -3},
            {-0.3f, -0.3f, -6, 0.3f, 0.3f, -4}, {-2.6f, -1.6f, -8.6f, -0.2f, 0.8f, -6}, {0.2f, -0.9f, -8.9f, 2.6f, 1.5f, -6.3f}, {-2.2f, 0.8f, -7.6f, -1.4f, 1, -6.8f}, {0.8f, 1.5f, -8, 1.6f, 1.7f, -7.2f}};
    private static final int[] COLOURS = {STEEL, STEEL, TEAL, DARK, STEM, CHERRY, CHERRY, SHINE, SHINE};

    PickRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void draw(PickShot pick, float age, float partial, PoseStack pose, MultiBufferSource buffers) {
        along(pose, pick.getDeltaMovement());
        boxes(pose, buffers, BOXES, COLOURS);
    }

    /** Turns what points at +Z that way. */
    static void along(PoseStack pose, Vec3 way) {
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(way.x, way.z)));
        pose.mulPose(Axis.XP.rotation((float) -Mth.atan2(way.y, way.horizontalDistance())));
    }
}
