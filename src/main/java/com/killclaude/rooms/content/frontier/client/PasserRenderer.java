package com.killclaude.rooms.content.frontier.client;

import com.killclaude.rooms.content.frontier.hidden.heist.Passer;
import com.killclaude.rooms.style.Halls;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The Heist's lineside, put together from blocks. What a player has to see glows, in a tunnel too. */
final class PasserRenderer extends EntityRenderer<Passer> {
    private static final BlockState WOOD = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(), IRON = Blocks.IRON_BLOCK.defaultBlockState();
    private static final BlockState YELLOW = Blocks.OCHRE_FROGLIGHT.defaultBlockState(), GREEN = Blocks.VERDANT_FROGLIGHT.defaultBlockState();
    private static final BlockState RED = Blocks.RED_CONCRETE.defaultBlockState(), WHITE = Blocks.WHITE_CONCRETE.defaultBlockState();
    private static final BlockState DARK = Blocks.GRAY_CONCRETE.defaultBlockState();
    private static final int LIT = LightTexture.FULL_BRIGHT;
    private final BlockRenderDispatcher blocks;

    PasserRenderer(EntityRendererProvider.Context context) {
        super(context);
        blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(Passer passer, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        Vec3 right = passer.right();
        pose.pushPose();
        // From here on +x is the side it stands on, and it goes along z.
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(-right.z * passer.side(), right.x * passer.side())));
        float tall = passer.tall();
        switch (passer.kind()) {
            case POST -> {
                box(pose, buffers, WOOD, light, 1.1f, -tall, -0.2f, 0.4f, tall + 1.1f, 0.4f);
                box(pose, buffers, IRON, light, -0.15f, 0, -0.1f, 1.4f, 0.2f, 0.2f);
                box(pose, buffers, YELLOW, LIT, 0.95f, 1.1f, -0.35f, 0.7f, 0.7f, 0.7f);
            }
            case HOOKS -> {
                for (int side = -1; side <= 1; side += 2) {
                    box(pose, buffers, WOOD, light, side * 7 - 0.3f, -tall, -0.3f, 0.6f, tall + 3, 0.6f);
                    box(pose, buffers, passer.lit() ? GREEN : DARK, passer.lit() ? LIT : light, side * 7 - 0.45f, 3, -0.45f, 0.9f, 0.9f, 0.9f);
                }
                box(pose, buffers, WOOD, light, -7, 2.2f, -0.2f, 14, 0.5f, 0.4f);
                box(pose, buffers, IRON, light, -0.1f, 0.4f, -0.1f, 0.2f, 1.9f, 0.2f);
                box(pose, buffers, passer.lit() ? Halls.anchorBlock() : IRON, passer.lit() ? LIT : light, -0.5f, -0.5f, -0.5f, 1, 1, 1);
            }
            case ARM -> {
                float end = (float) Passer.ARM_LONG;
                box(pose, buffers, WOOD, light, end, -tall, -0.25f, 0.5f, tall + 1.4f, 0.5f);
                for (int i = 0; i < 5; i++) box(pose, buffers, i % 2 == 0 ? RED : WHITE, LIT, end * i / 5, -0.22f, -0.12f, end / 5, 0.44f, 0.24f);
                box(pose, buffers, RED, LIT, end - 0.1f, 1.4f, -0.35f, 0.7f, 0.7f, 0.7f);
                box(pose, buffers, RED, LIT, -0.1f, -0.35f, -0.35f, 0.4f, 0.7f, 0.7f);
            }
            case LAMP -> box(pose, buffers, YELLOW, LIT, -0.2f, -0.4f, -0.4f, 0.3f, 0.8f, 0.8f);
        }
        pose.popPose();
    }

    private void box(PoseStack pose, MultiBufferSource buffers, BlockState look, int light, float x, float y, float z, float w, float h, float d) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.scale(w, h, d);
        blocks.renderSingleBlock(look, pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    @Override
    protected boolean shouldShowName(Passer passer) {
        return false;
    }

    @Override
    public ResourceLocation getTextureLocation(Passer passer) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
