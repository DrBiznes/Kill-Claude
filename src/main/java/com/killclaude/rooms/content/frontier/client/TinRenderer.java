package com.killclaude.rooms.content.frontier.client;

import com.killclaude.KcIds;
import com.killclaude.rooms.content.frontier.TinEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Draws a {@link TinEntity} as whatever it says it is: geo, animation and texture by its kind's name. */
final class TinRenderer extends GeoEntityRenderer<TinEntity> {
    /** @param glows whether its kinds bring a glowmask. The targets bring none, and a layer without one draws them pink. */
    TinRenderer(EntityRendererProvider.Context context, boolean glows) {
        super(context, new GeoModel<>() {
            @Override
            public ResourceLocation getModelResource(TinEntity tin) {
                return KcIds.id("geo/entity/" + model(tin) + ".geo.json");
            }

            @Override
            public ResourceLocation getTextureResource(TinEntity tin) {
                return KcIds.id("textures/entity/" + tin.kind() + ".png");
            }

            @Override
            public ResourceLocation getAnimationResource(TinEntity tin) {
                return KcIds.id("animations/entity/" + model(tin) + ".animation.json");
            }
        });
        if (glows) addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    /**
     * GeckoLib turns only what lives, and tin does not: everything of tin faced south whatever way it was put. What must face a
     * way is named here. The Barker faces the counter, which is what his targets' boxes are laid out for; without it they stood
     * edge-on and a shot at one went by (james, 2027-01-01). Odds-On and his horse turn the way they ride (james, 2026-12-29: he slid sideways),
     * and the gallery's flat people turn to the counter, or a shooter sees only their edge. Its bottles and cans are a size up:
     * a third of a block wide, they were specks from the counter.
     */
    @Override
    protected void applyRotations(TinEntity tin, com.mojang.blaze3d.vertex.PoseStack pose, float age, float yaw, float partialTick, float scale) {
        boolean turns = switch (tin.kind()) {
            case "barker", "odds_on", "clockwork_horse", "target_bandit", "target_townsfolk" -> true;
            default -> false;
        };
        float size = tin.kind().equals("target_bottle") ? 1.6f : tin.kind().equals("target_can") ? 1.5f : 1;
        pose.scale(size, size, size);
        super.applyRotations(tin, pose, age, turns ? net.minecraft.util.Mth.rotLerp(partialTick, tin.yRotO, tin.getYRot()) : yaw, partialTick, scale);
    }

    /** Not there yet while its film shows the place without it. */
    @Override
    public boolean shouldRender(TinEntity tin, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return !tin.waits() && super.shouldRender(tin, frustum, x, y, z);
    }

    /**
     * With KC_TIN_MEASURE set, writes down where the middle of each of The Barker's targets is drawn, in his own space and in
     * blocks: {across, up, back}. That is how the boxes in {@code FewShot.PARTS} were set (2026-12-28: they agree to 0.01).
     * A tracked bone's matrix carries a point given from the bone's pivot, and each target's middle is 5.5 pixels over its pivot.
     */
    private static final boolean MEASURE = System.getenv("KC_TIN_MEASURE") != null;

    @Override
    public void renderRecursively(com.mojang.blaze3d.vertex.PoseStack pose, TinEntity tin, software.bernie.geckolib.cache.object.GeoBone bone, net.minecraft.client.renderer.RenderType type,
            net.minecraft.client.renderer.MultiBufferSource buffers, com.mojang.blaze3d.vertex.VertexConsumer buffer, boolean again, float partialTick, int light, int overlay, int colour) {
        boolean measured = MEASURE && bone.getName().startsWith("target_");
        if (measured) bone.setTrackingMatrices(true);
        super.renderRecursively(pose, tin, bone, type, buffers, buffer, again, partialTick, light, overlay, colour);
        if (!measured || again || tin.tickCount % 3 != 0) return;
        org.joml.Vector4f at = bone.getModelSpaceMatrix().transform(new org.joml.Vector4f(0, 5.5f / 16, 0, 1));
        org.joml.Vector4f foot = bone.getModelSpaceMatrix().transform(new org.joml.Vector4f(0, 0, 0, 1));
        // A target that is put away is drawn at no size at all.
        if (at.distance(foot) < 0.3) return;
        com.killclaude.KillClaude.LOGGER.info("[tin] {} across {} up {} back {}", bone.getName(), String.format("%.2f", -at.x), String.format("%.2f", at.y), String.format("%.2f", at.z));
    }

    /** The gold duck is the duck. */
    private static String model(TinEntity tin) {
        return tin.kind().equals("target_duck_gold") ? "target_duck" : tin.kind();
    }
}
