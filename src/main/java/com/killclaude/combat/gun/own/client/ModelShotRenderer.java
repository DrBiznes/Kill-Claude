package com.killclaude.combat.gun.own.client;

import com.killclaude.combat.gun.own.OwnGun;
import com.killclaude.combat.gun.shot.OwnShot;
import com.killclaude.combat.gun.shot.client.ShotRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A shot that is a {@link GunModel}, nose first. Extend it for one that does more than fly and spin. */
public class ModelShotRenderer<T extends OwnShot> extends ShotRenderer<T> {
    protected final GunModel model;
    private final float size, spin;

    /** @param size how many times the model's own @param spin degrees a tick round its way */
    public ModelShotRenderer(EntityRendererProvider.Context context, OwnGun gun, String name, float size, float spin) {
        super(context);
        this.model = new GunModel(gun, name);
        this.size = size;
        this.spin = spin;
    }

    /** Turns the pose so that the model looks where the shot goes. */
    protected static void ahead(PoseStack pose, Vec3 way) {
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(-way.x, -way.z)));
        pose.mulPose(Axis.XP.rotation((float) Mth.atan2(way.y, way.horizontalDistance())));
    }

    @Override
    protected void draw(T shot, float age, float partial, PoseStack pose, MultiBufferSource buffers) {
        ahead(pose, shot.getDeltaMovement());
        pose.mulPose(Axis.ZP.rotationDegrees(age * spin));
        pose.scale(size, size, size);
        // A shot is always bright: one has to see it in a dark room.
        model.draw(pose, buffers, LightTexture.FULL_BRIGHT, 0xFFFFFFFF, this::bend);
    }

    /** For parts that move by themselves. */
    protected void bend(String bone, PoseStack pose) {}
}
