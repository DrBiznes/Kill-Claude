package com.killclaude.enemy.client;

import com.killclaude.enemy.boss.TutorialEntity;
import com.killclaude.enemy.boss.TutorialEntity.Lesson;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;

/** The Tutorial: the handle and the coupling show only in the lesson that uses them, and its lamps go out one by one. */
public class TutorialRenderer extends BossRenderer<TutorialEntity> {
    public TutorialRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, id, shadowRadius);
    }

    @Override
    public void preRender(PoseStack poseStack, TutorialEntity animatable, BakedGeoModel model, @Nullable MultiBufferSource bufferSource, @Nullable VertexConsumer buffer,
            boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
        boolean whole = animatable.piecesLost() < 3;
        hide(model, "handle", !whole || animatable.lesson() != Lesson.SIGHT);
        hide(model, "coupling", !whole || animatable.lesson() != Lesson.COUPLING);
        for (int i = 1; i <= 3; i++) hide(model, "lamp_" + i, !whole || i <= animatable.lampsOut());
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
    }

    private static void hide(BakedGeoModel model, String bone, boolean hidden) {
        model.getBone(bone).ifPresent(b -> b.setHidden(hidden));
    }
}
