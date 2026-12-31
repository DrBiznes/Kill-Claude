package com.killclaude.combat.gun.own.shipit.client;

import com.killclaude.combat.gun.shot.OwnShot;
import com.killclaude.combat.gun.shot.client.ShotRenderer;
import com.killclaude.enemy.client.KcRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A white rocket with a nose of our colour, four dark fins and a flame, nose first, that turns about itself as it goes. The hotfixes are the same rocket, smaller. */
final class RocketRenderer<T extends OwnShot> extends ShotRenderer<T> {
    private static final int WHITE = 0xE6ECEE, DARK = 0x2A3038, BRIGHT = 0xD8FFFA;
    /** The nose points at +Z. */
    private static final float[][] BOXES = {
            {-1.5f, -1.5f, -6, 1.5f, 1.5f, 4}, {-1.7f, -1.7f, 1, 1.7f, 1.7f, 2}, {-1.7f, -1.7f, -5, 1.7f, 1.7f, -4.4f},
            {-1, -1, 4, 1, 1, 6}, {-0.5f, -0.5f, 6, 0.5f, 0.5f, 7.5f},
            {-3.6f, -0.3f, -6.5f, 3.6f, 0.3f, -3.5f}, {-0.3f, -3.6f, -6.5f, 0.3f, 3.6f, -3.5f},
            {-1, -1, -7.5f, 1, 1, -6}};
    private static final int[] COLOURS = {WHITE, DARK, TEAL, TEAL, BRIGHT, DARK, DARK, BRIGHT};
    private static final float[] FLAME = {-1.6f, -1.6f, -11, 1.6f, 1.6f, -6};

    private final float size;

    RocketRenderer(EntityRendererProvider.Context context, float size) {
        super(context);
        this.size = size;
    }

    @Override
    protected void draw(T rocket, float age, float partial, PoseStack pose, MultiBufferSource buffers) {
        Vec3 way = rocket.getDeltaMovement();
        if (way.lengthSqr() < 1e-6) return;
        pose.scale(size, size, size);
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(way.x, way.z)));
        pose.mulPose(Axis.XP.rotation((float) -Mth.atan2(way.y, way.horizontalDistance())));
        pose.mulPose(Axis.ZP.rotationDegrees(age * 28));
        boxes(pose, buffers, BOXES, COLOURS);
        box(buffers.getBuffer(KcRenderTypes.GLOW), pose, FLAME, TEAL, 90 + (int) (60 * Mth.sin(age * 3)));
    }
}
