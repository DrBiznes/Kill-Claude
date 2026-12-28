package com.killclaude.enemy.client;

import com.killclaude.enemy.boss.BrainFreezeEntity;
import com.killclaude.enemy.boss.BrainFreezeEntity.Cue;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Brain Freeze, the block of ice round it for as much of that as is left, and teal rings round the mirrors to use now. */
public class BrainFreezeRenderer extends BossRenderer<BrainFreezeEntity> {
    private static final int ICE = 0x9FDCF5, RIM = 0xE4F7FF;

    public BrainFreezeRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, id, shadowRadius);
    }

    /** Its mirrors are looked at with the boss out of the picture. */
    @Override
    public boolean shouldRender(BrainFreezeEntity boss, Frustum frustum, double x, double y, double z) {
        return !boss.waits() && (boss.distanceToSqr(x, y, z) < 48 * 48 || super.shouldRender(boss, frustum, x, y, z));
    }

    @Override
    public void render(BrainFreezeEntity boss, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(boss, yaw, partialTick, pose, buffers, light);
        float time = boss.tickCount + partialTick, left = 1 - boss.melted();
        if (left > 0.02f) ice(boss, left, pose, buffers);
        Cue cue = boss.shownCue();
        if (cue == Cue.NONE) return;
        Vec3 here = boss.getPosition(partialTick);
        float beat = 0.5f + 0.5f * Mth.sin(time * 0.35f), edge = 1.9f + 0.2f * beat;
        if (cue == Cue.MELTING) Cues.ring(0, 0.06f, 0, edge + 0.2f, edge + 0.5f, 0, 255, pose, buffers);
        for (Vec3 mirror : boss.shown()) {
            Vec3 at = mirror.subtract(here);
            Cues.ring((float) at.x, 0.07f, (float) at.z, edge - 0.3f, edge, 0, cue == Cue.SHINE ? 150 : 255, pose, buffers);
            if (cue == Cue.SHINE) continue;
            pose.pushPose();
            pose.translate(at.x, 0, at.z);
            Cues.words(cue.text(), true, time, 3.2, pose, buffers, entityRenderDispatcher, getFont());
            pose.popPose();
        }
        if (cue == Cue.SHINE || cue == Cue.MELTING) Cues.words(cue.text(), cue == Cue.MELTING, time, 4.8, pose, buffers, entityRenderDispatcher, getFont());
    }

    /** It melts from the top and gets thinner. */
    private static void ice(BrainFreezeEntity boss, float left, PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer out = buffers.getBuffer(KcRenderTypes.GLOW);
        float half = boss.getBbWidth() * (0.42f + 0.18f * left), high = (boss.getBbHeight() + 0.4f) * (0.25f + 0.75f * left), rim = 0.12f;
        KcRenderTypes.box(out, pose.last(), -half, 0.02f, -half, half, high, half, ICE, 110);
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) {
                KcRenderTypes.box(out, pose.last(), x * half - rim, 0.02f, z * half - rim, x * half + rim, high + rim, z * half + rim, RIM, 170);
            }
        }
    }
}
