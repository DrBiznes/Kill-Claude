package com.killclaude.enemy.client;

import com.killclaude.enemy.boss.Friend;
import com.killclaude.enemy.boss.FriendEntity;
import com.killclaude.rooms.block.RoomBlocks;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** A freed boss on its own model without the gray box, what it brought along, and what it wants you to do in words over it. */
final class FriendRenderer extends GeoEntityRenderer<FriendEntity> {
    private static final int R = 70, G = 235, B = 215;
    private static final int TEXT = 0xFF6DF5E0, TEXT_BACK = 0x90101418;
    private static final float TEXT_SCALE = 0.05f;
    private static final int SEGMENTS = 32;

    FriendRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        this.shadowRadius = 1.1f;
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    private static final class Model extends GeoModel<FriendEntity> {
        private static ResourceLocation at(FriendEntity friend, String folder, String end) {
            return friend.who().boss().withPath(name -> folder + "/entity/" + name + end);
        }

        @Override
        public ResourceLocation getModelResource(FriendEntity friend) {
            return at(friend, "geo", ".geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(FriendEntity friend) {
            return at(friend, "textures", ".png");
        }

        @Override
        public ResourceLocation getAnimationResource(FriendEntity friend) {
            return at(friend, "animations", ".animation.json");
        }
    }

    @Override
    public void preRender(PoseStack pose, FriendEntity friend, BakedGeoModel model, @Nullable MultiBufferSource buffers, @Nullable VertexConsumer buffer,
            boolean isReRender, float partialTick, int light, int overlay, int colour) {
        for (GeoBone bone : model.topLevelBones()) hideBoxes(bone);
        super.preRender(pose, friend, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
    }

    private static void hideBoxes(GeoBone bone) {
        if (bone.getName().startsWith("box_")) bone.setHidden(true);
        else bone.getChildBones().forEach(FriendRenderer::hideBoxes);
    }

    @Override
    public void render(FriendEntity friend, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(friend, yaw, partialTick, pose, buffers, light);
        float time = friend.tickCount + partialTick;
        Friend who = friend.who();
        if (who == Friend.HALL_MONITOR) sign(friend, pose, buffers, light);
        if (who == Friend.GARDENER) wheel(friend, time, pose, buffers, light);
        if (who == Friend.GARDENER && friend.isActing()) wave(friend, partialTick, time, pose, buffers);
        if (who == Friend.DOCKHAND && (friend.isReady() || friend.isActing())) crate(friend, partialTick, time, pose, buffers, light);
        if (who == Friend.STARGAZER && friend.isReady()) light(friend, partialTick, time, pose, buffers);
        if (friend.isReady()) words(friend, time, pose, buffers);
    }

    /** Before it, where it looks. The x axis is its left. */
    private static void before(FriendEntity friend, PoseStack pose, double ahead, double up) {
        pose.mulPose(Axis.YP.rotationDegrees(-friend.getYRot()));
        pose.translate(0, up, ahead);
    }

    /** One block's texture on a box of any size round a point. */
    private static void box(Block block, double x, double y, double z, float w, float h, float d, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(x - w / 2, y - h / 2, z - d / 2);
        pose.scale(w, h, d);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(block.defaultBlockState(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    /** A stop sign, held up high. */
    private void sign(FriendEntity friend, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        before(friend, pose, 1.3, 0);
        box(Blocks.SMOOTH_STONE, 0, 2.1, -0.1, 0.16f, 3.6f, 0.16f, pose, buffers, light);
        for (float[] part : new float[][] {{2.4f, 1.2f}, {1.8f, 1.8f}, {1.2f, 2.4f}}) {
            box(Blocks.WHITE_CONCRETE, 0, 4.3, 0, part[0] + 0.2f, part[1] + 0.2f, 0.16f, pose, buffers, light);
            box(Blocks.RED_CONCRETE, 0, 4.3, 0.02, part[0], part[1], 0.2f, pose, buffers, light);
        }
        Font font = getFont();
        Component stop = Component.translatable("killclaude.boss.tutorial.stop");
        pose.translate(0, 4.3, 0.14);
        pose.scale(0.085f, -0.085f, 0.085f);
        font.drawInBatch(stop, -font.width(stop) / 2f, -4, 0xFFFFFFFF, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    /** A big hand wheel on a pipe. It goes round a fifth for every turn. */
    private void wheel(FriendEntity friend, float time, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        before(friend, pose, 1.9, 0);
        box(Blocks.COPPER_BLOCK, 0, 0.7, -0.35, 0.5f, 1.4f, 0.5f, pose, buffers, light);
        pose.translate(0, 1.5, 0);
        float wants = friend.isReady() ? Mth.sin(time * 0.3f) * 4 : 0;
        pose.mulPose(Axis.ZP.rotationDegrees(friend.isActing() ? time * 20 : friend.turned() * 72 + wants));
        box(Blocks.COPPER_BLOCK, 0, 0, -0.1, 0.36f, 0.36f, 0.5f, pose, buffers, light);
        for (int i = 0; i < 8; i++) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(i * 45));
            box(i == 0 ? Blocks.YELLOW_CONCRETE : Blocks.RED_CONCRETE, 0, 0.95, 0, 0.84f, 0.2f, 0.2f, pose, buffers, light);
            if (i % 2 == 0) box(Blocks.CUT_COPPER, 0, 0.5, 0, 0.14f, 0.8f, 0.12f, pose, buffers, light);
            pose.popPose();
        }
        pose.popPose();
    }

    /** A low wall of water on its way out. Teal and not blue: it is ours, and nobody has to jump it. */
    private void wave(FriendEntity friend, float partialTick, float time, PoseStack pose, MultiBufferSource buffers) {
        float r = (float) (friend.spot(partialTick).x - friend.getPosition(partialTick).x);
        VertexConsumer glow = buffers.getBuffer(KcRenderTypes.GLOW);
        int parts = SEGMENTS * 3;
        for (int i = 0; i < parts; i++) {
            float a = Mth.TWO_PI * i / parts, b = Mth.TWO_PI * (i + 1) / parts;
            float ha = 1 + 0.2f * Mth.sin(a * 9 + time * 0.5f), hb = 1 + 0.2f * Mth.sin(b * 9 + time * 0.5f), in = Math.max(0, r - 1.4f);
            float ca = Mth.cos(a), sa = Mth.sin(a), cb = Mth.cos(b), sb = Mth.sin(b);
            KcRenderTypes.quad(glow, pose.last(), ca * r, 0.02f, sa * r, ca * r, ha, sa * r, cb * r, hb, sb * r, cb * r, 0.02f, sb * r, R, G, B, 130);
            KcRenderTypes.quad(glow, pose.last(), ca * r, ha, sa * r, ca * in, 0.05f, sa * in, cb * in, 0.05f, sb * in, cb * r, hb, sb * r, R, G, B, 90);
            KcRenderTypes.quad(glow, pose.last(), ca * r, ha - 0.14f, sa * r, ca * r, ha, sa * r, cb * r, hb, sb * r, cb * r, hb - 0.14f, sb * r, 235, 255, 252, 230);
        }
    }

    /** In its claws, then in the air. */
    private void crate(FriendEntity friend, float partialTick, float time, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        if (friend.isActing()) {
            Vec3 at = friend.spot(partialTick).subtract(friend.getPosition(partialTick));
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Axis.YP.rotationDegrees(time * 25));
        } else {
            pose.translate(0, -0.4, 0);
        }
        box(RoomBlocks.PUSH_CRATE.get(), 0, 0, 0, 1.3f, 1.3f, 1.3f, pose, buffers, light);
        pose.popPose();
    }

    /** From its eye down to a circle on the floor. Teal is where players want something to happen. */
    private void light(FriendEntity friend, float partialTick, float time, PoseStack pose, MultiBufferSource buffers) {
        Vec3 at = friend.spot().subtract(friend.getPosition(partialTick)), eye = new Vec3(0, 1.3, 0);
        float r = (float) FriendEntity.LIGHT, beat = 0.5f + 0.5f * Mth.sin(time * 0.15f);
        float x = (float) at.x, y = (float) at.y + 0.04f, z = (float) at.z, ex = (float) eye.x, ey = (float) eye.y, ez = (float) eye.z;
        VertexConsumer floor = buffers.getBuffer(KcRenderTypes.FLOOR);
        for (int i = 0; i < SEGMENTS; i++) {
            float a = Mth.TWO_PI * i / SEGMENTS, b = Mth.TWO_PI * (i + 1) / SEGMENTS;
            float ca = Mth.cos(a), sa = Mth.sin(a), cb = Mth.cos(b), sb = Mth.sin(b);
            KcRenderTypes.quad(floor, pose.last(), x, y, z, x + ca * r, y, z + sa * r, x + cb * r, y, z + sb * r, x, y, z, R, G, B, (int) (70 + 50 * beat));
            KcRenderTypes.quad(floor, pose.last(), x + ca * (r - 0.18f), y + 0.01f, z + sa * (r - 0.18f), x + ca * r, y + 0.01f, z + sa * r,
                    x + cb * r, y + 0.01f, z + sb * r, x + cb * (r - 0.18f), y + 0.01f, z + sb * (r - 0.18f), R, G, B, 255);
        }
        VertexConsumer glow = buffers.getBuffer(KcRenderTypes.GLOW);
        for (int i = 0; i < SEGMENTS; i++) {
            float a = Mth.TWO_PI * i / SEGMENTS, b = Mth.TWO_PI * (i + 1) / SEGMENTS;
            KcRenderTypes.quad(glow, pose.last(), ex, ey, ez, x + Mth.cos(a) * r, y, z + Mth.sin(a) * r, x + Mth.cos(b) * r, y, z + Mth.sin(b) * r, ex, ey, ez, 200, 255, 245, 22);
        }
    }

    private void words(FriendEntity friend, float time, PoseStack pose, MultiBufferSource buffers) {
        Font font = getFont();
        Component text = friend.who().asks(friend.turned());
        float scale = TEXT_SCALE * (1 + 0.05f * Mth.sin(time * 0.25f));
        pose.pushPose();
        // The two tall ones have them over their plate and their wheel, where people look.
        double ahead = friend.who() == Friend.HIGH_STRIKER ? 2.8 : friend.who() == Friend.GARDENER ? 1.9 : 0;
        double way = friend.getYRot() * Mth.DEG_TO_RAD;
        pose.translate(-Math.sin(way) * ahead, ahead > 0 ? 3.2 : friend.who() == Friend.HALL_MONITOR ? 6.2 : 4.4, Math.cos(way) * ahead);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.scale(scale, -scale, scale);
        float left = -font.width(text) / 2f;
        font.drawInBatch(text, left, -4, TEXT, false, pose.last().pose(), buffers, Font.DisplayMode.SEE_THROUGH, TEXT_BACK, LightTexture.FULL_BRIGHT);
        font.drawInBatch(text, left, -4, TEXT, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }
}
