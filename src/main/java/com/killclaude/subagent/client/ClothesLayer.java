package com.killclaude.subagent.client;

import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.SubagentEntity;
import com.killclaude.subagent.SubagentKind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/** The hat, the scarf and what is on the back, on the body wherever its animation has it. */
final class ClothesLayer extends GeoRenderLayer<SubagentEntity> {
    /** Where the body is in this frame. Drawn only after the model, which is still busy with its own buffer. */
    private @Nullable PoseStack.Pose body;

    ClothesLayer(GeoRenderer<SubagentEntity> renderer) {
        super(renderer);
    }

    @Override
    public void renderForBone(PoseStack pose, SubagentEntity pet, GeoBone bone, RenderType type, MultiBufferSource buffers, VertexConsumer buffer, float partialTick, int light, int overlay) {
        if (bone.getName().equals("body")) body = pose.last().copy();
    }

    @Override
    public void render(PoseStack pose, SubagentEntity pet, BakedGeoModel model, RenderType type, MultiBufferSource buffers, VertexConsumer buffer, float partialTick, int light, int overlay) {
        Clothes hat = pet.hat(), scarf = pet.scarf(), back = pet.back();
        if (body == null || pet.wrapped() || pet.isInvisible() || hat == null && scarf == null && back == null) return;
        PoseStack own = new PoseStack();
        own.last().pose().set(body.pose());
        own.last().normal().set(body.normal());
        if (scarf != null) ClothesArt.scarf(own, buffers, scarf, light);
        if (back != null) {
            own.pushPose();
            own.translate(0, 0, behind(pet.kind()) / 16);
            ClothesArt.back(own, buffers, back, light);
            own.popPose();
        }
        if (hat != null) {
            own.translate(0, top(pet.kind()) / 16, 0.5 / 16);
            ClothesArt.hat(own, buffers, hat, pet.tickCount + partialTick, light);
        }
    }

    /** How far back its back is, with whatever its kind carries there. */
    private static double behind(SubagentKind kind) {
        return switch (kind) {
            case ROCKET -> 9.5;
            case SAWBLADE -> 7;
            default -> 4.4;
        };
    }

    /** On top of whatever its kind has on its head. The Storm takes its own hat off. */
    static double top(SubagentKind kind) {
        return switch (kind) {
            case STORM -> 10;
            case SAWBLADE -> 12;
            case ROCKET, DRAGON -> 13;
            case DELIVERY, PARRY, SEARCH -> 14;
            case FORK -> 16;
            case BLACK_HOLE -> 18;
            case SPROUT -> 27;
        };
    }
}
