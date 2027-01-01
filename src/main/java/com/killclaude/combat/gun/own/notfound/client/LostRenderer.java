package com.killclaude.combat.gun.own.notfound.client;

import com.killclaude.combat.gun.own.client.GunModel;
import com.killclaude.combat.gun.own.notfound.LostShot;
import com.killclaude.combat.gun.own.notfound.NotFound;
import com.killclaude.combat.gun.shot.client.ShotRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;

/** The number itself, which faces you and whose rows slip as it goes. */
final class LostRenderer extends ShotRenderer<LostShot> {
    private final GunModel number = new GunModel(NotFound.GUN, "number");

    LostRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void draw(LostShot shot, float age, float partial, PoseStack pose, MultiBufferSource buffers) {
        if (shot.state() == LostShot.State.GONE || shot.state() == LostShot.State.DELETING) return;
        pose.mulPose(Axis.YP.rotationDegrees(180 - entityRenderDispatcher.camera.getYRot()));
        float size = shot.state() == LostShot.State.BACK ? 1.25f : 0.8f;
        pose.scale(size, size, size);
        number(number, pose, buffers, age, shot.state() == LostShot.State.BACK ? 0.06f : 0.16f);
    }

    /** @param far how far its rows slip, in blocks */
    static void number(GunModel model, PoseStack pose, MultiBufferSource buffers, float age, float far) {
        model.draw(pose, buffers, LightTexture.FULL_BRIGHT, 0xFFFFFFFF, (bone, at) -> {
            if (bone.startsWith("row_")) at.translate(far * Mth.sin((bone.charAt(4) - '0') * 2.4f + (int) (age * 1.5f) * 1.7f), 0, 0);
        });
    }
}
