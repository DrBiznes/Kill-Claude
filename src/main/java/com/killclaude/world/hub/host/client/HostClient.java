package com.killclaude.world.hub.host.client;

import com.killclaude.client.SpeechBubble;
import com.killclaude.world.hub.client.HubClient;
import com.killclaude.world.hub.host.HostEntity;
import com.killclaude.world.hub.host.HubClaude;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Draws Claude like the hub's other people, and the line of his fishing rod. */
public final class HostClient {
    private HostClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(HubClaude.HOST.get(), Renderer::new));
    }

    private static final class Renderer extends HubClient.Talker<HostEntity> {
        private static final int PARTS = 16;

        Renderer(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        @Override
        public ResourceLocation getTextureLocation(HostEntity entity) {
            return HubClient.skin(entity.skin());
        }

        @Override
        protected SpeechBubble.Look look(HostEntity entity) {
            return SpeechBubble.Look.CLAUDE;
        }

        @Override
        public void render(HostEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            super.render(entity, yaw, partialTick, pose, buffers, light);
            entity.line().ifPresent(water -> line(entity, water, partialTick, pose, buffers));
        }

        /** From the rod's tip down into the water, hanging a little, as vanilla draws it. */
        private static void line(HostEntity entity, BlockPos water, float partialTick, PoseStack pose, MultiBufferSource buffers) {
            float turn = Mth.lerp(partialTick, entity.yBodyRotO, entity.yBodyRot) * Mth.DEG_TO_RAD;
            Vec3 ahead = new Vec3(-Mth.sin(turn), 0, Mth.cos(turn)), right = new Vec3(-ahead.z, 0, ahead.x);
            Vec3 tip = ahead.scale(1.15).add(right.scale(0.35)).add(0, 1.75, 0);
            Vec3 way = Vec3.atBottomCenterOf(water).add(0, 0.9, 0).subtract(entity.getPosition(partialTick)).subtract(tip);
            VertexConsumer out = buffers.getBuffer(RenderType.lineStrip());
            for (int i = 0; i <= PARTS; i++) {
                Vec3 a = on(tip, way, i), d = on(tip, way, i + 1).subtract(a).normalize();
                out.addVertex(pose.last(), (float) a.x, (float) a.y, (float) a.z).setColor(0xFF101010).setNormal(pose.last(), (float) d.x, (float) d.y, (float) d.z);
            }
        }

        private static Vec3 on(Vec3 from, Vec3 way, int i) {
            double t = (double) i / PARTS;
            return from.add(way.x * t, way.y * (t * t + t) / 2, way.z * t);
        }
    }
}
