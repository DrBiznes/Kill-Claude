package com.killclaude.enemy.client;

import com.killclaude.KcIds;
import com.killclaude.client.SpeechBubble;
import com.killclaude.enemy.boss.KeeperEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.Color;

/**
 * The Keeper. No glowing parts. Each world's wears one thing from home (docs/HUB.md §4d): a model and a texture named
 * {@code keeper_<world>}, moved by the plain Keeper's animations. Until a world has those, its Keeper is the plain one in a
 * colour of its own.
 */
public class KeeperRenderer extends GeoEntityRenderer<KeeperEntity> {
    /** For a world without a model of its own yet. */
    private static final Map<String, Integer> STAND_IN = Map.of(
            "terraces", 0xFFD9F2C4, "sandbox", 0xFFFFE08A, "cold_storage", 0xFFBFE3FF, "fine_print", 0xFFF2DDB8, "frontier", 0xFFF0A070);

    public KeeperRenderer(EntityRendererProvider.Context context, ResourceLocation id) {
        super(context, new Dressed(id));
        this.shadowRadius = 0.3f;
    }

    private static final class Dressed extends DefaultedEntityGeoModel<KeeperEntity> {
        Dressed(ResourceLocation id) {
            super(id);
        }

        @Override
        public ResourceLocation getModelResource(KeeperEntity keeper) {
            return hasOwn(keeper.world()) ? KcIds.id("geo/entity/keeper_" + keeper.world() + ".geo.json") : super.getModelResource(keeper);
        }

        @Override
        public ResourceLocation getTextureResource(KeeperEntity keeper) {
            return hasOwn(keeper.world()) ? own(keeper.world()) : super.getTextureResource(keeper);
        }
    }

    private static ResourceLocation own(String world) {
        return KcIds.id("textures/entity/keeper_" + world + ".png");
    }

    /** Asked every frame, and answered by a map lookup. */
    private static boolean hasOwn(String world) {
        return !world.isEmpty() && ResourceLocation.isValidPath(world) && Minecraft.getInstance().getResourceManager().getResource(own(world)).isPresent();
    }

    @Override
    public Color getRenderColor(KeeperEntity keeper, float partialTick, int packedLight) {
        Integer tint = hasOwn(keeper.world()) ? null : STAND_IN.get(keeper.world());
        return tint == null ? super.getRenderColor(keeper, partialTick, packedLight) : Color.ofOpaque(tint);
    }

    @Override
    public void render(KeeperEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(entity, yaw, partialTick, pose, buffers, light);
        SpeechBubble.draw(entity, entity.getBbHeight(), entity.says().getString(), SpeechBubble.Look.KEEPER, entity.saysFor() + partialTick, partialTick, pose, buffers, this.entityRenderDispatcher, getFont());
    }
}
