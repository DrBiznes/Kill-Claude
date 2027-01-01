package com.killclaude.combat.gun.shot.client;

import com.killclaude.combat.gun.shot.OwnShot;
import com.killclaude.enemy.client.KcRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;

/** A shot made of plain boxes, always bright. A box is six corners in sixteenths of a block round the middle of the shot, and a colour. */
public abstract class ShotRenderer<T extends OwnShot> extends EntityRenderer<T> {
    /** Ticks in which it slides from the gun onto its true way, which starts at the eye and would fill the view. */
    private static final float FROM_GUN = 3;

    public static final int TEAL = 0x1AF2D9, TEAL_DARK = 0x0B6E66;

    protected ShotRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    /** Whether it is drawn smaller close to your eyes, where it would hide what you aim at. */
    protected boolean small(T shot) {
        return true;
    }

    /** The pose stands in the middle of the shot. */
    protected abstract void draw(T shot, float age, float partial, PoseStack pose, MultiBufferSource buffers);

    @Override
    public final void render(T shot, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = shot.tickCount + partial;
        pose.pushPose();
        if (age < FROM_GUN && Minecraft.getInstance().level.getEntity(shot.shooterId()) instanceof LivingEntity shooter) {
            float f = age / FROM_GUN;
            Vec3 look = shooter.getViewVector(partial), side = new Vec3(-look.z, 0, look.x).normalize();
            Vec3 off = side.scale(0.3).add(0, -0.25, 0).scale(1 - f);
            pose.translate(off.x, off.y, off.z);
        }
        if (small(shot)) {
            float size = (float) Mth.clamp(shot.getPosition(partial).distanceTo(entityRenderDispatcher.camera.getPosition()) / 7, 0.15, 1);
            pose.scale(size, size, size);
        }
        draw(shot, age, partial, pose, buffers);
        pose.popPose();
    }

    protected static void boxes(PoseStack pose, MultiBufferSource buffers, float[][] corners, int[] colours) {
        VertexConsumer solid = buffers.getBuffer(KcRenderTypes.SOLID);
        for (int i = 0; i < corners.length; i++) box(solid, pose, corners[i], colours[i], 255);
    }

    protected static void box(VertexConsumer to, PoseStack pose, float[] c, int rgb, int alpha) {
        KcRenderTypes.box(to, pose.last(), c[0] / 16, c[1] / 16, c[2] / 16, c[3] / 16, c[4] / 16, c[5] / 16, rgb, alpha);
    }

    @Override
    public ResourceLocation getTextureLocation(T shot) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
