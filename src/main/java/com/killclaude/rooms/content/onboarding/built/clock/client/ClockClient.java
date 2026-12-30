package com.killclaude.rooms.content.onboarding.built.clock.client;

import com.killclaude.rooms.content.onboarding.built.clock.ClockHandEntity;
import com.killclaude.rooms.content.onboarding.built.clock.ClockModule;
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
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class ClockClient {
    private ClockClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(ClockModule.HAND.get(), HandRenderer::new));
    }

    /**
     * A long bar with a head, and a boss in the middle. It lights up while it leaps. A puzzle's hand is dark oak and brass. One that sweeps in a fight is
     * black and red, so a fight never looks like one more puzzle.
     */
    private static final class HandRenderer extends EntityRenderer<ClockHandEntity> {
        private static final BlockState WOOD = Blocks.DARK_OAK_PLANKS.defaultBlockState(), BRASS = Blocks.WAXED_COPPER_BLOCK.defaultBlockState(), LAMP = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
        private static final BlockState FIGHT_BAR = Blocks.POLISHED_BLACKSTONE.defaultBlockState(), FIGHT_HEAD = Blocks.REDSTONE_BLOCK.defaultBlockState(), FIGHT_LAMP = Blocks.SHROOMLIGHT.defaultBlockState();
        private final BlockRenderDispatcher blocks;

        HandRenderer(EntityRendererProvider.Context context) {
            super(context);
            blocks = context.getBlockRenderDispatcher();
        }

        @Override
        public void render(ClockHandEntity hand, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            float length = hand.length();
            boolean fight = hand.harms();
            BlockState bar = fight ? FIGHT_BAR : WOOD, boss = fight ? FIGHT_BAR : BRASS;
            BlockState head = hand.leaps() ? (fight ? FIGHT_LAMP : LAMP) : fight ? FIGHT_HEAD : BRASS;
            pose.pushPose();
            pose.mulPose(Axis.YN.rotationDegrees(hand.shown(partialTick)));
            part(bar, 0.4f, 0.28f, -0.22f, length - 1.9f, 0.34f, 0.44f, light, pose, buffers);
            part(head, length - 1.6f, 0.2f, -0.6f, 0.7f, 0.5f, 1.2f, hand.leaps() ? LightTexture.FULL_BRIGHT : light, pose, buffers);
            part(head, length - 0.9f, 0.26f, -0.3f, 0.7f, 0.38f, 0.6f, hand.leaps() ? LightTexture.FULL_BRIGHT : light, pose, buffers);
            part(boss, -0.7f, 0, -0.7f, 1.4f, 0.75f, 1.4f, light, pose, buffers);
            pose.popPose();
            super.render(hand, yaw, partialTick, pose, buffers, light);
        }

        private void part(BlockState look, float x, float y, float z, float wide, float high, float deep, int light, PoseStack pose, MultiBufferSource buffers) {
            pose.pushPose();
            pose.translate(x, y, z);
            pose.scale(wide, high, deep);
            blocks.renderSingleBlock(look, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }

        @Override
        public ResourceLocation getTextureLocation(ClockHandEntity hand) {
            return TextureAtlas.LOCATION_BLOCKS;
        }
    }
}
