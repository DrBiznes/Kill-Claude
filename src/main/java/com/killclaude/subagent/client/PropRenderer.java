package com.killclaude.subagent.client;

import com.killclaude.KcIds;
import com.killclaude.ranch.sewing.client.GrandLook;
import com.killclaude.subagent.PropEntity;
import com.killclaude.subagent.SubagentProps;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.Color;

/**
 * The Subagents' props. The fireball and the shield stay with their owner as they are drawn, not where the server last had them, and the
 * vending machine turns as its body does, about its middle.
 */
final class PropRenderer<T extends PropEntity> extends GeoEntityRenderer<T> {
    private final ShapeSkins skins;

    /** @param shape the model is subagent_&lt;shape&gt;; fit: where the pet's clothes sit on it, or null if nowhere */
    PropRenderer(EntityRendererProvider.Context context, String shape, ClothesLayer.@Nullable Fit fit) {
        super(context, new DefaultedEntityGeoModel<>(KcIds.id("subagent_" + shape)));
        this.skins = new ShapeSkins(shape);
        if (fit != null) addRenderLayer(new ClothesLayer<>(this, prop -> fit));
    }

    @Override
    public Color getRenderColor(T prop, float partialTick, int light) {
        return Color.ofOpaque(GrandLook.tint(prop));
    }

    @Override
    public ResourceLocation getTextureLocation(T prop) {
        return skins.of(prop.skin());
    }

    @Override
    public void render(T prop, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        Entity owner = prop.level().getEntity(prop.ownerId());
        boolean shield = prop.getType() == SubagentProps.SHIELD.get();
        if (owner != null && (shield || prop.getType() == SubagentProps.FIREBALL.get())) {
            Vec3 want = shield ? owner.getEyePosition(partialTick).add(owner.getViewVector(partialTick).scale(1.3)).add(0, -0.45 * prop.big(), 0) : owner.getPosition(partialTick);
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
        // The flower opens towards its owner, and what has a face looks at them.
        if (prop.getType() == SubagentProps.FLOWER.get() || prop.getType() == SubagentProps.BLACK_HOLE.get() || prop.getType() == SubagentProps.CAN.get()) facing += 180;
        // It and the shield are smaller than modelled, so that they are seen past.
        if (prop.getType() == SubagentProps.FLOWER.get()) pose.scale(0.6f, 0.6f, 0.6f);
        if (prop.getType() == SubagentProps.SHIELD.get()) pose.scale(0.55f, 0.55f, 0.55f);
        pose.scale(prop.big(), prop.big(), prop.big());
        pose.mulPose(Axis.YP.rotationDegrees(180 - facing));
    }
}
