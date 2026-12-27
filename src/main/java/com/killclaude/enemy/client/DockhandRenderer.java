package com.killclaude.enemy.client;

import com.killclaude.enemy.boss.DockhandEntity;
import com.killclaude.rooms.block.RoomBlocks;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The Dockhand, with the chain it hangs on and the crate in its claw. */
public class DockhandRenderer extends BossRenderer<DockhandEntity> {
    public DockhandRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, id, shadowRadius);
    }

    @Override
    public void render(DockhandEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        super.render(entity, entityYaw, partialTick, poseStack, buffers, packedLight);
        BlockRenderDispatcher blocks = Minecraft.getInstance().getBlockRenderer();
        if (entity.hasCrate()) {
            poseStack.pushPose();
            poseStack.translate(-0.5, -0.9, -0.5);
            blocks.renderSingleBlock(RoomBlocks.PUSH_CRATE.get().defaultBlockState(), poseStack, buffers, packedLight, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
        Vec3 hoist = entity.chainFrom(partialTick);
        if (hoist == null) return;
        Vec3 at = new Vec3(Mth.lerp(partialTick, entity.xo, entity.getX()), Mth.lerp(partialTick, entity.yo, entity.getY()), Mth.lerp(partialTick, entity.zo, entity.getZ()));
        // Hung from the rail down, so the links stay put while it goes up and down; the last one ends inside the trolley.
        Vec3 down = at.add(0, DockhandEntity.TOP - 0.3, 0).subtract(hoist);
        double length = down.length();
        if (length < 1) return;
        poseStack.pushPose();
        poseStack.translate(hoist.x - at.x, hoist.y - at.y, hoist.z - at.z);
        Vec3 dir = down.scale(1 / length);
        poseStack.mulPose(new Quaternionf().rotationTo(new Vector3f(0, -1, 0), dir.toVector3f()));
        for (int i = 1; i <= Mth.floor(length); i++) {
            poseStack.pushPose();
            poseStack.translate(-0.5, -i, -0.5);
            blocks.renderSingleBlock(Blocks.CHAIN.defaultBlockState(), poseStack, buffers, packedLight, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
        poseStack.popPose();
    }
}
