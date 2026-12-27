package com.killclaude.world.hub.client;

import com.killclaude.KcIds;
import com.killclaude.layout.Wings;
import com.killclaude.meta.Branches;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.rooms.content.hub.HubCorners;
import com.killclaude.rooms.content.hub.HubLayout;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * The wool in the hub's monument (docs/HUB.md §2). Drawn on each player's own screen and never placed: up to four people stand
 * in the same hub, and each has finished other branches.
 */
final class MonumentWool {
    private MonumentWool() {}

    private static final double SEEN_FROM = 96;
    /** A little smaller than its niche, so that it sits in it. */
    private static final float SIZE = 0.875f;

    static void render(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || level == null) return;
        if (level.dimension() != KcIds.HUB && level.dimension() != KcIds.HUB_BEFORE) return;
        Vec3 camera = event.getCamera().getPosition();
        if (!HubLayout.LAND.world(HubCorners.SLOTS.getFirst()).closerToCenterThan(camera, SEEN_FROM)) return;
        Branches mine = MyProfile.get(Branches.PART);
        List<Wings.Wing> wings = Wings.all();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        for (int i = 0; i < Math.min(wings.size(), HubCorners.SLOTS.size()); i++) {
            BlockPos at = HubLayout.LAND.world(HubCorners.SLOTS.get(i));
            // Not over a hole in the air while the land is still being put down.
            if (!mine.has(wings.get(i).id()) || level.isEmptyBlock(at.below()) || !event.getFrustum().isVisible(new AABB(at))) continue;
            pose.pushPose();
            pose.translate(at.getX() + 0.5 - camera.x, at.getY() - camera.y, at.getZ() + 0.5 - camera.z);
            pose.scale(SIZE, SIZE, SIZE);
            pose.translate(-0.5, 0, -0.5);
            mc.getBlockRenderer().renderSingleBlock(wings.get(i).wool().defaultBlockState(), pose, buffers, LevelRenderer.getLightColor(level, at), OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        buffers.endBatch(Sheets.solidBlockSheet());
    }
}
