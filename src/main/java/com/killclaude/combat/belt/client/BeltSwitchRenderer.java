package com.killclaude.combat.belt.client;

import com.killclaude.combat.belt.BeltSwitchEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** A target block that spins half round when it is hit, until it has a model of its own. */
public class BeltSwitchRenderer extends EntityRenderer<BeltSwitchEntity> {
    private static final BlockState LOOK = Blocks.TARGET.defaultBlockState();
    private final BlockRenderDispatcher blocks;

    public BeltSwitchRenderer(EntityRendererProvider.Context context) {
        super(context);
        blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(BeltSwitchEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float turned = Mth.lerp(partialTick, entity.shownBefore, entity.shown);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(turned * 180));
        float swell = 1 + 0.25f * Math.min(1, Math.abs(entity.turns() - turned));
        pose.scale(swell, swell, swell);
        pose.translate(-0.5, 0.05, -0.5);
        blocks.renderSingleBlock(LOOK, pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    protected boolean shouldShowName(BeltSwitchEntity entity) {
        return false;
    }

    @Override
    public ResourceLocation getTextureLocation(BeltSwitchEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
