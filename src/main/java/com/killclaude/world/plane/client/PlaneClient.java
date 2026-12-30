package com.killclaude.world.plane.client;

import com.killclaude.KcIds;
import com.killclaude.world.plane.PaperPlaneEntity;
import com.killclaude.world.plane.PlaneModule;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client side of the paper plane: four flat sheets, as a folded letter has. Its texture is the letter laid flat, by {@code art/plane/plane_texture.py}. */
public final class PlaneClient {
    private PlaneClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(PlaneModule.PLANE.get(), Renderer::new));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, PlaneClient::onClick);
    }

    /** Our weapons take the right click for themselves, and most people in the hub hold one. */
    private static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft game = Minecraft.getInstance();
        if (!event.isUseItem() || event.isCanceled() || game.player == null || game.gameMode == null) return;
        if (!(game.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof PaperPlaneEntity plane) || plane.isFlying()) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        // The weapons read the button itself, so for them this press is over.
        event.getKeyMapping().setDown(false);
        game.gameMode.interact(game.player, plane, InteractionHand.MAIN_HAND);
    }

    /** Half the sheet from the middle fold out: up the side of the fold, then along the wing. */
    private static final double SIDE = 0.67, WING = 1.05;
    /** Nose, the fold's lower end at the back, and on the left the fold's upper end and the wing's tip. It flies towards +z. */
    private static final Vec3 NOSE = new Vec3(0, 0.3, 1.8), KEEL = new Vec3(0, 0.02, -1.3), TOP = new Vec3(0.3, 0.62, -1.3), TIP = new Vec3(0.3 + WING, 0.7, -1.3);

    private static final class Renderer extends EntityRenderer<PaperPlaneEntity> {
        private static final ResourceLocation TEXTURE = KcIds.id("textures/entity/paper_plane.png");
        private static final RenderType PAPER = RenderType.entityCutoutNoCull(TEXTURE);

        Renderer(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius = 0.9f;
        }

        @Override
        public void render(PaperPlaneEntity plane, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            // Over its rider's head, and it turns about their hands.
            pose.translate(0, Mth.lerp(partial, plane.liftO, plane.lift), 0);
            pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, plane.yRotO, plane.getYRot())));
            pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partial, plane.xRotO, plane.getXRot())));
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partial, plane.rollO, plane.roll)));
            VertexConsumer out = buffers.getBuffer(PAPER);
            for (int side : new int[] {1, -1}) {
                sheet(pose.last(), out, light, side, KEEL, 0, TOP, SIDE);
                sheet(pose.last(), out, light, side, TOP, SIDE, TIP, SIDE + WING);
            }
            pose.popPose();
            super.render(plane, yaw, partial, pose, buffers, light);
        }

        /** A triangle from the nose to two points at the back, which lie {@code a} and {@code b} from the middle fold on the flat sheet. */
        private static void sheet(PoseStack.Pose pose, VertexConsumer out, int light, int side, Vec3 from, double a, Vec3 to, double b) {
            Vec3 p = mirror(from, side), q = mirror(to, side), normal = p.subtract(NOSE).cross(q.subtract(NOSE)).normalize();
            if (normal.y < 0) normal = normal.reverse();
            point(pose, out, light, NOSE, 0, side, normal);
            point(pose, out, light, p, a, side, normal);
            point(pose, out, light, q, b, side, normal);
            point(pose, out, light, q, b, side, normal);
        }

        private static Vec3 mirror(Vec3 p, int side) {
            return new Vec3(p.x * side, p.y, p.z);
        }

        private static void point(PoseStack.Pose pose, VertexConsumer out, int light, Vec3 p, double across, int side, Vec3 normal) {
            float u = (float) (0.5 + side * across / (2 * (SIDE + WING))), v = (float) ((NOSE.z - p.z) / (NOSE.z - KEEL.z));
            out.addVertex(pose, (float) p.x, (float) p.y, (float) p.z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                    .setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
        }

        @Override
        public ResourceLocation getTextureLocation(PaperPlaneEntity plane) {
            return TEXTURE;
        }
    }
}
