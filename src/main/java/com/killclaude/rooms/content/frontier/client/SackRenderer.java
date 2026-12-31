package com.killclaude.rooms.content.frontier.client;

import com.killclaude.KcIds;
import com.killclaude.rooms.content.frontier.hidden.heist.MailSackEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** The mail sack, with its red MAIL that glows. */
final class SackRenderer extends GeoEntityRenderer<MailSackEntity> {
    SackRenderer(EntityRendererProvider.Context context) {
        super(context, new GeoModel<>() {
            @Override
            public ResourceLocation getModelResource(MailSackEntity sack) {
                return KcIds.id("geo/entity/mail_sack.geo.json");
            }

            @Override
            public ResourceLocation getTextureResource(MailSackEntity sack) {
                return KcIds.id("textures/entity/mail_sack.png");
            }

            @Override
            public ResourceLocation getAnimationResource(MailSackEntity sack) {
                return KcIds.id("animations/entity/mail_sack.animation.json");
            }
        });
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    /** Smaller while somebody has it, and that within a few ticks. */
    @Override
    public void scaleModelForRender(float width, float height, com.mojang.blaze3d.vertex.PoseStack pose, MailSackEntity sack, software.bernie.geckolib.cache.object.BakedGeoModel model, boolean again, float partialTick, int light, int overlay) {
        float held = sack.mode() == MailSackEntity.Mode.HELD ? net.minecraft.util.Mth.clamp((sack.since() + partialTick) / 4, 0, 1) : 0;
        float size = net.minecraft.util.Mth.lerp(held, 1, 0.55f);
        super.scaleModelForRender(width * size, height * size, pose, sack, model, again, partialTick, light, overlay);
    }

    @Override
    public boolean shouldShowName(MailSackEntity sack) {
        return false;
    }
}
