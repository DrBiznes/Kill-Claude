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

/** Jack, and a teal ring round the crate to throw back. */
public class JackRenderer extends BossRenderer<JackEntity> {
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
}
