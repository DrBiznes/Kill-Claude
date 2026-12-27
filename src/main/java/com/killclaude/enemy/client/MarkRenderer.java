package com.killclaude.enemy.client;

import com.killclaude.KcIds;
import com.killclaude.enemy.boss.MarkEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** A big exclamation mark that looks at you: purple while it can be hit back, gold on its way home. */
final class MarkRenderer extends GeoEntityRenderer<MarkEntity> {
    private static final ResourceLocation PURPLE = KcIds.id("textures/entity/tutorial_mark.png"), GOLD = KcIds.id("textures/entity/tutorial_mark_back.png");

    MarkRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(KcIds.ATK_TUTORIAL_MARK));
    }

    @Override
    public void render(MarkEntity mark, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - entityRenderDispatcher.camera.getYRot()));
        super.render(mark, yaw, partialTick, pose, buffers, light);
        pose.popPose();
    }

    /** Its own colours at full brightness from every side: a colour here is a rule, and shade would turn it into another. */
    @Override
    public RenderType getRenderType(MarkEntity mark, ResourceLocation texture, @Nullable MultiBufferSource buffers, float partialTick) {
        return RenderType.beaconBeam(texture, false);
    }

    @Override
    public ResourceLocation getTextureLocation(MarkEntity mark) {
        return mark.isGoingBack() ? GOLD : PURPLE;
    }
}
