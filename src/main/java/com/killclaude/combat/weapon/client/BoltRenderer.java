package com.killclaude.combat.weapon.client;

import com.killclaude.combat.weapon.BoltEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a bolt as a short fullbright teal streak trailing behind its head: an opaque core and an
 * additive halo, each two crossed quads along the flight direction. No texture, no lighting.
 */
final class BoltRenderer extends EntityRenderer<BoltEntity> {
    BoltRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BoltEntity bolt, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (bolt.isSpent()) return;
        Vec3 velocity = bolt.getDeltaMovement();
        double speed = velocity.length();
        if (speed < 1.0e-4) return;
        Vec3 dir = velocity.scale(1.0 / speed);

        boolean charged = bolt.isCharged();
        // The tail never reaches back past where the bolt was first seen.
        double flown = (bolt.tickCount + partialTick) * speed + 0.3;
        float length = (float) Math.min(charged ? 3.2 : 1.6, flown);
        float core = charged ? 0.07f : 0.04f;
        float halo = charged ? 0.20f : 0.11f;

        Vec3 side = dir.cross(Math.abs(dir.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 up = dir.cross(side).normalize();
        Vec3 tail = dir.scale(-length);

        PoseStack.Pose pose = poseStack.last();
        VertexConsumer solid = buffer.getBuffer(RenderType.debugQuads());
        // Each quad is emitted twice (see streak), so 160 alpha lands near opaque. Saturated, not white:
        // white belongs to the enemy colour language.
        streak(solid, pose, tail, side, core, 60, 255, 225, 160);
        streak(solid, pose, tail, up, core, 60, 255, 225, 160);
        VertexConsumer glow = buffer.getBuffer(RenderType.lightning());
        streak(glow, pose, tail, side, halo, 0, 220, 200, 120);
        streak(glow, pose, tail, up, halo, 0, 220, 200, 120);
    }

    /** One quad from the head (origin) to the tail, {@code halfWidth} either side along {@code across}. Fades at the tail. */
    private static void streak(VertexConsumer consumer, PoseStack.Pose pose, Vec3 tail, Vec3 across, float halfWidth,
                               int r, int g, int b, int a) {
        float ax = (float) across.x * halfWidth;
        float ay = (float) across.y * halfWidth;
        float az = (float) across.z * halfWidth;
        float tx = (float) tail.x;
        float ty = (float) tail.y;
        float tz = (float) tail.z;
        int tailAlpha = a / 4;
        consumer.addVertex(pose, -ax, -ay, -az).setColor(r, g, b, a);
        consumer.addVertex(pose, ax, ay, az).setColor(r, g, b, a);
        consumer.addVertex(pose, tx + ax, ty + ay, tz + az).setColor(r, g, b, tailAlpha);
        consumer.addVertex(pose, tx - ax, ty - ay, tz - az).setColor(r, g, b, tailAlpha);
        // Again with the opposite winding: the lightning render type culls back faces.
        consumer.addVertex(pose, tx - ax, ty - ay, tz - az).setColor(r, g, b, tailAlpha);
        consumer.addVertex(pose, tx + ax, ty + ay, tz + az).setColor(r, g, b, tailAlpha);
        consumer.addVertex(pose, ax, ay, az).setColor(r, g, b, a);
        consumer.addVertex(pose, -ax, -ay, -az).setColor(r, g, b, a);
    }

    @Override
    public ResourceLocation getTextureLocation(BoltEntity bolt) {
        // Unused: the streak is untextured. The renderer contract still needs a valid location.
        return InventoryMenu.BLOCK_ATLAS;
    }
}
