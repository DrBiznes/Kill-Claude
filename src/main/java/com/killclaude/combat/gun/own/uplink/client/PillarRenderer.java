package com.killclaude.combat.gun.own.uplink.client;

import com.killclaude.combat.gun.own.client.GunDraw;
import com.killclaude.combat.gun.own.uplink.PillarShot;
import com.killclaude.combat.gun.own.uplink.Uplink;
import com.killclaude.combat.gun.own.uplink.UplinkTuning;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;

/** Uplink's pillar. A finder closes on the spot while a satellite drops out of the sky and unfolds. Then its light comes down, and as long as one fires a line of data runs up to it from the gun. */
final class PillarRenderer extends EntityRenderer<PillarShot> {
    private static final ResourceLocation DATA = GunDraw.texture(Uplink.GUN, "data");

    PillarRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @Override
    public boolean shouldRender(PillarShot shot, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(PillarShot shot, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = shot.tickCount + partial, lock = UplinkTuning.UPLINK_LOCK, radius = (float) UplinkTuning.UPLINK_RADIUS;
        Vec3 foot = shot.getPosition(partial);
        float high = Sky.height(shot.level(), foot, shot), coming = Math.min(1, age / (lock * 0.7f)), part = Mth.clamp((age - lock) / 2.5f, 0, 1);
        Sky.satellite(pose, buffers, high, age, coming, Mth.clamp((age - lock * 0.45f) / (lock * 0.6f), 0, 1));
        if (part <= 0) Sky.ground(pose, buffers, radius * (1.7f - 0.7f * age / lock), age * 12, 1, 0.35f * age / lock);
        else {
            Sky.ground(pose, buffers, radius, -age * 5, 1, 0.9f);
            // It comes down with a flash that is wider than what stays.
            Sky.light(pose, buffers, high, radius * (1 + 0.45f * Math.max(0, 1 - (age - lock) / 6)), part, age);
        }
        if (shot.level().getEntity(shot.shooterId()) instanceof LivingEntity shooter && age > 2) line(shooter, partial, foot, high, age, pose, buffers);
    }

    private void line(LivingEntity shooter, float partial, Vec3 foot, float high, float age, PoseStack pose, MultiBufferSource buffers) {
        Vec3 ahead = shooter.getViewVector(partial), right = Vec3.directionFromRotation(0, shooter.getViewYRot(partial) + 90);
        Vec3 from = shooter.getEyePosition(partial).add(ahead.scale(1.2)).add(right.scale(0.35)).add(0, -0.25, 0).subtract(foot), to = new Vec3(0, high + 1.5, 0);
        Vec3 eye = entityRenderDispatcher.camera.getPosition().subtract(foot);
        float along = (float) to.distanceTo(from) / 2;
        GunDraw.ribbon(pose, GunDraw.solid(buffers, DATA), from, to, eye, 0.05f, along, -age * 0.35f, 0xE0000000 | Sky.BLUE);
        GunDraw.ribbon(pose, GunDraw.lit(buffers, DATA), from, to, eye, 0.09f, along, -age * 0.35f, 0x90000000 | Sky.BLUE);
    }

    @Override
    public ResourceLocation getTextureLocation(PillarShot shot) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
