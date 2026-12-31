package com.killclaude.combat.gun.own.fullstop.client;

import static com.killclaude.combat.gun.own.fullstop.FullStopTuning.*;

import com.killclaude.combat.gun.own.client.GunDraw;
import com.killclaude.combat.gun.own.client.GunModel;
import com.killclaude.combat.gun.own.fullstop.FullStop;
import com.killclaude.combat.gun.own.fullstop.PeriodShot;
import com.killclaude.combat.gun.shot.client.ShotRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** The period: a dot, then a ball over somebody's head with a white rim, as if cut out of a page, then flat, then a blot. */
final class PeriodRenderer extends ShotRenderer<PeriodShot> {
    private static final GunModel BALL = new GunModel(FullStop.GUN, "period");
    private static final float DOT = 0.32f;

    PeriodRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected boolean small(PeriodShot shot) {
        return shot.over() < 0;
    }

    @Override
    protected void draw(PeriodShot shot, float age, float partial, PoseStack pose, MultiBufferSource buffers) {
        if (shot.over() < 0) {
            ball(pose, buffers, DOT, 1, 1);
            return;
        }
        Entity on = shot.level().getEntity(shot.over());
        float wide = on == null ? 1.4f : Mth.clamp(on.getBbWidth() * 1.35f, 1.3f, 2.8f), tall = on == null ? 1.6f : on.getBbHeight();
        if (!shot.down()) {
            float f = Mth.clamp(shot.falling(partial) / SLAM_TICKS, 0, 1);
            // It hangs there for a moment, long enough to be read, and is down at once.
            float high = (float) (tall + SLAM_HEIGHT) * (1 - f * f * f) + wide * 0.4f, size = wide * Math.min(1, 0.35f + f * 1.6f);
            pose.pushPose();
            pose.translate(0, 0.03, 0);
            GunDraw.floor(pose, GunDraw.solid(buffers, GunDraw.kit("soft")), wide * (0.8f + 1.2f * f), Mth.ceil(200 * f) << 24);
            pose.popPose();
            pose.translate(0, high, 0);
            ball(pose, buffers, size, 1, 1 + 0.35f * f * f);
            return;
        }
        float t = shot.lying(partial), fade = Mth.clamp((SLAM_SHOWN - t) / 7, 0, 1);
        pose.pushPose();
        pose.translate(0, 0.05, 0);
        GunDraw.floor(pose, GunDraw.solid(buffers, GunDraw.texture(FullStop.GUN, "splat")), (float) PUNCTUATION_RADIUS * 1.7f * Math.min(1, 0.45f + t * 0.3f), Mth.ceil(255 * fade) << 24 | 0xFFFFFF);
        pose.popPose();
        // Flat as it lands, up again, and then it sinks into its own blot.
        float squash = t < 5 ? 0.3f + 0.5f * Mth.sin(t / 5 * Mth.PI * 0.75f) : 0.65f * Math.max(0, 1 - (t - 5) / 4);
        if (squash <= 0.02f) return;
        pose.translate(0, wide * squash * 0.45, 0);
        ball(pose, buffers, wide, 1.35f - squash * 0.35f, squash);
    }

    private void ball(PoseStack pose, MultiBufferSource buffers, float size, float wide, float high) {
        pose.pushPose();
        pose.scale(wide, high, wide);
        Vec3 away = Vec3.directionFromRotation(entityRenderDispatcher.camera.getXRot(), entityRenderDispatcher.camera.getYRot()).scale(0.05);
        pose.pushPose();
        pose.translate(away.x, away.y, away.z);
        GunDraw.billboard(pose, GunDraw.solid(buffers, GunDraw.texture(FullStop.GUN, "rim")), entityRenderDispatcher.camera, size * 1.16f, 0, 0xFFF4F0E4, 0, 1);
        pose.popPose();
        pose.scale(size, size, size);
        BALL.draw(pose, buffers, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    /** The entity stands at somebody's feet, what one sees hangs over them. */
    @Override
    public boolean shouldRender(PeriodShot shot, Frustum frustum, double x, double y, double z) {
        return true;
    }
}
