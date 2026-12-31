package com.killclaude.combat.gun.own.kernelpanic.client;

import com.killclaude.combat.gun.own.kernelpanic.ShellShot;
import com.killclaude.combat.gun.shot.client.ShotRenderer;
import com.killclaude.enemy.client.KcRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;

/** A small computer that has given up: a dark case, a screen of our colour on two sides, and a sad face on each. It tumbles, and where it lands it swells and flickers until it goes off again. */
final class ShellRenderer extends ShotRenderer<ShellShot> {
    private static final int CASE = 0x2A3038, FACE = 0x07332F;
    private static final float[][] BOXES = {
            {-3, -3, -3, 3, 3, 3},
            {-2.4f, -2.4f, -3.3f, 2.4f, 2.4f, -3}, {-2.4f, -2.4f, 3, 2.4f, 2.4f, 3.3f},
            // Eyes and a mouth that turns down, front and back.
            {-1.4f, 0.5f, -3.5f, -0.6f, 1.4f, -3.3f}, {0.6f, 0.5f, -3.5f, 1.4f, 1.4f, -3.3f}, {-1, -1, -3.5f, 1, -0.5f, -3.3f}, {-1.6f, -1.6f, -3.5f, -1, -1, -3.3f}, {1, -1.6f, -3.5f, 1.6f, -1, -3.3f},
            {-1.4f, 0.5f, 3.3f, -0.6f, 1.4f, 3.5f}, {0.6f, 0.5f, 3.3f, 1.4f, 1.4f, 3.5f}, {-1, -1, 3.3f, 1, -0.5f, 3.5f}, {-1.6f, -1.6f, 3.3f, -1, -1, 3.5f}, {1, -1.6f, 3.3f, 1.6f, -1, 3.5f}};
    private static final int[] COLOURS = {CASE, TEAL, TEAL, FACE, FACE, FACE, FACE, FACE, FACE, FACE, FACE, FACE, FACE};
    private static final float[] SHELL = {-4, -4, -4, 4, 4, 4};

    ShellRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected boolean small(ShellShot shot) {
        return !shot.down();
    }

    @Override
    protected void draw(ShellShot shot, float age, float partial, PoseStack pose, MultiBufferSource buffers) {
        if (shot.down()) {
            float swell = 1.5f + 0.35f * Mth.sin(age * 2.6f);
            pose.scale(swell, swell, swell);
            pose.mulPose(Axis.YP.rotationDegrees(180 - entityRenderDispatcher.camera.getYRot()));
        } else {
            pose.mulPose(Axis.YP.rotationDegrees(age * 23));
            pose.mulPose(Axis.XP.rotationDegrees(age * 31));
        }
        boxes(pose, buffers, BOXES, COLOURS);
        if (shot.down()) box(buffers.getBuffer(KcRenderTypes.GLOW), pose, SHELL, TEAL, (int) age % 2 == 0 ? 110 : 40);
    }
}
