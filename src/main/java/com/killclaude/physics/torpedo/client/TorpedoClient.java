package com.killclaude.physics.torpedo.client;

import com.killclaude.physics.torpedo.Spent;
import com.killclaude.physics.torpedo.TorpedoBlock;
import com.killclaude.physics.torpedo.TorpedoEntity;
import com.killclaude.physics.torpedo.TorpedoModule;
import com.killclaude.physics.torpedo.Tube;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Draws a torpedo in flight out of the pieces it is as a body. Its screw turns. */
public final class TorpedoClient {
    private TorpedoClient() {}

    /** Radians a tick, and the ticks before the shot in which the screw gets there. */
    private static final double TURNS = 0.7, RUN_UP = 30;

    public static void init(IEventBus modBus) {
        // Drawn with the world and not as an entity: one is hidden while the bit of air it stands in was never looked at.
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(TorpedoModule.TORPEDO.get(), NoopRenderer::new));
        NeoForge.EVENT_BUS.addListener(TorpedoClient::render);
    }

    private static void render(RenderLevelStageEvent event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || level == null) return;
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        boolean any = false;
        for (Entity entity : level.entitiesForRendering()) {
            if (!(entity instanceof TorpedoEntity torpedo) || torpedo.tube() == null) continue;
            draw(level, torpedo, event.getPoseStack(), buffers, event.getCamera().getPosition(), partial);
            any = true;
        }
        if (any) buffers.endBatch();
    }

    private static void draw(ClientLevel level, TorpedoEntity torpedo, PoseStack pose, MultiBufferSource buffers, Vec3 camera, float partial) {
        Tube tube = torpedo.tube();
        double flown = torpedo.flown(partial);
        Vec3 way = tube.speed().subtract(0, Tube.FALL * Math.max(0, flown), 0), at = torpedo.getPosition(partial).subtract(0, Tube.SADDLE, 0);
        int light = LevelRenderer.getLightColor(level, BlockPos.containing(at));
        pose.pushPose();
        pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(way.x, way.z)));
        pose.mulPose(Axis.XP.rotation((float) -Math.atan2(way.y, way.horizontalDistance())));
        // It turns about its own length, slowly enough to sit on.
        pose.mulPose(Axis.ZP.rotation((float) Math.sin(flown * 0.15) * 0.12f));
        pose.translate(-0.5, -0.5, -Spent.LONG / 2.0);
        for (int i = 0; i < Spent.LONG; i++) piece(i == 0 ? TorpedoBlock.STERN : i, i, pose, buffers, light);
        pose.translate(0.5, 0.5, 0);
        // It runs up while you wait in the tube.
        double turned = flown > 0 ? flown * TURNS : Math.pow(Math.max(0, flown + RUN_UP), 2) * TURNS / (2 * RUN_UP) - RUN_UP * TURNS / 2;
        pose.mulPose(Axis.ZP.rotation((float) (turned % (2 * Math.PI))));
        pose.translate(-0.5, -0.5, 0);
        piece(TorpedoBlock.SCREW, 0, pose, buffers, light);
        pose.popPose();
    }

    private static void piece(int part, int along, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0, 0, along);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(Spent.piece(part), pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
