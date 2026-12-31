package com.killclaude.rooms.content.fine_print.client;

import com.killclaude.KillClaude;
import com.killclaude.rooms.content.fine_print.InkBlotEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** A tumbling lump of black until it has a model of its own. Black: none of the colours that warn of an enemy. */
@EventBusSubscriber(modid = KillClaude.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class InkBlotRenderer extends EntityRenderer<InkBlotEntity> {
    private final BlockRenderDispatcher blocks;

    public InkBlotRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.4f;
        blocks = context.getBlockRenderDispatcher();
    }

    @SubscribeEvent
    static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(InkBlotEntity.TYPE.get(), InkBlotRenderer::new);
    }

    @Override
    public void render(InkBlotEntity blot, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = blot.tickCount + partialTick;
        pose.pushPose();
        pose.translate(0, blot.getBbHeight() / 2, 0);
        // Two lumps turned against each other read as a splash, not as a box.
        for (int i = 0; i < 2; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(age * 23 + i * 45));
            pose.mulPose(Axis.XP.rotationDegrees(age * 17 + i * 45));
            float size = i == 0 ? 0.55f : 0.48f;
            pose.scale(size, size, size);
            pose.translate(-0.5, -0.5, -0.5);
            blocks.renderSingleBlock(Blocks.BLACK_CONCRETE.defaultBlockState(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        pose.popPose();
        super.render(blot, yaw, partialTick, pose, buffers, light);
    }

    @Override
    protected boolean shouldShowName(InkBlotEntity blot) {
        return false;
    }

    @Override
    public ResourceLocation getTextureLocation(InkBlotEntity blot) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
