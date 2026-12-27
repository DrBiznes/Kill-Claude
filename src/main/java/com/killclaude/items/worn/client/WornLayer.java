package com.killclaude.items.worn.client;

import com.killclaude.items.worn.Worn;
import com.killclaude.items.worn.WornSpec;
import com.killclaude.items.worn.client.WornClient.Piece;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Draws what a player carries on their body. Each piece hangs on a body part and moves with it. */
final class WornLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    /** A slim arm is 3 pixels wide instead of 4; the side towards the body stays where it is. */
    private static final float SLIM = 0.75f;
    private static final float PIXEL = 1 / 16f;

    private final boolean slim;

    WornLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, boolean slim) {
        super(parent);
        this.slim = slim;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float age, float headYaw, float headPitch) {
        List<Integer> counts = Worn.of(player);
        if (counts.isEmpty() || player.isInvisible() || player.isSpectator()) return;
        VertexConsumer buffer = null;
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0);
        for (int i = 0, n = Math.min(counts.size(), WornClient.worn.size()); i < n; i++) {
            int copies = counts.get(i);
            if (copies == 0) continue;
            for (Piece piece : WornClient.worn.get(i).pieces()) {
                ModelPart part = part(piece.place().bone());
                if (copies < piece.place().copies() || !part.visible) continue;
                if (buffer == null) buffer = buffers.getBuffer(Sheets.cutoutBlockSheet());
                pose.pushPose();
                part.translateAndRotate(pose);
                place(pose, player, piece.place());
                Minecraft mc = Minecraft.getInstance();
                mc.getItemRenderer().renderModelLists(mc.getModelManager().getModel(piece.model()), ItemStack.EMPTY, light, overlay, pose, buffer);
                pose.popPose();
            }
        }
    }

    private void place(PoseStack pose, AbstractClientPlayer player, WornSpec.Place place) {
        // Player models are built upside down: turn to x right, y up, -z forward.
        pose.scale(-1, -1, 1);
        if (slim && (place.bone() == WornSpec.Bone.RIGHT_ARM || place.bone() == WornSpec.Bone.LEFT_ARM)) {
            float inside = place.bone() == WornSpec.Bone.RIGHT_ARM ? -PIXEL : PIXEL;
            pose.translate(inside, 0, 0);
            pose.scale(SLIM, 1, 1);
            pose.translate(-inside, 0, 0);
        }
        WornSpec.OverArmor over = place.armor().filter(armor -> !player.getItemBySlot(armor.slot()).isEmpty()).orElse(null);
        Vector3f at = over == null ? place.at() : over.at();
        Vector3f fit = over == null ? place.scale() : over.scale();
        pose.translate(at.x * PIXEL, at.y * PIXEL, at.z * PIXEL);
        pose.mulPose(new Quaternionf().rotationZYX(place.turn().z * Mth.DEG_TO_RAD, place.turn().y * Mth.DEG_TO_RAD, place.turn().x * Mth.DEG_TO_RAD));
        pose.scale(fit.x, fit.y, fit.z);
        pose.translate(-0.5f, -0.5f, -0.5f);
    }

    private ModelPart part(WornSpec.Bone bone) {
        PlayerModel<AbstractClientPlayer> model = getParentModel();
        return switch (bone) {
            case HEAD -> model.head;
            case BODY -> model.body;
            case RIGHT_ARM -> model.rightArm;
            case LEFT_ARM -> model.leftArm;
            case RIGHT_LEG -> model.rightLeg;
            case LEFT_LEG -> model.leftLeg;
        };
    }
}
