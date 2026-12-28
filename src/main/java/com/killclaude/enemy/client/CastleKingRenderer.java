package com.killclaude.enemy.client;

import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.boss.CastleKingEntity;
import com.killclaude.enemy.boss.CastleKingEntity.Cue;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;

/** The King of the Castle, the buckets it turns out its towers with, and the ring of its crown at the height of one's own head. */
public class CastleKingRenderer extends BossRenderer<CastleKingEntity> {
    private static final int BUCKET = 0xC9663A, RIM = 0xE39A55, CROWN = 0xF2B53C, POINT = 0xFFE7A6;
    private static final int POINTS = 48;

    public CastleKingRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, id, shadowRadius);
    }

    /** What it does happens all over the arena, also behind one's back. */
    @Override
    public boolean shouldRender(CastleKingEntity boss, Frustum frustum, double x, double y, double z) {
        return !boss.waits() && (boss.distanceToSqr(x, y, z) < 64 * 64 || super.shouldRender(boss, frustum, x, y, z));
    }

    /** Its crown is out there as a ring until the last of them has gone by. */
    @Override
    public void preRender(PoseStack pose, CastleKingEntity boss, BakedGeoModel model, @Nullable MultiBufferSource buffers, @Nullable VertexConsumer buffer,
            boolean isReRender, float partialTick, int light, int overlay, int colour) {
        boolean thrown = !boss.bowsOut(partialTick).isEmpty();
        model.getBone("crown").ifPresent(bone -> bone.setHidden(thrown));
        super.preRender(pose, boss, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
    }

    @Override
    public void render(CastleKingEntity boss, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(boss, yaw, partialTick, pose, buffers, light);
        Vec3 here = boss.getPosition(partialTick);
        VertexConsumer solid = buffers.getBuffer(KcRenderTypes.SOLID);
        float down = boss.getEnemyState() == EnemyState.TELEGRAPH ? boss.telegraphProgress(partialTick) : 1;
        for (CastleKingEntity.Bucket bucket : boss.buckets()) {
            // It hangs there for a while and then drops.
            float high = 14 * (1 - down * down * down * down);
            bucket(bucket.at().subtract(here).add(0, high, 0), bucket.high(), pose, solid);
        }
        var viewer = Minecraft.getInstance().player;
        double head = viewer == null ? 1.5 : viewer.getPosition(partialTick).y + 1.62 - here.y;
        for (double out : boss.bowsOut(partialTick)) crown((float) out, (float) head, pose, solid);
        Cue cue = boss.shownCue();
        if (cue == Cue.NONE) return;
        float time = boss.tickCount + partialTick;
        if (cue == Cue.CLIMB) {
            float beat = 0.5f + 0.5f * Mth.sin(time * 0.15f);
            for (Vec3 top : boss.tops()) {
                Vec3 at = top.subtract(here);
                Cues.ring((float) at.x, (float) at.y + 0.05f, (float) at.z, 1.9f, 2.3f, 0, 160 + (int) (95 * beat), pose, buffers);
            }
        }
        Cues.words(cue.text(), cue.isNow(), time, boss.getBbHeight() + 1.4, pose, buffers, entityRenderDispatcher, getFont());
    }

    /** Upside down: wide at the bottom, with a rim. */
    private static void bucket(Vec3 at, int high, PoseStack pose, VertexConsumer out) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        int rings = high * 2;
        for (int i = 0; i < rings; i++) {
            float half = 2.75f - 0.6f * i / rings, y = i * 0.5f;
            KcRenderTypes.box(out, pose.last(), -half, y, -half, half, y + 0.5f, half, i == 0 ? RIM : BUCKET, 255);
        }
        pose.popPose();
    }

    private static void crown(float radius, float head, PoseStack pose, VertexConsumer out) {
        for (int i = 0; i < POINTS; i++) {
            pose.pushPose();
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(i * 360f / POINTS));
            pose.translate(0, head, radius);
            float half = radius * Mth.PI / POINTS;
            KcRenderTypes.box(out, pose.last(), -half, -0.12f, -0.1f, half, 0.16f, 0.1f, CROWN, 255);
            if (i % 2 == 0) KcRenderTypes.box(out, pose.last(), -0.14f, 0.16f, -0.08f, 0.14f, 0.5f, 0.08f, POINT, 255);
            pose.popPose();
        }
    }
}
