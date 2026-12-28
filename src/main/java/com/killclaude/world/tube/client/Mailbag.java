package com.killclaude.world.tube.client;

import com.killclaude.KcIds;
import com.killclaude.world.hub.people.ResidentEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/** The mailman's bag at his hip, with letters looking out of it, and its strap. The same cloth as everybody's hats, in its own colors. */
final class Mailbag extends RenderLayer<ResidentEntity, PlayerModel<ResidentEntity>> {
    private static final ResourceLocation CLOTH = KcIds.id("textures/entity/claude/hat_cloth.png");

    private record Piece(ModelPart part, int color) {}

    private static final List<Piece> BAG = List.of(
            box(3.6f, 8, -4, 3, 6, 8, 0xA9683E), box(6.4f, 8, -4.2f, 0.6f, 3, 8.4f, 0x7C4A2C), box(6.8f, 10.4f, -1, 0.5f, 1.2f, 2, 0xD4A452),
            box(4, 6, -3, 0.6f, 3, 4, 0xFAF9F5), box(5, 5.4f, -1, 0.6f, 3, 4, 0xE3DACC), box(5.8f, 6.4f, -3.4f, 0.5f, 3, 3, 0xF0A283));
    private static final Piece STRAP = box(-0.7f, -6.4f, -2.7f, 1.4f, 14, 5.4f, 0x7C4A2C);

    Mailbag(RenderLayerParent<ResidentEntity, PlayerModel<ResidentEntity>> parent) {
        super(parent);
    }

    /** In the body's own space, sixteenths of a block: the neck is at y 0, the hips at 12, the left side at x 4. */
    private static Piece box(float x, float y, float z, float w, float h, float d, int color) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("box", CubeListBuilder.create().addBox(x, y, z, w, h, d), PartPose.ZERO);
        return new Piece(LayerDefinition.create(mesh, 64, 32).bakeRoot(), 0xFF000000 | color);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, ResidentEntity entity, float swing, float swingAmount, float partialTick, float age, float headYaw, float headPitch) {
        VertexConsumer cloth = buffers.getBuffer(RenderType.entityCutoutNoCull(CLOTH));
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0);
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        for (Piece piece : BAG) piece.part.render(pose, cloth, light, overlay, piece.color);
        // From the right shoulder across to the bag.
        pose.translate(0, 6 / 16f, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(-36));
        STRAP.part.render(pose, cloth, light, overlay, STRAP.color);
        pose.popPose();
    }
}
