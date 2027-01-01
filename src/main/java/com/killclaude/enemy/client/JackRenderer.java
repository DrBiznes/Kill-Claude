package com.killclaude.enemy.client;

import com.killclaude.enemy.boss.JackEntity;
import com.killclaude.enemy.boss.JackEntity.Cue;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;

/**
 * Jack, a teal ring round the crate to throw at him, and what a rally needs: how many hits are left, the crate that comes back with a ring
 * that closes in on it, where that comes down, and the time left to throw it.
 */
public class JackRenderer extends BossRenderer<JackEntity> {
    /** The last second and a bit of the clock. */
    private static final int HURRY = 0xF0714C, EMPTY = 0x101418;
    private static final int TEAL = Cues.R << 16 | Cues.G << 8 | Cues.B;
    /** From here the crate can be caught (PhysicsTuning.CATCH_RANGE). */
    private static final double NEAR = 5;

    public JackRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, id, shadowRadius);
    }

    /** His crates are looked at with him out of the picture. */
    @Override
    public boolean shouldRender(JackEntity boss, Frustum frustum, double x, double y, double z) {
        return !boss.waits() && (boss.distanceToSqr(x, y, z) < 48 * 48 || super.shouldRender(boss, frustum, x, y, z));
    }

    /** His box runs on wheels once the steel is off its corners. */
    @Override
    public void preRender(PoseStack pose, JackEntity boss, BakedGeoModel model, @Nullable MultiBufferSource buffers, @Nullable VertexConsumer buffer,
            boolean isReRender, float partialTick, int light, int overlay, int colour) {
        model.getBone("wheels").ifPresent(bone -> bone.setHidden(boss.piecesLost() < 2));
        super.preRender(pose, boss, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
    }

    @Override
    public void render(JackEntity boss, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(boss, yaw, partialTick, pose, buffers, light);
        float time = boss.tickCount + partialTick;
        Cue cue = boss.shownCue();
        if (cue != Cue.NONE && cue != Cue.WAIT) board(boss, cue, time, partialTick, pose, buffers);
        if (boss.rally() != JackEntity.Rally.NONE) rally(boss, cue, time, partialTick, pose, buffers);
        Vec3 crate = boss.crateToThrow();
        if (cue != Cue.THROW || crate == null) return;
        Vec3 at = crate.subtract(boss.getPosition(partialTick));
        float beat = 0.5f + 0.5f * Mth.sin(time * 0.35f);
        Cues.ring((float) at.x, (float) at.y - 0.44f, (float) at.z, 1f, 1.25f + 0.2f * beat, 0, 255, pose, buffers);
        // Right in front of you it would cover everything.
        if (entityRenderDispatcher.camera.getPosition().distanceToSqr(crate) < 5 * 5) return;
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        Cues.words(cue.text(), true, time, 1.5, pose, buffers, entityRenderDispatcher, getFont());
        pose.popPose();
    }

    /** Over him, and always in front of him: what to do, the time left, and one square for every hit it takes, full for those he has had. */
    private void board(JackEntity boss, Cue cue, float time, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        int all = boss.hitsNeeded(), had = boss.hits();
        // The crate hangs over his head while he winds up.
        Vec3 at = new Vec3(0, cue == Cue.READY ? 6.3 : 5, 0);
        Vec3 way = entityRenderDispatcher.camera.getPosition().subtract(boss.getPosition(partialTick)).subtract(at);
        facing(at.add(way.normalize().scale(Math.min(2.6, way.length() / 2))), 1, pose);
        VertexConsumer out = buffers.getBuffer(KcRenderTypes.GLOW);
        for (int i = 0; i < all; i++) {
            float x = (i - (all - 1) / 2f) * 0.55f;
            square(out, pose, x - 0.23f, 0, x + 0.23f, 0.46f, EMPTY, 190);
            square(out, pose, x - 0.16f, 0.07f, x + 0.16f, 0.39f, i < had ? TEAL : 0x56605E, 255);
        }
        if (cue == Cue.BACK) bar(boss, -1, -0.36f, 2, out, pose);
        if (cue == Cue.READY || cue == Cue.BACK || cue == Cue.AGAIN) {
            pose.translate(0, 0.95, 0);
            Cues.words(cue.text(), cue == Cue.BACK, time, pose, buffers, getFont());
        }
        pose.popPose();
    }

    private void rally(JackEntity boss, Cue cue, float time, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        JackEntity.Rally now = boss.rally();
        Vec3 here = boss.getPosition(partialTick), camera = entityRenderDispatcher.camera.getPosition();
        Vec3 crate = boss.rallyCrate(partialTick);
        if (now == JackEntity.Rally.CAUGHT || now == JackEntity.Rally.FLIES) {
            Vec3 spot = boss.returnSpot().subtract(here);
            float beat = 0.5f + 0.5f * Mth.sin(time * 0.5f);
            Cues.ring((float) spot.x, (float) spot.y + 0.06f, (float) spot.z, 0.85f, 1.1f + 0.15f * beat, 0, 200, pose, buffers);
        }
        // The clock once more where whoever holds it looks anyway: small, on top of the crate.
        if (now == JackEntity.Rally.HELD && crate != null) {
            facing(crate.subtract(here).add(0, 0.78, 0), 1, pose);
            bar(boss, -0.5f, 0, 1, buffers.getBuffer(KcRenderTypes.GLOW), pose);
            pose.popPose();
        }
        if (now != JackEntity.Rally.FLIES || crate == null) return;
        boolean near = crate.distanceToSqr(camera) < NEAR * NEAR;
        // It closes in as the crate does.
        double left = crate.distanceTo(boss.returnSpot().add(0, 1.3, 0));
        float inner = 0.85f + 0.14f * (float) Math.min(left, 14);
        facing(crate.subtract(here), 1, pose);
        round(buffers.getBuffer(KcRenderTypes.GLOW), pose, inner, inner + (near ? 0.2f : 0.12f), near ? 0xFFFFFF : TEAL);
        pose.popPose();
        float small = (float) Mth.clamp(crate.distanceTo(camera) / 9, 0.3, 1);
        pose.pushPose();
        pose.translate(crate.x - here.x, crate.y - here.y, crate.z - here.z);
        pose.scale(small, small, small);
        Cues.words(cue.text(), true, time, 1.1 / small + 0.5, pose, buffers, entityRenderDispatcher, getFont());
        pose.popPose();
    }

    /** The time left to throw it: a bar that runs out, red at the end. */
    private static void bar(JackEntity boss, float x, float y, float wide, VertexConsumer out, PoseStack pose) {
        float high = 0.06f + wide * 0.06f;
        square(out, pose, x - 0.04f, y - 0.04f, x + wide + 0.04f, y + high + 0.04f, EMPTY, 200);
        square(out, pose, x, y, x + wide * boss.clockLeft(), y + high, boss.clock() < 25 ? HURRY : TEAL, 255);
    }

    /** Into a space that lies flat to the camera there, x to the right and y up. To be popped. */
    private void facing(Vec3 at, float scale, PoseStack pose) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.scale(scale, scale, scale);
    }

    private static void square(VertexConsumer out, PoseStack pose, float x0, float y0, float x1, float y1, int rgb, int alpha) {
        KcRenderTypes.quad(out, pose.last(), x0, y0, 0, x1, y0, 0, x1, y1, 0, x0, y1, 0, rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, alpha);
    }

    private static void round(VertexConsumer out, PoseStack pose, float inner, float outer, int rgb) {
        int sides = 24;
        for (int i = 0; i < sides; i++) {
            float a = Mth.TWO_PI * i / sides, b = Mth.TWO_PI * (i + 1) / sides;
            float ca = Mth.cos(a), sa = Mth.sin(a), cb = Mth.cos(b), sb = Mth.sin(b);
            KcRenderTypes.quad(out, pose.last(), ca * inner, sa * inner, 0, ca * outer, sa * outer, 0, cb * outer, sb * outer, 0, cb * inner, sb * inner, 0,
                    rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, 235);
        }
    }
}
