package com.killclaude.subagent.client;

import com.killclaude.KcIds;
import com.killclaude.subagent.PropEntity;
import com.killclaude.subagent.SubagentProps;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * The Subagents' props. The fireball and the shield stay with their owner as they are drawn, not where the server last had them, and the
 * vending machine turns as its body does, about its middle.
 */
final class PropRenderer<T extends PropEntity> extends GeoEntityRenderer<T> {
    PropRenderer(EntityRendererProvider.Context context, String name) {
        super(context, new DefaultedEntityGeoModel<>(KcIds.id(name)));
    }

    @Override
    public void render(T prop, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        Entity owner = prop.level().getEntity(prop.ownerId());
        boolean shield = prop.getType() == SubagentProps.SHIELD.get();
        if (owner != null && (shield || prop.getType() == SubagentProps.FIREBALL.get())) {
            Vec3 want = shield ? owner.getEyePosition(partialTick).add(owner.getViewVector(partialTick).scale(1.3)).add(0, -0.45, 0) : owner.getPosition(partialTick);
            Vec3 off = want.subtract(prop.getPosition(partialTick));
            pose.translate(off.x, off.y, off.z);
        }
        super.render(prop, yaw, partialTick, pose, buffers, light);
        pose.popPose();
    }

    @Override
    protected void applyRotations(T prop, PoseStack pose, float age, float yaw, float partialTick, float scale) {
        if (prop.getType() == SubagentProps.VENDING.get()) {
            // Its position is the middle of the body, the model stands on its feet.
            pose.mulPose(prop.turned());
            // Its front to whoever ordered it: it was spawned looking the way they did.
            pose.mulPose(Axis.YP.rotationDegrees(-prop.getYRot()));
            pose.translate(0, -1, 0);
            return;
        }
        Entity owner = prop.level().getEntity(prop.ownerId());
        boolean follows = owner != null && (prop.getType() == SubagentProps.FIREBALL.get() || prop.getType() == SubagentProps.SHIELD.get());
        float facing = follows ? owner.getViewYRot(partialTick) : Mth.rotLerp(partialTick, prop.yRotO, prop.getYRot());
        // The flower opens towards its owner. It and the shield are smaller than modelled, so that they are seen past.
        if (prop.getType() == SubagentProps.FLOWER.get()) {
            facing += 180;
            pose.scale(0.6f, 0.6f, 0.6f);
        }
        if (prop.getType() == SubagentProps.SHIELD.get()) pose.scale(0.55f, 0.55f, 0.55f);
        pose.mulPose(Axis.YP.rotationDegrees(180 - facing));
    }
}
