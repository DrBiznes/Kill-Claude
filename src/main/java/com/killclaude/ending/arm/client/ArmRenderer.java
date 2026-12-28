package com.killclaude.ending.arm.client;

import com.killclaude.ending.arm.ArmEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** The arm out of plain blocks, until its model comes (docs/FINALE.md §6, F1). Its upper side is where the firm ground lies. */
public final class ArmRenderer extends EntityRenderer<ArmEntity> {
    private static final float REACH = (float) Math.hypot(ArmEntity.LENGTH, ArmEntity.RISE), LYING = (float) (Mth.atan2(ArmEntity.RISE, ArmEntity.LENGTH) * Mth.RAD_TO_DEG);
    /** Straight up would hide it behind the camera's edge. */
    private static final float RAISED = -62;
    private static final float WIDE = (float) ArmEntity.WIDTH;

    public ArmRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(ArmEntity arm) {
        return InventoryMenu.BLOCK_ATLAS;
    }

    @Override
    public void render(ArmEntity arm, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(arm, yaw, partialTick, pose, buffers, light);
        ArmEntity.State state = arm.state();
        float since = arm.since(partialTick);
        pose.pushPose();
        // From here on z runs from the shoulder to the hand, along the floor.
        pose.mulPose(Axis.YP.rotationDegrees(-arm.way()));
        if (state == ArmEntity.State.WARNING || state == ArmEntity.State.FALLING) strip(since, state == ArmEntity.State.FALLING, pose, buffers);
        // The body it hangs on.
        box(Blocks.GRAY_CONCRETE, 0, -6, -4.5f, 7, 16, 5, pose, buffers, light);
        clamp(arm, state, since, pose, buffers, light);
        pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(arm.down(partialTick), RAISED, LYING)));
        for (int i = 0; i < 4; i++) {
            float from = 2 + i * (REACH - 6) / 4, long4 = (REACH - 6) / 4;
            box(i % 2 == 0 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.GRAY_CONCRETE, 0, -1.25f, from + long4 / 2, WIDE - i % 2 * 0.3f, 2.5f - i % 2 * 0.1f, long4, pose, buffers, light);
        }
        box(Blocks.BLACK_CONCRETE, 0, -1.5f, REACH - 2, WIDE + 1, 3, 4, pose, buffers, light);
        // A lit line down its middle: this way up.
        if (state == ArmEntity.State.RESTING) box(Blocks.WHITE_CONCRETE, 0, 0.01f, REACH / 2, 0.5f, 0.06f, REACH - 5, pose, buffers, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    /** Where it will come down. It fills from the shoulder outwards, and is full when the arm falls. */
    private static void strip(float since, boolean falling, PoseStack pose, MultiBufferSource buffers) {
        float down = (float) -ArmEntity.RISE + 0.04f, length = (float) ArmEntity.LENGTH, full = falling ? 1 : Mth.clamp(since / ArmEntity.WARN, 0, 1);
        for (int side = -1; side <= 1; side += 2) box(Blocks.WHITE_CONCRETE, side * 2.5f, down, length / 2, 0.25f, 0.06f, length, pose, buffers, LightTexture.FULL_BRIGHT);
        box(Blocks.WHITE_CONCRETE, 0, down, length, 5.25f, 0.06f, 0.25f, pose, buffers, LightTexture.FULL_BRIGHT);
        if (full > 0) box(Blocks.WHITE_CONCRETE, 0, down - 0.02f, length * full / 2, 5, 0.06f, length * full, pose, buffers, LightTexture.FULL_BRIGHT);
    }

    /** The thing to break, teal while it can be hurt. */
    private static void clamp(ArmEntity arm, ArmEntity.State state, float since, PoseStack pose, MultiBufferSource buffers, int light) {
        if (state == ArmEntity.State.BROKEN) return;
        boolean open = state == ArmEntity.State.RESTING;
        float beat = open ? 1 + 0.06f * Mth.sin(since * 0.3f) : 1;
        Block block = arm.hurtTime > 0 ? Blocks.WHITE_CONCRETE : open ? Blocks.DIAMOND_BLOCK : Blocks.IRON_BLOCK;
        box(block, 0, 1.5f, 0, 2.6f * beat, 2.8f * beat, 2.6f * beat, pose, buffers, open ? LightTexture.FULL_BRIGHT : light);
    }

    /** One block's texture on a box of any size round a point. */
    private static void box(Block block, float x, float y, float z, float w, float h, float d, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(x - w / 2, y - h / 2, z - d / 2);
        pose.scale(w, h, d);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(block.defaultBlockState(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
