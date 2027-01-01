package com.killclaude.combat.gun.own.shipit.client;

import com.killclaude.combat.gun.own.client.ModelShotRenderer;
import com.killclaude.combat.gun.own.shipit.RocketShot;
import com.killclaude.combat.gun.own.shipit.ShipIt;
import com.killclaude.combat.gun.shot.OwnShot;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;

/** A crate with a nose cone and an engine, or a parcel with the same. Its fire licks, and a big release is bigger. */
final class RocketRenderer<T extends OwnShot> extends ModelShotRenderer<T> {
    private float lick;

    RocketRenderer(EntityRendererProvider.Context context, String model, float size, float spin) {
        super(context, ShipIt.GUN, model, size, spin);
    }

    @Override
    protected void draw(T shot, float age, float partial, PoseStack pose, MultiBufferSource buffers) {
        if (shot.getDeltaMovement().lengthSqr() < 1e-6) return;
        // It starts at the eye, where it would fill the whole view: it grows as it gets away from there.
        float clear = Mth.clamp(((float) entityRenderDispatcher.camera.getPosition().distanceTo(shot.getPosition(partial)) - 1.8f) / 2.5f, 0, 1);
        if (clear <= 0) return;
        pose.scale(clear, clear, clear);
        lick = 1 + 0.35f * Mth.sin(age * 2.7f) + Math.min(1, age / 8) * 0.6f;
        if (shot instanceof RocketShot rocket && rocket.big()) pose.scale(1.5f, 1.5f, 1.5f);
        super.draw(shot, age, partial, pose, buffers);
    }

    @Override
    protected void bend(String bone, PoseStack pose) {
        if (bone.equals("flame")) pose.scale(1.1f - 0.1f * lick, 1.1f - 0.1f * lick, lick);
    }
}
