package com.killclaude.utility.safemode.client;

import com.killclaude.enemy.client.KcRenderTypes;
import com.killclaude.utility.safemode.SafeModeDomeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;

/** A thin teal shell with white-teal ribs and a bright line on the floor. Faint enough to see out of. */
public class SafeModeDomeRenderer extends EntityRenderer<SafeModeDomeEntity> {
    private static final int AROUND = 32, UP = 8, RIB_EVERY = 4;
    /** Ticks it takes to swell to its size. */
    private static final float SWELLS = 4;

    public SafeModeDomeRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SafeModeDomeEntity dome, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float age = dome.tickCount + partialTick;
        // Going, it blinks.
        boolean thin = SafeModeDomeEntity.LASTS - age < SafeModeDomeEntity.FADES && (int) age % 8 < 4;
        float shade = thin ? 0.35f : 1;
        float radius = (float) SafeModeDomeEntity.RADIUS * Mth.clamp(age / SWELLS, 0.1f, 1);
        VertexConsumer buffer = buffers.getBuffer(KcRenderTypes.GLOW);
        PoseStack.Pose pose = poseStack.last();
        for (int i = 0; i < AROUND; i++) {
            for (int j = 0; j < UP; j++) band(buffer, pose, radius, i, i + 1, j, j + 1, 31, 212, 192, (int) (38 * shade));
            // Rings at the floor and half way up, and ribs to the top.
            band(buffer, pose, radius * 1.002f, i, i + 1, 0, 0.18f, 168, 255, 240, (int) (220 * shade));
            band(buffer, pose, radius * 1.002f, i, i + 1, UP / 2f, UP / 2f + 0.07f, 168, 255, 240, (int) (130 * shade));
            if (i % RIB_EVERY != 0) continue;
            for (int j = 0; j < UP; j++) band(buffer, pose, radius * 1.002f, i, i + 0.08f, j, j + 1, 168, 255, 240, (int) (130 * shade));
        }
        super.render(dome, yaw, partialTick, poseStack, buffers, light);
    }

    /** One patch of the half ball, between two turns and two heights, both counted in segments. */
    private static void band(VertexConsumer buffer, PoseStack.Pose pose, float radius, float from, float to, float low, float high, int r, int g, int b, int a) {
        float a0 = from / AROUND * Mth.TWO_PI, a1 = to / AROUND * Mth.TWO_PI;
        float h0 = low / UP * Mth.HALF_PI, h1 = high / UP * Mth.HALF_PI;
        float y0 = radius * Mth.sin(h0) + 0.03f, y1 = radius * Mth.sin(h1) + 0.03f;
        float r0 = radius * Mth.cos(h0), r1 = radius * Mth.cos(h1);
        KcRenderTypes.quad(buffer, pose,
                r0 * Mth.cos(a0), y0, r0 * Mth.sin(a0), r0 * Mth.cos(a1), y0, r0 * Mth.sin(a1),
                r1 * Mth.cos(a1), y1, r1 * Mth.sin(a1), r1 * Mth.cos(a0), y1, r1 * Mth.sin(a0),
                r, g, b, a);
    }

    @Override
    public ResourceLocation getTextureLocation(SafeModeDomeEntity dome) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
