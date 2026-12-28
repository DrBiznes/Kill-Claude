package com.killclaude.rooms.shrine.client;

import com.killclaude.KcIds;
import com.killclaude.rooms.shrine.ShrineBlockEntity;
import com.killclaude.rooms.shrine.ShrineModule;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import software.bernie.geckolib.util.Color;

/** The model of a shrine, with its lights. */
public class ShrineRenderer<T extends ShrineBlockEntity> extends GeoBlockRenderer<T> {
    /** A gong that has rung out. */
    private static final Color SPENT = Color.ofOpaque(0xA8A4A0);

    public ShrineRenderer(BlockEntityRendererProvider.Context context) {
        super(new Model<>());
        addRenderLayer(new AutoGlowingGeoLayer<>(this) {
            @Override
            public void render(PoseStack pose, T shrine, BakedGeoModel model, RenderType type, MultiBufferSource buffers, VertexConsumer buffer, float partial, int light, int overlay) {
                if (!shrine.dark()) super.render(pose, shrine, model, type, buffers, buffer, partial, light, overlay);
            }
        });
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerBlockEntityRenderer(ShrineModule.ENTITY.get(), ShrineRenderer::new));
    }

    private static final class Model<T extends ShrineBlockEntity> extends GeoModel<T> {
        @Override
        public ResourceLocation getModelResource(T shrine) {
            return KcIds.id("geo/block/" + shrine.kind().id + ".geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(T shrine) {
            return KcIds.id("textures/block/" + shrine.kind().id + ".png");
        }

        @Override
        public ResourceLocation getAnimationResource(T shrine) {
            return KcIds.id("animations/block/" + shrine.kind().id + ".animation.json");
        }
    }

    @Override
    public Color getRenderColor(T shrine, float partial, int light) {
        return shrine.dark() ? SPENT : super.getRenderColor(shrine, partial, light);
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public AABB getRenderBoundingBox(T shrine) {
        return new AABB(shrine.getBlockPos()).inflate(2.5, 4, 2.5);
    }
}
