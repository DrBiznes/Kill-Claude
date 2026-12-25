package com.killclaude.items.client;

import com.killclaude.items.tool.HookEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** The hook (a tripwire hook until it has a model) and a teal two-tone rope back to the owner's hand. */
final class HookRenderer extends EntityRenderer<HookEntity> {
    private static final int SEGMENTS = 24;
    private static final float HALF_WIDTH = 0.03f;

    private final ItemRenderer items;
    private final ItemStack hook = new ItemStack(Items.TRIPWIRE_HOOK);

    HookRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.items = context.getItemRenderer();
    }

    @Override
    public void render(HookEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        Player owner = entity.ownerPlayer();
        if (owner == null) return;
        Vec3 at = new Vec3(Mth.lerp(partialTick, entity.xo, entity.getX()), Mth.lerp(partialTick, entity.yo, entity.getY()),
                Mth.lerp(partialTick, entity.zo, entity.getZ()));
        Vec3 rope = hand(owner, partialTick).subtract(at);

        pose.pushPose();
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(rope.x, rope.z)));
        pose.scale(0.6f, 0.6f, 0.6f);
        items.renderStatic(hook, ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, buffers, entity.level(), entity.getId());
        pose.popPose();

        // A flat ribbon turned to face the camera.
        Vec3 toCamera = this.entityRenderDispatcher.camera.getPosition().subtract(at.add(rope.scale(0.5)));
        Vec3 side = rope.cross(toCamera);
        if (side.lengthSqr() > 1.0e-6) {
            side = side.normalize().scale(HALF_WIDTH);
            VertexConsumer buffer = buffers.getBuffer(RenderType.leash());
            Matrix4f matrix = pose.last().pose();
            for (int i = 0; i <= SEGMENTS; i++) {
                Vec3 p = rope.scale(i / (double) SEGMENTS);
                boolean dark = i % 2 == 0;
                int r = dark ? 16 : 31, g = dark ? 128 : 224, b = dark ? 116 : 204;
                buffer.addVertex(matrix, (float) (p.x + side.x), (float) (p.y + side.y), (float) (p.z + side.z))
                        .setColor(r, g, b, 255).setLight(LightTexture.FULL_BRIGHT);
                buffer.addVertex(matrix, (float) (p.x - side.x), (float) (p.y - side.y), (float) (p.z - side.z))
                        .setColor(r, g, b, 255).setLight(LightTexture.FULL_BRIGHT);
            }
        }
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    private Vec3 hand(Player owner, float partialTick) {
        double right = owner.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        Minecraft mc = Minecraft.getInstance();
        if (owner == mc.player && mc.options.getCameraType().isFirstPerson()) {
            Camera camera = this.entityRenderDispatcher.camera;
            Vec3 look = new Vec3(camera.getLookVector());
            Vec3 up = new Vec3(camera.getUpVector());
            Vec3 left = new Vec3(camera.getLeftVector());
            return camera.getPosition().add(look.scale(0.6)).add(left.scale(-0.35 * right)).add(up.scale(-0.25));
        }
        float yaw = Mth.lerp(partialTick, owner.yBodyRotO, owner.yBodyRot) * Mth.DEG_TO_RAD;
        Vec3 forward = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        Vec3 side = new Vec3(-forward.z, 0, forward.x).scale(0.38 * right);
        return owner.getPosition(partialTick).add(forward.scale(0.5)).add(side).add(0, owner.isCrouching() ? 0.8 : 1.1, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(HookEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
