package com.killclaude.combat.gun.own.packetstorm.client;

import com.killclaude.combat.gun.own.client.GunModel;
import com.killclaude.combat.gun.own.packetstorm.LetterShot;
import com.killclaude.combat.gun.own.packetstorm.PacketStorm;
import com.killclaude.combat.gun.shot.client.ShotRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;

/** An envelope that flutters, each in its own way, or the parcel of an express delivery. */
final class LetterRenderer extends ShotRenderer<LetterShot> {
    private final GunModel letter = new GunModel(PacketStorm.GUN, "letter"), parcel = new GunModel(PacketStorm.GUN, "parcel");

    LetterRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void draw(LetterShot shot, float age, float partial, PoseStack pose, MultiBufferSource buffers) {
        int own = shot.getId() * 57;
        pose.scale(1.5f, 1.5f, 1.5f);
        if (shot.big()) {
            pose.mulPose(Axis.YP.rotationDegrees(age * 24 + own));
            pose.mulPose(Axis.XP.rotationDegrees(age * 17));
            parcel.draw(pose, buffers, LightTexture.FULL_BRIGHT);
            return;
        }
        pose.mulPose(Axis.YP.rotationDegrees(age * 33 + own));
        pose.mulPose(Axis.XP.rotationDegrees(30 + 35 * Mth.sin(age * 1.7f + own)));
        pose.mulPose(Axis.ZP.rotationDegrees(30 * Mth.cos(age * 1.3f + own)));
        letter.draw(pose, buffers, LightTexture.FULL_BRIGHT);
    }
}
