package com.killclaude.combat.gun.own.popupblocker.client;

import com.killclaude.combat.gun.own.client.GunModel;
import com.killclaude.combat.gun.own.popupblocker.PopupBlocker;
import com.killclaude.combat.gun.own.popupblocker.WindowShot;
import com.killclaude.combat.gun.shot.client.ShotRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** A little window with a bar and a cross. One that sticks to somebody pops open and hangs before them on the side you look from, so all of them can be counted. */
final class WindowRenderer extends ShotRenderer<WindowShot> {
    /** Where each hangs, in halves of its target's width and height, and how it is tilted. */
    private static final float[][] SLOTS = {{0, 0.25f, 4}, {-0.55f, -0.15f, -7}, {0.55f, 0, 8}, {-0.25f, 0.7f, -4}, {0.25f, -0.55f, 5}};

    private final GunModel window = new GunModel(PopupBlocker.GUN, "window");

    WindowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected boolean small(WindowShot window) {
        return window.target() < 0;
    }

    @Override
    protected void draw(WindowShot shot, float age, float partial, PoseStack pose, MultiBufferSource buffers) {
        Entity on = shot.target() < 0 ? null : shot.level().getEntity(shot.target());
        Camera camera = entityRenderDispatcher.camera;
        if (on == null) {
            // As it leaves it is inside the shooter's own eyes, and would fill them.
            if (shot.getPosition(partial).distanceToSqr(camera.getPosition()) < 2.2) return;
            Vec3 way = shot.getDeltaMovement();
            pose.mulPose(Axis.YP.rotation((float) Mth.atan2(-way.x, -way.z)));
            pose.mulPose(Axis.ZP.rotationDegrees(age * 25));
        } else {
            Vec3 middle = on.getPosition(partial).add(0, on.getBbHeight() / 2, 0), off = middle.subtract(shot.getPosition(partial));
            Vec3 toEye = camera.getPosition().subtract(middle).multiply(1, 0, 1);
            toEye = toEye.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : toEye.normalize();
            float[] slot = SLOTS[Math.floorMod(shot.slot(), SLOTS.length)];
            Vec3 side = new Vec3(toEye.z, 0, -toEye.x);
            double half = Math.max(0.3, on.getBbWidth() / 2);
            // Each a little nearer than the one before, or they would flicker where they overlap.
            off = off.add(toEye.scale(on.getBbWidth() / 2 + 0.2 + 0.07 * shot.slot())).add(side.scale(slot[0] * half)).add(0, slot[1] * on.getBbHeight() / 2, 0);
            pose.translate(off.x, off.y, off.z);
            pose.mulPose(Axis.YP.rotation((float) Mth.atan2(toEye.x, toEye.z)));
            pose.mulPose(Axis.ZP.rotationDegrees(slot[2]));
        }
        window.draw(pose, buffers, LightTexture.FULL_BRIGHT);
    }

    /** One that sticks is drawn away from where it is. */
    @Override
    public boolean shouldRender(WindowShot window, Frustum frustum, double x, double y, double z) {
        return window.target() >= 0 || super.shouldRender(window, frustum, x, y, z);
    }
}
