package com.killclaude.rooms.content.branches.wreck.client;

import com.killclaude.KcIds;
import com.killclaude.rooms.content.branches.wreck.DeckCannonEntity;
import com.killclaude.rooms.content.branches.wreck.WreckModule;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public final class WreckClient {
    private WreckClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(WreckModule.DECK_CANNON.get(), CannonRenderer::new));
    }

    /** Muzzle first: the model looks north. */
    private static final class CannonRenderer extends GeoEntityRenderer<DeckCannonEntity> {
        CannonRenderer(EntityRendererProvider.Context context) {
            super(context, new DefaultedEntityGeoModel<>(KcIds.id("deck_cannon")));
            shadowRadius = 0.8f;
        }

        @Override
        public void render(DeckCannonEntity cannon, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(180 - cannon.getYRot()));
            super.render(cannon, yaw, partialTick, pose, buffers, light);
            pose.popPose();
        }
    }
}
