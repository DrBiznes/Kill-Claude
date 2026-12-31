package com.killclaude.combat.gun.own.garbagecollector.client;

import static com.killclaude.combat.gun.own.garbagecollector.GarbageCollectorTuning.*;

import com.killclaude.combat.gun.own.client.GunModel;
import com.killclaude.combat.gun.own.garbagecollector.CubeShot;
import com.killclaude.combat.gun.own.garbagecollector.GarbageCollector;
import com.killclaude.combat.gun.shot.client.ShotRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;

/** The cube tumbles on its way, swells and shivers with what it swallows, and is pressed flat: from the sides, from above, gone. */
final class CubeRenderer extends ShotRenderer<CubeShot> {
    private static final GunModel CUBE = new GunModel(GarbageCollector.GUN, "cube"), BALE = new GunModel(GarbageCollector.GUN, "bale");

    CubeRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected boolean small(CubeShot shot) {
        return !shot.pulls();
    }

    @Override
    protected void draw(CubeShot shot, float age, float partial, PoseStack pose, MultiBufferSource buffers) {
        float size = shot.bale() ? 1.7f : 0.85f, wide = 1, high = 1;
        if (shot.pulls()) {
            float t = shot.pulling(partial), f = Mth.clamp(t / PULL_TICKS, 0, 1);
            size *= 1 + 0.45f * Math.min(f * 1.4f, 1);
            if (t > PULL_TICKS - 5) wide = 0.55f;
            if (t > PULL_TICKS - 2.5f) high = 0.4f;
            pose.mulPose(Axis.YP.rotationDegrees(t * t * 1.6f));
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(t * 3.1f) * 7));
        } else {
            pose.mulPose(Axis.YP.rotationDegrees(age * 13));
            pose.mulPose(Axis.XP.rotationDegrees(age * 29));
        }
        pose.scale(size * wide, size * high, size * wide);
        (shot.bale() ? BALE : CUBE).draw(pose, buffers, LightTexture.FULL_BRIGHT);
    }
}
