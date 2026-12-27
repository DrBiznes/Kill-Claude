package com.killclaude.enemy.client;

import com.killclaude.enemy.boss.SkipperEntity;
import com.killclaude.enemy.boss.SkipperEntity.Cue;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The Skipper, its anchor on the chain while that is out, and a teal ring round the foot of the mast it could hit now. */
public class SkipperRenderer extends BossRenderer<SkipperEntity> {
    private static final int IRON = 0x73767B, DARK = 0x55585D;

    public SkipperRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, id, shadowRadius);
    }

    /** Its anchor and the mast are looked at with the boss out of the picture. */
    @Override
    public boolean shouldRender(SkipperEntity boss, Frustum frustum, double x, double y, double z) {
        return boss.distanceToSqr(x, y, z) < 48 * 48 || super.shouldRender(boss, frustum, x, y, z);
    }

    @Override
    public void render(SkipperEntity boss, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(boss, yaw, partialTick, pose, buffers, light);
        float time = boss.tickCount + partialTick;
        Vec3 here = boss.getPosition(partialTick);
        if (boss.anchor() != 0) anchor(boss.anchorAt().subtract(here), pose, buffers);
        Cue cue = boss.shownCue();
        if (cue == Cue.NONE) return;
        if (cue != Cue.BAIT) {
            Vec3 mast = boss.mastAt().subtract(here);
            float beat = 0.5f + 0.5f * Mth.sin(time * (cue.isNow() ? 0.35f : 0.15f)), edge = 2.1f + 0.15f * beat;
            Cues.ring((float) mast.x, (float) mast.y + 0.06f, (float) mast.z, edge - 0.3f, edge, boss.slope(), cue.isNow() ? 255 : 150, pose, buffers);
        }
        Cues.words(cue.text(), cue.isNow(), time, 5, pose, buffers, entityRenderDispatcher, getFont());
    }

    private static void anchor(Vec3 at, PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer out = buffers.getBuffer(KcRenderTypes.SOLID);
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        KcRenderTypes.box(out, pose.last(), -0.14f, 0, -0.14f, 0.14f, 1.7f, 0.14f, IRON, 255);
        KcRenderTypes.box(out, pose.last(), -0.6f, 1.3f, -0.12f, 0.6f, 1.5f, 0.12f, DARK, 255);
        KcRenderTypes.box(out, pose.last(), -0.9f, 0, -0.16f, 0.9f, 0.3f, 0.16f, IRON, 255);
        KcRenderTypes.box(out, pose.last(), -1f, 0.2f, -0.2f, -0.65f, 0.7f, 0.2f, DARK, 255);
        KcRenderTypes.box(out, pose.last(), 0.65f, 0.2f, -0.2f, 1f, 0.7f, 0.2f, DARK, 255);
        pose.popPose();
        // The chain, from its ring to the boss.
        Vec3 from = at.add(0, 1.6, 0), way = new Vec3(0, 1.4, 0).subtract(from);
        double length = way.length(), flat = Math.hypot(way.x, way.z);
        pose.pushPose();
        pose.translate(from.x, from.y, from.z);
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(way.x, way.z)));
        pose.mulPose(Axis.XP.rotation((float) -Mth.atan2(way.y, flat)));
        for (double s = 0; s < length; s += 0.5) {
            float wide = (int) (s * 2) % 2 == 0 ? 0.11f : 0.05f;
            KcRenderTypes.box(out, pose.last(), -wide, -(0.16f - wide), (float) s, wide, 0.16f - wide, (float) s + 0.42f, DARK, 255);
        }
        pose.popPose();
    }
}
