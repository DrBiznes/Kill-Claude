package com.killclaude.enemy.client;

import com.killclaude.enemy.boss.BossEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;

/** A boss: the bones {@code box_1} to {@code box_3}, or {@code box_1a} and on where a piece has parts, are gone once that round is lost. */
public class BossRenderer<T extends BossEntity> extends KcEnemyRenderer<T> {
    private static final String[] PARTS = {"", "a", "b", "c"};

    public BossRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, id, shadowRadius);
    }

    /** For a model whose bones move with the fight. */
    protected BossRenderer(EntityRendererProvider.Context context, GeoModel<T> model, float shadowRadius) {
        super(context, model, shadowRadius);
    }

    /** Nothing of it, its shadow neither, while its film still shows the place without it. */
    @Override
    public boolean shouldRender(T entity, Frustum frustum, double x, double y, double z) {
        return !entity.waits() && super.shouldRender(entity, frustum, x, y, z);
    }

    @Override
    public void preRender(PoseStack poseStack, T animatable, BakedGeoModel model, @Nullable MultiBufferSource bufferSource, @Nullable VertexConsumer buffer,
            boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
        for (int i = 1; i <= BossEntity.ROUNDS; i++) {
            boolean gone = i <= animatable.piecesLost();
            for (String part : PARTS) model.getBone("box_" + i + part).ifPresent(bone -> bone.setHidden(gone));
        }
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
    }
}
