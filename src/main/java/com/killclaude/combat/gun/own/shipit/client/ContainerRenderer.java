package com.killclaude.combat.gun.own.shipit.client;

import com.killclaude.combat.gun.own.client.GunDraw;
import com.killclaude.combat.gun.own.client.GunModel;
import com.killclaude.combat.gun.own.shipit.ContainerShot;
import com.killclaude.combat.gun.own.shipit.ShipIt;
import com.killclaude.combat.gun.own.shipit.ShipItTuning;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;

/** The container: a target of tape on the floor, the thing itself falling faster and faster, a squash as it lands, and its doors fly open. */
final class ContainerRenderer extends EntityRenderer<ContainerShot> {
    private static final float HIGH = 26, SIZE = 4;

    private final GunModel model = new GunModel(ShipIt.GUN, "container");
    private final ResourceLocation marker = GunDraw.texture(ShipIt.GUN, "marker"), shadow = GunDraw.kit("soft");

    ContainerRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @Override
    public boolean shouldRender(ContainerShot shot, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(ContainerShot shot, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = shot.tickCount + partial, fall = ShipItTuning.SHIP_CONTAINER_FALL, part = Math.min(1, age / fall), after = age - fall;
        float turned = shot.getId() * 47 % 360;
        if (part < 1) {
            pose.pushPose();
            pose.translate(0, 0.08, 0);
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(age * 7));
            GunDraw.floor(pose, GunDraw.solid(buffers, marker), 5.5f * (1.35f - 0.35f * part), 0xFFFFFFFF);
            pose.popPose();
            pose.translate(0, 0.02, 0);
            GunDraw.floor(pose, GunDraw.solid(buffers, shadow), 7 * part, (int) (210 * part) << 24);
            pose.popPose();
        }
        pose.pushPose();
        pose.translate(0, HIGH * (1 - part * part), 0);
        pose.mulPose(Axis.YP.rotationDegrees(turned + (1 - part) * 70));
        pose.mulPose(Axis.ZP.rotationDegrees((1 - part) * 14));
        // It gives a little as it lands.
        float squash = after < 0 ? 0 : 0.28f * Mth.cos(after * 1.1f) * (float) Math.exp(-after * 0.45f);
        pose.scale(SIZE * (1 + squash * 0.6f), SIZE * (1 - squash), SIZE * (1 + squash * 0.6f));
        float open = after < 1 ? 0 : 125 * Mth.clamp((after - 1) / 3, 0, 1);
        model.draw(pose, buffers, LightTexture.FULL_BRIGHT, 0xFFFFFFFF, (bone, at) -> {
            if (bone.equals("door_left")) at.mulPose(Axis.YP.rotationDegrees(open));
            else if (bone.equals("door_right")) at.mulPose(Axis.YP.rotationDegrees(-open));
        });
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(ContainerShot shot) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
