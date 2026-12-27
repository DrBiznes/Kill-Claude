package com.killclaude.enemy.client;

import com.killclaude.enemy.EnemyProjectileEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/**
 * Code-drawn enemy projectile: a full-bright spinning cube in the colour-language colour, a dark rim
 * so it reads against a white floor, and a larger translucent shell for glow.
 *
 * Draw order matters and is kept by using a non-batched buffer source sequence:
 * rim (no depth write) -> core (depth write, paints over the rim's middle) -> shell.
 */
public class EnemyProjectileRenderer extends EntityRenderer<EnemyProjectileEntity> {
    private static final float CORE = EnemyProjectileEntity.SIZE * 0.5f;
    private static final float RIM = CORE + 0.045f;
    private static final float SHELL = CORE + 0.13f;
    private static final float QUESTION_PIXEL = 0.11f;
    private static final float SPIN_DEGREES_PER_TICK = 6f;

    // Per-face brightness so the cube keeps its form while spinning: -X, +X, -Y, +Y, -Z, +Z.
    private static final float[] FACE_SHADE = {0.80f, 0.80f, 0.62f, 1.00f, 0.90f, 0.90f};

    public EnemyProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0f;
    }

    @Override
    public void render(EnemyProjectileEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight) {
        int rgb = entity.color().rgb;
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        float age = entity.tickCount + partialTick;

        if (entity.isQuestion()) {
            question(entity, rgb, age, poseStack, bufferSource);
            return;
        }
        poseStack.pushPose();
        poseStack.translate(0.0, CORE, 0.0);
        if (entity.isGroundWave()) {
            // Low, wide slab hugging the floor.
            poseStack.translate(0.0, -CORE * 0.55, 0.0);
            poseStack.mulPose(Axis.YP.rotationDegrees(age * SPIN_DEGREES_PER_TICK));
            poseStack.scale(1.7f, 0.45f, 1.7f);
        } else {
            poseStack.mulPose(Axis.YP.rotationDegrees(age * SPIN_DEGREES_PER_TICK));
            poseStack.mulPose(Axis.XP.rotationDegrees(age * SPIN_DEGREES_PER_TICK * 0.7f));
        }
        PoseStack.Pose pose = poseStack.last();

        cube(bufferSource.getBuffer(KcRenderTypes.GLOW), pose, RIM, r / 5, g / 5, b / 5, 235, false);
        cube(bufferSource.getBuffer(KcRenderTypes.SOLID), pose, CORE, r, g, b, 255, true);
        float pulse = 0.85f + 0.15f * (float) Math.sin(age * 0.5f);
        cube(bufferSource.getBuffer(KcRenderTypes.GLOW), pose, SHELL, r, g, b, (int) (70 * pulse), false);

        poseStack.popPose();
    }

    /** Upright and swaying, or tipped back onto the floor if it is one to jump over. */
    private void question(EnemyProjectileEntity entity, int rgb, float age, PoseStack pose, MultiBufferSource buffers) {
        pose.pushPose();
        pose.translate(0, entity.isGroundWave() ? 0.2 : CORE, 0);
        pose.mulPose(Axis.YP.rotationDegrees(180 - entityRenderDispatcher.camera.getYRot()));
        if (entity.isGroundWave()) pose.mulPose(Axis.XP.rotationDegrees(-65));
        else pose.mulPose(Axis.ZP.rotationDegrees((float) Math.sin(age * 0.4f) * 14));
        Glyphs.draw(Glyphs.QUESTION, buffers.getBuffer(KcRenderTypes.SOLID), pose.last(), QUESTION_PIXEL, rgb);
        Glyphs.box(buffers.getBuffer(KcRenderTypes.GLOW), pose.last(), -0.34f, -0.44f, -0.1f, 0.34f, 0.44f, 0.1f, rgb, 55, false);
        pose.popPose();
    }

    private static void cube(VertexConsumer buffer, PoseStack.Pose pose, float h, int r, int g, int b, int a, boolean shaded) {
        face(buffer, pose, 0, shaded, r, g, b, a, -h, -h, -h, -h, -h, h, -h, h, h, -h, h, -h);
        face(buffer, pose, 1, shaded, r, g, b, a, h, -h, -h, h, h, -h, h, h, h, h, -h, h);
        face(buffer, pose, 2, shaded, r, g, b, a, -h, -h, -h, h, -h, -h, h, -h, h, -h, -h, h);
        face(buffer, pose, 3, shaded, r, g, b, a, -h, h, -h, -h, h, h, h, h, h, h, h, -h);
        face(buffer, pose, 4, shaded, r, g, b, a, -h, -h, -h, -h, h, -h, h, h, -h, h, -h, -h);
        face(buffer, pose, 5, shaded, r, g, b, a, -h, -h, h, h, -h, h, h, h, h, -h, h, h);
    }

    private static void face(VertexConsumer buffer, PoseStack.Pose pose, int face, boolean shaded, int r, int g, int b, int a,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3) {
        float shade = shaded ? FACE_SHADE[face] : 1f;
        KcRenderTypes.quad(buffer, pose, x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3,
                (int) (r * shade), (int) (g * shade), (int) (b * shade), a);
    }

    @Override
    public ResourceLocation getTextureLocation(EnemyProjectileEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
