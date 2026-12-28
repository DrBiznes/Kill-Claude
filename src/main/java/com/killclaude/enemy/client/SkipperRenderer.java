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
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;

/** The Skipper, its anchor on the chain, the way it is about to slide, the wave that is coming, and a teal ring round what to use now. */
public class SkipperRenderer extends BossRenderer<SkipperEntity> {
    private static final int IRON = 0x73767B, DARK = 0x55585D, TEAL = 0x46EBD7, SAND = 0xF0DFAE, SAND_DARK = 0xDCC58B;

    public SkipperRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, id, shadowRadius);
    }

    /** Its anchor and the mast are looked at with the boss out of the picture. */
    @Override
    public boolean shouldRender(SkipperEntity boss, Frustum frustum, double x, double y, double z) {
        return !boss.waits() && (boss.distanceToSqr(x, y, z) < 48 * 48 || super.shouldRender(boss, frustum, x, y, z));
    }

    /** The anchor hangs on its back plate while it isn't in the deck, for as long as that plate is there. */
    @Override
    public void preRender(PoseStack pose, SkipperEntity boss, BakedGeoModel model, @Nullable MultiBufferSource buffers, @Nullable VertexConsumer buffer,
            boolean isReRender, float partialTick, int light, int overlay, int colour) {
        boolean out = boss.anchor() != 0 || boss.piecesLost() > 1;
        model.getBone("anchor").ifPresent(bone -> bone.setHidden(out));
        super.preRender(pose, boss, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
    }

    @Override
    public void render(SkipperEntity boss, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(boss, yaw, partialTick, pose, buffers, light);
        float time = boss.tickCount + partialTick;
        Vec3 here = boss.getPosition(partialTick);
        if (boss.anchor() != 0) {
            Vec3 at = boss.anchorAt().subtract(here);
            boolean stuck = boss.anchor() == 1;
            float beat = 0.5f + 0.5f * Mth.sin(time * 0.35f);
            anchor(at, stuck ? boss.anchorHits() : 0, stuck ? beat : 0, !stuck, pose, buffers);
            if (stuck) Cues.ring((float) at.x, (float) at.y + 0.06f, (float) at.z, 1.5f, 1.8f + 0.15f * beat, boss.slope(), 255, pose, buffers);
        }
        if (boss.wave() != 0) wave(boss, here, partialTick, pose, buffers);
        Cue cue = boss.shownCue();
        boolean now = cue == Cue.TIP;
        Vec3 mast = boss.mastAt().subtract(here);
        way(boss, mast, now, time, pose, buffers);
        if (now || cue == Cue.MAST) {
            float beat = 0.5f + 0.5f * Mth.sin(time * (now ? 0.35f : 0.15f)), edge = 2.1f + 0.15f * beat;
            Cues.ring((float) mast.x, (float) mast.y + 0.06f, (float) mast.z, edge - 0.3f, edge, boss.slope(), now ? 255 : 150, pose, buffers);
        }
        if (cue == Cue.NONE) return;
        pose.pushPose();
        if (cue == Cue.ANCHOR) {
            Vec3 at = boss.anchorAt().subtract(here);
            pose.translate(at.x, at.y - 2, at.z);
        }
        Cues.words(cue.text(), cue.isNow(), time, 5, pose, buffers, entityRenderDispatcher, getFont());
        pose.popPose();
    }

    /** Arrows on the deck, running the way it slides: teal when the mast is at the end of them. */
    private static void way(SkipperEntity boss, Vec3 mast, boolean mastAhead, float time, PoseStack pose, MultiBufferSource buffers) {
        int to = boss.slidesTo();
        if (to == 0) return;
        boolean hits = mastAhead && Math.signum(mast.z) == to;
        float length = hits ? (float) Math.abs(mast.z) - 1 : 6, slope = boss.slope();
        VertexConsumer out = buffers.getBuffer(KcRenderTypes.FLOOR);
        int r = hits ? Cues.R : 244, g = hits ? Cues.G : 235, b = hits ? Cues.B : 214, alpha = hits ? 230 : 90;
        for (float s = 1.6f + time * 0.08f % 1.2f; s < length; s += 1.2f) {
            for (int side = -1; side <= 1; side += 2) {
                float x = side * 0.9f, tip = to * (s + 0.6f), back = to * s, thick = to * 0.45f;
                KcRenderTypes.quad(out, pose.last(), 0, tip * slope + 0.07f, tip, 0, (tip - thick) * slope + 0.07f, tip - thick,
                        x, (back - thick) * slope + 0.07f, back - thick, x, back * slope + 0.07f, back, r, g, b, alpha);
            }
        }
    }

    /** A long ridge of sand that comes up along the high side, and goes down again as the deck rides over it. */
    private static void wave(SkipperEntity boss, Vec3 here, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        float progress = boss.waveProgress(partialTick), half = boss.deckSize().x;
        float up = progress < 1 ? progress : Math.max(0, 1 - (progress - 1) * 2);
        int way = boss.wave() > 0 ? 1 : -1;
        Vec3 end = boss.deckEnd().subtract(here);
        double z = end.z - way * (boss.deckSize().z + 4.5 - 1.5 * Math.min(1, progress));
        VertexConsumer out = buffers.getBuffer(KcRenderTypes.SOLID);
        pose.pushPose();
        pose.translate(end.x + half, end.y - 5, z);
        for (int i = 0; i < 24; i++) {
            float x = -half + i * half / 12, crest = up * (7.4f + 0.7f * Mth.sin(i * 0.9f + progress * 5));
            KcRenderTypes.box(out, pose.last(), x, 0, -2f, x + half / 12, crest * 0.7f, 2f, SAND_DARK, 255);
            KcRenderTypes.box(out, pose.last(), x, crest * 0.7f, -1.2f, x + half / 12, crest, 1.2f, SAND, 255);
        }
        pose.popPose();
    }

    /**
     * @param hits  it leans and comes up a little with each
     * @param glow  0 to 1
     * @param slack the chain hangs
     */
    private static void anchor(Vec3 at, int hits, float glow, boolean slack, PoseStack pose, MultiBufferSource buffers) {
        int iron = FastColor.ARGB32.lerp(glow * 0.6f, IRON, TEAL) & 0xFFFFFF, dark = FastColor.ARGB32.lerp(glow * 0.6f, DARK, TEAL) & 0xFFFFFF;
        VertexConsumer out = buffers.getBuffer(KcRenderTypes.SOLID);
        pose.pushPose();
        pose.translate(at.x, at.y + hits * 0.2, at.z);
        pose.mulPose(Axis.ZP.rotationDegrees(hits * 14));
        KcRenderTypes.box(out, pose.last(), -0.14f, 0, -0.14f, 0.14f, 1.7f, 0.14f, iron, 255);
        KcRenderTypes.box(out, pose.last(), -0.6f, 1.3f, -0.12f, 0.6f, 1.5f, 0.12f, dark, 255);
        KcRenderTypes.box(out, pose.last(), -0.9f, 0, -0.16f, 0.9f, 0.3f, 0.16f, iron, 255);
        KcRenderTypes.box(out, pose.last(), -1f, 0.2f, -0.2f, -0.65f, 0.7f, 0.2f, dark, 255);
        KcRenderTypes.box(out, pose.last(), 0.65f, 0.2f, -0.2f, 1f, 0.7f, 0.2f, dark, 255);
        pose.popPose();
        // The chain, from its ring to the boss.
        Vec3 from = at.add(0, 1.6, 0), way = new Vec3(0, 1.4, 0).subtract(from);
        if (slack) way = way.add(0, -0.9, 0);
        double length = way.length(), flat = Math.hypot(way.x, way.z);
        pose.pushPose();
        pose.translate(from.x, from.y, from.z);
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(way.x, way.z)));
        pose.mulPose(Axis.XP.rotation((float) -Mth.atan2(way.y, flat)));
        for (double s = 0; s < length; s += 0.5) {
            float wide = (int) (s * 2) % 2 == 0 ? 0.11f : 0.05f;
            KcRenderTypes.box(out, pose.last(), -wide, -(0.16f - wide), (float) s, wide, 0.16f - wide, (float) s + 0.42f, dark, 255);
        }
        pose.popPose();
    }
}
