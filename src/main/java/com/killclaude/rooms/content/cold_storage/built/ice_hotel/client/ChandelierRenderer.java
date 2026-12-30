package com.killclaude.rooms.content.cold_storage.built.ice_hotel.client;

import com.killclaude.rooms.content.cold_storage.built.ice_hotel.ChandelierEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Put together from blocks at any size: an iron ring with lamps and icicles round a heart of ice, a drop of its colour, and a chain up to the ceiling. */
public class ChandelierRenderer extends EntityRenderer<ChandelierEntity> {
    private static final Map<ChandelierEntity.Look, Block> COLOUR = Map.of(ChandelierEntity.Look.ICE, Blocks.BLUE_ICE, ChandelierEntity.Look.ROSE, Blocks.RED_CONCRETE,
            ChandelierEntity.Look.GOLD, Blocks.YELLOW_CONCRETE, ChandelierEntity.Look.SKY, Blocks.BLUE_CONCRETE);
    private static final BlockState IRON = Blocks.POLISHED_DEEPSLATE.defaultBlockState(), LAMP = Blocks.OCHRE_FROGLIGHT.defaultBlockState(), ICE = Blocks.PACKED_ICE.defaultBlockState(),
            CHAIN = Blocks.CHAIN.defaultBlockState();
    /** Where the chain takes hold. */
    private static final float TOP = 2.3f;

    /** A block stretched to a box, by its middle. */
    private record Part(BlockState look, float x, float y, float z, float wide, float high, float deep, boolean lit) {}

    private final Map<ChandelierEntity.Look, List<Part>> parts = new java.util.EnumMap<>(ChandelierEntity.Look.class);
    private final BlockRenderDispatcher blocks;

    public ChandelierRenderer(EntityRendererProvider.Context context) {
        super(context);
        blocks = context.getBlockRenderDispatcher();
        for (ChandelierEntity.Look look : ChandelierEntity.Look.values()) parts.put(look, parts(COLOUR.get(look).defaultBlockState(), look != ChandelierEntity.Look.ICE));
    }

    private static List<Part> parts(BlockState colour, boolean painted) {
        List<Part> out = new ArrayList<>();
        out.add(new Part(colour, 0, 0.45f, 0, 0.9f, 0.9f, 0.9f, painted));
        out.add(new Part(ICE, 0, 1.4f, 0, 1.3f, 1, 1.3f, false));
        out.add(new Part(IRON, 0, 2.05f, 0, 0.7f, 0.5f, 0.7f, false));
        out.add(new Part(IRON, 0, 1.2f, 0, 4.4f, 0.22f, 0.3f, false));
        out.add(new Part(IRON, 0, 1.21f, 0, 0.3f, 0.22f, 4.4f, false));
        // The ring, eight pieces of it, each with a lamp on it and ice under it.
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            float x = (float) Math.cos(a) * 2.15f, z = (float) Math.sin(a) * 2.15f;
            out.add(new Part(LAMP, x, 1.72f, z, 0.42f, 0.6f, 0.42f, true));
            out.add(new Part(ICE, x, 0.7f, z, 0.26f, i % 2 == 0 ? 1f : 0.7f, 0.26f, false));
        }
        return out;
    }

    @Override
    public void render(ChandelierEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        // Every hit leaves it swinging a little more.
        float time = entity.tickCount + partialTick, swing = 0.6f + entity.hits() * 1.6f;
        float up = (float) (entity.ceiling() - Mth.lerp(partialTick, entity.yOld, entity.getY()));
        pose.translate(0, up, 0);
        pose.mulPose(Axis.XP.rotationDegrees(Mth.sin(time * 0.09f) * swing));
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.cos(time * 0.07f) * swing));
        pose.translate(0, -up, 0);
        for (Part part : parts.get(entity.look())) draw(part, pose, buffers, light);
        BlockState ring = entity.look() == ChandelierEntity.Look.ICE ? IRON : COLOUR.get(entity.look()).defaultBlockState();
        for (int i = 0; i < 8; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(i * 45 + 22.5f));
            draw(new Part(ring, 2, 1.25f, 0, 0.32f, 0.36f, 1.75f, false), pose, buffers, light);
            pose.popPose();
        }
        // It falls without its chain.
        if (entity.hits() < 3) for (float at = TOP; at < up; at++) {
            pose.pushPose();
            pose.translate(-0.5, at, -0.5);
            pose.scale(1, Math.min(1, up - at), 1);
            blocks.renderSingleBlock(CHAIN, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    private void draw(Part part, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(part.x - part.wide / 2, part.y - part.high / 2, part.z - part.deep / 2);
        pose.scale(part.wide, part.high, part.deep);
        blocks.renderSingleBlock(part.look, pose, buffers, part.lit ? LightTexture.FULL_BRIGHT : light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    @Override
    protected boolean shouldShowName(ChandelierEntity entity) {
        return false;
    }

    @Override
    public ResourceLocation getTextureLocation(ChandelierEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
