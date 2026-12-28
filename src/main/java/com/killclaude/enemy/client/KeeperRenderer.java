package com.killclaude.enemy.client;

import com.killclaude.client.SpeechBubble;
import com.killclaude.enemy.boss.KeeperEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** The Keeper. No glowing parts. */
public class KeeperRenderer extends GeoEntityRenderer<KeeperEntity> {
    public KeeperRenderer(EntityRendererProvider.Context context, ResourceLocation id) {
        super(context, new DefaultedEntityGeoModel<>(id));
        this.shadowRadius = 0.3f;
    }

    @Override
    public void render(KeeperEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(entity, yaw, partialTick, pose, buffers, light);
        SpeechBubble.draw(entity, entity.getBbHeight(), entity.says().getString(), entity.saysFor() + partialTick, partialTick, pose, buffers, this.entityRenderDispatcher, getFont());
    }
}
