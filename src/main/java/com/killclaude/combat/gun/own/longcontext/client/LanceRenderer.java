package com.killclaude.combat.gun.own.longcontext.client;

import com.killclaude.combat.gun.own.client.ModelShotRenderer;
import com.killclaude.combat.gun.own.longcontext.LanceShot;
import com.killclaude.combat.gun.own.longcontext.LongContext;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.phys.Vec3;

/** The pen, and behind it as many links as it has gone through people. */
final class LanceRenderer extends ModelShotRenderer<LanceShot> {
    LanceRenderer(EntityRendererProvider.Context context) {
        super(context, LongContext.GUN, "nib", 1, 0);
    }

    @Override
    public boolean shouldRender(LanceShot shot, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    protected void draw(LanceShot shot, float age, float partial, PoseStack pose, MultiBufferSource buffers) {
        Vec3 way = shot.getDeltaMovement();
        if (way.lengthSqr() < 1e-6) return;
        ahead(pose, way);
        LongContextClient.lance(pose, buffers, shot.read(), age * 25);
    }
}
