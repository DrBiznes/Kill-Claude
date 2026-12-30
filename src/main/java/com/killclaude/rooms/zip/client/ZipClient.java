package com.killclaude.rooms.zip.client;

import com.killclaude.KcIds;
import com.killclaude.rooms.zip.ZipModule;
import com.killclaude.rooms.zip.ZipTrolleyEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Draws a zipline's trolley: two wheels on the cable, a housing, a strap, and a bar with yellow grips. The texture is from {@code art/blocks/prop_blocks.py}. */
public final class ZipClient {
    private ZipClient() {}

    private static final ResourceLocation TEXTURE = KcIds.id("textures/entity/zip_trolley.png");

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(ZipModule.TROLLEY.get(), Trolley::new));
    }

    private static final class Trolley extends EntityRenderer<ZipTrolleyEntity> {
        Trolley(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(ZipTrolleyEntity trolley, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int packed) {
            Vec3 way = trolley.way();
            // Its own light is that of the air under the cable, not of a post it may stand in.
            int light = LevelRenderer.getLightColor(trolley.level(), BlockPos.containing(trolley.getX(), trolley.getY() + 0.3, trolley.getZ()));
            VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
            pose.pushPose();
            pose.translate(0, ZipTrolleyEntity.BELOW, 0);
            pose.mulPose(Axis.YP.rotation((float) Mth.atan2(way.x, way.z)));
            pose.pushPose();
            pose.mulPose(Axis.XP.rotation((float) Math.atan2(-way.y, way.horizontalDistance())));
            // The cable runs between the cheeks of the housing, under the wheels.
            box(pose, out, -0.09, -0.2, -0.3, 0.09, 0.02, 0.3, 0, 0, 0.5f, 0.25f, light);
            for (double z : new double[] {-0.17, 0.17}) box(pose, out, -0.04, 0.0, z - 0.11, 0.04, 0.22, z + 0.11, 0, 0.25f, 0.25f, 0.5f, light);
            pose.popPose();
            // What hangs, hangs straight down.
            box(pose, out, -0.035, -0.62, -0.035, 0.035, -0.18, 0.035, 0, 0.5f, 0.1f, 0.75f, light);
            box(pose, out, -0.42, -0.69, -0.045, 0.42, -0.6, 0.045, 0, 0.78f, 1, 0.97f, light);
            pose.popPose();
        }

        /** Every side takes the same piece of the texture. */
        private static void box(PoseStack stack, VertexConsumer out, double x0, double y0, double z0, double x1, double y1, double z1, float u0, float v0, float u1, float v1, int light) {
            PoseStack.Pose pose = stack.last();
            float a = (float) x0, b = (float) y0, c = (float) z0, d = (float) x1, e = (float) y1, f = (float) z1;
            quad(pose, out, a, e, c, d, e, c, d, b, c, a, b, c, 0, 0, -1, u0, v0, u1, v1, light);
            quad(pose, out, d, e, f, a, e, f, a, b, f, d, b, f, 0, 0, 1, u0, v0, u1, v1, light);
            quad(pose, out, a, e, f, a, e, c, a, b, c, a, b, f, -1, 0, 0, u0, v0, u1, v1, light);
            quad(pose, out, d, e, c, d, e, f, d, b, f, d, b, c, 1, 0, 0, u0, v0, u1, v1, light);
            quad(pose, out, a, e, f, d, e, f, d, e, c, a, e, c, 0, 1, 0, u0, v0, u1, v1, light);
            quad(pose, out, a, b, c, d, b, c, d, b, f, a, b, f, 0, -1, 0, u0, v0, u1, v1, light);
        }

        private static void quad(PoseStack.Pose pose, VertexConsumer out, float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3,
                float nx, float ny, float nz, float u0, float v0, float u1, float v1, int light) {
            vertex(pose, out, x0, y0, z0, u0, v0, nx, ny, nz, light);
            vertex(pose, out, x1, y1, z1, u1, v0, nx, ny, nz, light);
            vertex(pose, out, x2, y2, z2, u1, v1, nx, ny, nz, light);
            vertex(pose, out, x3, y3, z3, u0, v1, nx, ny, nz, light);
        }

        private static void vertex(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, float u, float v, float nx, float ny, float nz, int light) {
            out.addVertex(pose, x, y, z).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        }

        @Override
        public ResourceLocation getTextureLocation(ZipTrolleyEntity trolley) {
            return TEXTURE;
        }
    }
}
