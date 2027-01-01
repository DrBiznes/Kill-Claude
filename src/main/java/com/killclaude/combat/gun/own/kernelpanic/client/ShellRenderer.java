package com.killclaude.combat.gun.own.kernelpanic.client;

import com.killclaude.combat.gun.own.client.GunModel;
import com.killclaude.combat.gun.own.kernelpanic.KernelPanic;
import com.killclaude.combat.gun.own.kernelpanic.ShellShot;
import com.killclaude.combat.gun.shot.client.ShotRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;

/** A small computer that has given up, its sad blue screen on four sides. It tumbles, and where it lands it swells and shudders until it goes off again. */
final class ShellRenderer extends ShotRenderer<ShellShot> {
    private final GunModel shell = new GunModel(KernelPanic.GUN, "shell");

    ShellRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected boolean small(ShellShot shot) {
        return !shot.down();
    }

    @Override
    protected void draw(ShellShot shot, float age, float partial, PoseStack pose, MultiBufferSource buffers) {
        int argb = 0xFFFFFFFF;
        if (shot.down()) {
            float swell = 1.6f + 0.3f * Mth.sin(age * 2.6f);
            pose.translate(Mth.sin(age * 7) * 0.04f, 0, Mth.cos(age * 9) * 0.04f);
            pose.scale(swell, swell, swell);
            pose.mulPose(Axis.YP.rotationDegrees(180 - entityRenderDispatcher.camera.getYRot()));
            // It turns red on every other beat.
            if ((int) age % 4 < 2) argb = 0xFFFF7A7A;
        } else {
            // As it leaves it is inside the shooter's own eyes, and would fill them.
            if (shot.getPosition(partial).distanceToSqr(entityRenderDispatcher.camera.getPosition()) < 2.2) return;
            pose.mulPose(Axis.YP.rotationDegrees(age * 23));
            pose.mulPose(Axis.XP.rotationDegrees(age * 31));
        }
        shell.draw(pose, buffers, LightTexture.FULL_BRIGHT, argb, null);
    }
}
