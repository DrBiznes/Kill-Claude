package com.killclaude.items.client;

import com.killclaude.items.Ensemble;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The Ensemble's weapons, floating in a fan behind whoever carries it and pointing where they look. */
final class EnsembleLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    /** Players are drawn a little smaller than their model. */
    private static final float PLAYER_SCALE = 0.9375f;
    /** From the feet to the neck, which is where a layer starts, in model blocks. */
    private static final float NECK = 1.501f;
    private static final float SIZE = 0.8f;

    private EnsembleLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    static void add(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer renderer) renderer.addLayer(new EnsembleLayer(renderer));
        }
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float age, float headYaw, float headPitch) {
        List<ItemStack> weapons = Ensemble.of(player);
        if (weapons.isEmpty() || player.isInvisible() || player.isSpectator()) return;
        for (int i = 0; i < weapons.size(); i++) {
            Vec3 spot = Ensemble.spot(i, weapons.size());
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(headYaw));
            pose.translate(-spot.x / PLAYER_SCALE, NECK - spot.y / PLAYER_SCALE + Mth.sin(age * 0.08f + i * 1.3f) * 0.04, spot.z / PLAYER_SCALE);
            pose.scale(SIZE, SIZE, SIZE);
            // As if an invisible hand held it out in front.
            pose.mulPose(Axis.XP.rotationDegrees(headPitch - 90));
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            pose.mulPose(Axis.YP.rotationDegrees(180));
            Minecraft.getInstance().getItemRenderer().renderStatic(player, weapons.get(i), ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, false, pose, buffers,
                    player.level(), light, OverlayTexture.NO_OVERLAY, player.getId() + i);
            pose.popPose();
        }
    }
}
