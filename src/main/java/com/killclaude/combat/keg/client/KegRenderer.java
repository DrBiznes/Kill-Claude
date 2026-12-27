package com.killclaude.combat.keg.client;

import com.killclaude.combat.keg.KegEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.TntMinecartRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** A keg on the look of vanilla TNT until it has a model of its own: everybody knows what that does when you hit it. */
public class KegRenderer extends EntityRenderer<KegEntity> {
    private static final BlockState LOOK = Blocks.TNT.defaultBlockState();
    private final BlockRenderDispatcher blocks;

    public KegRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.5f;
        blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(KegEntity keg, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        float swell = keg.isLit() ? 1.02f + 0.06f * (float) Math.sin((keg.tickCount + partialTick) * 1.3) : 1;
        pose.scale(0.94f * swell, swell, 0.94f * swell);
        pose.translate(-0.5, 0, -0.5);
        TntMinecartRenderer.renderWhiteSolidBlock(blocks, LOOK, pose, buffers, light, keg.isLit() && keg.tickCount / 2 % 2 == 0);
        pose.popPose();
        super.render(keg, yaw, partialTick, pose, buffers, light);
    }

    @Override
    protected boolean shouldShowName(KegEntity keg) {
        return false;
    }

    @Override
    public ResourceLocation getTextureLocation(KegEntity keg) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
