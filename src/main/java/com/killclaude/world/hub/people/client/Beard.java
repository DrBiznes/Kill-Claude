package com.killclaude.world.hub.people.client;

import com.killclaude.KillClaude;
import com.killclaude.world.hub.people.Resident;
import com.killclaude.world.hub.people.ResidentEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Old Man Mythos' beard and eyebrows: they hang on the head, and the lower half swings a little. Drawn by art/scripts/hub_people_art.py. */
final class Beard extends RenderLayer<ResidentEntity, PlayerModel<ResidentEntity>> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(KillClaude.MODID, "textures/entity/claude/mythos_beard.png");

    private final ModelPart all, lower, tip;

    Beard(RenderLayerParent<ResidentEntity, PlayerModel<ResidentEntity>> parent) {
        super(parent);
        MeshDefinition mesh = new MeshDefinition();
        // The head's own space: its pivot is the neck, the chin is at 0 and the face at -4.
        PartDefinition upper = mesh.getRoot().addOrReplaceChild("beard", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5f, -2.5f, -5.5f, 9, 5, 3)
                .texOffs(0, 26).addBox(-3.5f, -6.6f, -5.2f, 3, 1, 1)
                .texOffs(0, 26).addBox(0.5f, -6.6f, -5.2f, 3, 1, 1), PartPose.ZERO);
        PartDefinition lower = upper.addOrReplaceChild("lower", CubeListBuilder.create().texOffs(0, 8).addBox(-3.5f, 0, -1, 7, 5, 2), PartPose.offset(0, 2.5f, -4.2f));
        lower.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(0, 15).addBox(-2.5f, 0, -1, 5, 4, 2).texOffs(0, 21).addBox(-1, 4, -1, 2, 2, 2), PartPose.offset(0, 5, 0));
        all = LayerDefinition.create(mesh, 32, 32).bakeRoot().getChild("beard");
        this.lower = all.getChild("lower");
        tip = this.lower.getChild("tip");
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, ResidentEntity entity, float swing, float swingAmount, float partialTick, float age, float headYaw, float headPitch) {
        if (!entity.skin().equals(Resident.MYTHOS)) return;
        // It hangs down, wherever he looks.
        lower.xRot = -getParentModel().head.xRot * 0.7f + Mth.sin(age * 0.05f) * 0.03f - 0.05f;
        tip.xRot = Mth.sin(age * 0.05f - 0.8f) * 0.05f - 0.05f;
        pose.pushPose();
        getParentModel().head.translateAndRotate(pose);
        all.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, LivingEntityRenderer.getOverlayCoords(entity, 0));
        pose.popPose();
    }
}
