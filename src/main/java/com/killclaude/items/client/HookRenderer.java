package com.killclaude.items.client;

import com.killclaude.KcIds;
import com.killclaude.items.ItemModule;
import com.killclaude.items.tool.HookEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** The hook, pointing the way it flew, and a chain back to the muzzle. Both are drawn by {@code art/items/hookshot_model.py}. */
final class HookRenderer extends EntityRenderer<HookEntity> {
    static final ModelResourceLocation HOOK = ModelResourceLocation.standalone(KcIds.id("item/hookshot_hook"));
    private static final RenderType CHAIN = RenderType.entityCutoutNoCull(KcIds.id("textures/entity/hook_chain.png"));
    /** Blocks of chain per copy of the texture, and half its width. */
    private static final double LINK = 0.3;
    private static final double HALF_WIDTH = 0.055;
    private static final float HOOK_SCALE = 1.0f;
    private static final double WAVE = 0.12;

    private final ItemRenderer items;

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
        double length = rope.length();
        if (length < 0.05) return;
        Vec3 out = rope.scale(-1 / length);
        // Just fired, it would fill the screen.
        if (at.distanceTo(this.entityRenderDispatcher.camera.getPosition()) < 1.2 && entity.mode() != HookEntity.Mode.REEL_PLAYER) return;

        pose.pushPose();
        pose.mulPose(new Quaternionf().rotationTo(0, 0, -1, (float) out.x, (float) out.y, (float) out.z));
        pose.scale(HOOK_SCALE, HOOK_SCALE, HOOK_SCALE);
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(HOOK);
        items.render(new ItemStack(ItemModule.HOOKSHOT.get()), ItemDisplayContext.NONE, false, pose, buffers, light, OverlayTexture.NO_OVERLAY, model);
        pose.popPose();

        // Loose on the way out and back, straight once it pulls.
        boolean loose = entity.mode() == HookEntity.Mode.FLYING || entity.mode() == HookEntity.Mode.RETURNING || HookClient.letGo(entity);
        chain(pose.last(), buffers.getBuffer(CHAIN), rope, length, light, loose ? WAVE * Math.min(1, length / 6) : 0, entity.tickCount + partialTick);
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    /** Two crossed strips of links, so it has a body from every side. */
    private static void chain(PoseStack.Pose pose, VertexConsumer buffer, Vec3 rope, double length, int light, double wave, float time) {
        Vec3 along = rope.scale(1 / length);
        Vec3 side = along.cross(Math.abs(along.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(along);
        Vec3 a = side.add(up).normalize().scale(HALF_WIDTH), b = side.subtract(up).normalize().scale(HALF_WIDTH);
        int links = Mth.ceil(length / LINK);
        Vec3 from = Vec3.ZERO;
        for (int i = 0; i < links; i++) {
            double end = Math.min(length, (i + 1) * LINK);
            double bow = wave * Math.sin(Math.PI * end / length);
            Vec3 to = along.scale(end).add(up.scale(bow * Math.sin(end * 1.3 - time * 1.1))).add(side.scale(bow * Math.cos(end * 1.1 + time * 0.9)));
            float v = (float) ((end - i * LINK) / LINK);
            strip(pose, buffer, from, to, a, 0, v, light);
            strip(pose, buffer, from, to, b, 0.5f, v, light);
            from = to;
        }
    }

    private static void strip(PoseStack.Pose pose, VertexConsumer buffer, Vec3 from, Vec3 to, Vec3 half, float u, float v, int light) {
        vertex(pose, buffer, from.subtract(half), u, 0, light);
        vertex(pose, buffer, from.add(half), u + 0.5f, 0, light);
        vertex(pose, buffer, to.add(half), u + 0.5f, v, light);
        vertex(pose, buffer, to.subtract(half), u, v, light);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, Vec3 at, float u, float v, int light) {
        buffer.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(255, 255, 255, 255).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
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
