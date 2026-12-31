package com.killclaude.harbour.client;

import com.killclaude.KcIds;
import com.killclaude.harbour.HarbourStar;
import com.killclaude.harbour.HarbourStar.Star;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/**
 * The harbour star: it glows, faces whoever looks at it, is big on a beacon, and is seen from across the bay. A crooked one
 * has a gray ray.
 */
final class HarbourStarRenderer extends GeoBlockRenderer<Star> {
    /** How much bigger a beacon's star is than the model. */
    private static final float GREAT = 1.75F;
    private static final int GRAY = 0xFF8A8A8A;

    HarbourStarRenderer() {
        super(new DefaultedBlockGeoModel<>(KcIds.id("harbour_star")));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    public void actuallyRender(PoseStack pose, Star star, BakedGeoModel model, @Nullable RenderType type, MultiBufferSource buffers, @Nullable VertexConsumer buffer, boolean again,
            float partialTick, int light, int overlay, int colour) {
        pose.pushPose();
        if (star.getBlockState().getValue(HarbourStar.GREAT)) {
            pose.translate(0.5, 0, 0.5);
            pose.scale(GREAT, GREAT, GREAT);
            pose.translate(-0.5, 0, -0.5);
        }
        super.actuallyRender(pose, star, model, type, buffers, buffer, again, partialTick, light, overlay, colour);
        pose.popPose();
    }

    @Override
    public void renderRecursively(PoseStack pose, Star star, GeoBone bone, RenderType type, MultiBufferSource buffers, @Nullable VertexConsumer buffer, boolean again,
            float partialTick, int light, int overlay, int colour) {
        if (bone.getName().equals("face")) {
            Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(), middle = Vec3.atCenterOf(star.getBlockPos());
            bone.setRotY((float) Math.atan2(eye.x - middle.x, eye.z - middle.z));
        }
        boolean gray = bone.getName().equals("odd_ray") && star.getBlockState().getValue(HarbourStar.CROOKED);
        super.renderRecursively(pose, star, bone, type, buffers, buffer, again, partialTick, light, overlay, gray ? GRAY : colour);
    }

    @Override
    public int getViewDistance() {
        return 192;
    }

    @Override
    public AABB getRenderBoundingBox(Star star) {
        return new AABB(star.getBlockPos()).inflate(3, 5, 3);
    }
}
