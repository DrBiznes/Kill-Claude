package com.killclaude.combat.spell.client.style;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.EnchantTableRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;

/**
 * The open book that floats beside whoever holds a tome, in others' eyes and in your own. It goes with the main hand, not
 * the off hand, which may hold a wool. A cast turns its pages. It is the enchanting table's book, the same for every tome.
 */
final class TomeBook {
    private TomeBook() {}

    /** Ticks a turned page takes. */
    private static final float TURN = 8;

    private static BookModel model;
    /** By entity id: the game time of the last cast. */
    private static final Map<Integer, Long> CAST = new HashMap<>();

    static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            CAST.clear();
            return;
        }
        for (AbstractClientPlayer player : mc.level.players()) {
            if (player.swinging && player.swingTime == 0 && MagicStyles.style(player).equals("tome")) CAST.put(player.getId(), mc.level.getGameTime());
        }
    }

    /** The book about its own middle, its pages toward +x and its head up. */
    private static void draw(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float partialTick) {
        if (model == null) model = new BookModel(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.BOOK));
        float time = player.tickCount + partialTick;
        Long cast = CAST.get(player.getId());
        float turned = cast == null ? 1 : Mth.clamp((player.level().getGameTime() - cast + partialTick) / TURN, 0, 1);
        // A loose leaf that stirs, and goes right over when something is cast.
        float stirs = 0.12f + 0.04f * Mth.sin(time * 0.09f);
        float one = turned < 1 ? 1 - turned : stirs;
        float other = turned < 1 ? Mth.clamp(1 - turned * 0.6f - stirs, 0, 1) : 1 - stirs;
        model.setupAnim(time, one, other, 1.15f);
        model.renderToBuffer(pose, EnchantTableRenderer.BOOK_LOCATION.buffer(buffers, RenderType::entitySolid), light, OverlayTexture.NO_OVERLAY);
    }

    private static float bob(AbstractClientPlayer player, float partialTick) {
        return 0.03f * Mth.sin((player.tickCount + partialTick) * 0.11f);
    }

    /** Your own: low on the side of the main hand, where a held item would be. */
    static void onHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.getHand() != InteractionHand.MAIN_HAND || player == null || !MagicStyles.style(player).equals("tome")) return;
        event.setCanceled(true);
        float side = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(side * 0.5f, -0.36f + bob(player, event.getPartialTick()) - event.getEquipProgress() * 0.6f, -0.86f);
        pose.mulPose(Axis.YP.rotationDegrees(-90 - side * 18));
        pose.mulPose(Axis.ZP.rotationDegrees(52));
        pose.scale(0.55f, 0.55f, 0.55f);
        draw(pose, event.getMultiBufferSource(), event.getPackedLight(), player, event.getPartialTick());
        pose.popPose();
    }

    /** What others see, and you from behind: beside the chest, a little ahead. */
    static final class Layer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        Layer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing,
                           float limbSwingAmount, float partialTick, float age, float yaw, float pitch) {
            if (player.isInvisible() || player.isSpectator() || !MagicStyles.style(player).equals("tome")) return;
            float side = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
            pose.pushPose();
            // The model's space has y down; turned over, x is the player's right and z is behind them. 0 is at the neck.
            pose.mulPose(Axis.ZP.rotationDegrees(180));
            pose.translate(side * 0.72f, -0.22f + bob(player, partialTick), -0.38f);
            pose.mulPose(Axis.YP.rotationDegrees(-90 - side * 25));
            pose.mulPose(Axis.ZP.rotationDegrees(55));
            pose.scale(0.8f, 0.8f, 0.8f);
            draw(pose, buffers, light, player, partialTick);
            pose.popPose();
        }
    }
}
