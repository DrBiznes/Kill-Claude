package com.killclaude.enemy.client;

import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.enemy.PatchEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/** What stands on a patch: the pale picture of an Echoing enemy, where it attacked. The patch itself is drawn with the telegraphs. */
public class GhostRenderer extends EntityRenderer<PatchEntity> {
    public GhostRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(PatchEntity patch, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        KcEnemyEntity enemy = patch.ghost();
        if (enemy == null || !(this.entityRenderDispatcher.getRenderer(enemy) instanceof KcEnemyRenderer<?>)) return;
        poseStack.pushPose();
        var at = patch.ghostOffset();
        poseStack.translate(at.x(), at.y(), at.z());
        // It is drawn the way the enemy faces now, so it is turned back to how that stood.
        poseStack.mulPose(Axis.YP.rotationDegrees(enemy.getViewYRot(partialTick) - patch.ghostYaw()));
        KcEnemyRenderer.ghost = true;
        try {
            this.entityRenderDispatcher.getRenderer(enemy).render(enemy, patch.ghostYaw(), partialTick, poseStack, buffers, light);
        } finally {
            KcEnemyRenderer.ghost = false;
        }
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(PatchEntity patch) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
