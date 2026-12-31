package com.killclaude.subagent.client;

import com.killclaude.ranch.life.Prop;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Vector3f;

/** Draws what the pets at home play and work with. */
final class RanchProps extends EntityRenderer<Prop> {
    private final ItemRenderer items;

    RanchProps(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemRenderer();
    }

    @Override
    public ResourceLocation getTextureLocation(Prop prop) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(Prop prop, float yaw, float part, PoseStack pose, MultiBufferSource buffers, int light) {
        Vector3f turn = prop.turned(part), size = prop.sized(part);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-turn.y));
        pose.mulPose(Axis.XP.rotationDegrees(turn.x));
        pose.mulPose(Axis.ZP.rotationDegrees(turn.z));
        pose.scale(size.x, size.y, size.z);
        if (!prop.block().isAir()) {
            pose.translate(-0.5, -0.5, -0.5);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(prop.block(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
        } else if (!prop.item().isEmpty()) items.renderStatic(prop.item(), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, prop.level(), prop.getId());
        pose.popPose();
    }
}
