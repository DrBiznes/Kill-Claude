package com.killclaude.combat.gun.own.client;

import com.killclaude.KcIds;
import com.killclaude.combat.gun.own.OwnGun;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.joml.Vector4f;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.util.RenderUtil;

/**
 * A small textured model that isn't a gun: a shot, a key, an ice cube. The gun's script writes it beside the gun ({@code gun_kit.save_shot}):
 * {@code geo/gun/<gun>/<name>.geo.json}, {@code textures/gun/<gun>/<name>.png} and, if any of it glows, {@code <name>_glow.png}. Drawn by whoever has a pose; its origin is
 * the pose's, its front looks to -Z.
 */
public final class GunModel {
    /** Moves a bone before it is drawn. The pose stands on the bone's pivot. */
    @FunctionalInterface
    public interface Bend {
        void bend(String bone, PoseStack pose);
    }

    private final ResourceLocation model, texture, glow;
    private @Nullable Boolean glows;

    public GunModel(OwnGun gun, String name) {
        model = KcIds.id("geo/gun/" + gun.id() + "/" + name + ".geo.json");
        texture = KcIds.id("textures/gun/" + gun.id() + "/" + name + ".png");
        glow = KcIds.id("textures/gun/" + gun.id() + "/" + name + "_glow.png");
    }

    public void draw(PoseStack pose, MultiBufferSource buffers, int light) {
        draw(pose, buffers, light, 0xFFFFFFFF, null);
    }

    /** @param light of the place, or {@link LightTexture#FULL_BRIGHT} @param argb multiplies its texture; less alpha makes it see-through */
    public void draw(PoseStack pose, MultiBufferSource buffers, int light, int argb, @Nullable Bend bend) {
        BakedGeoModel baked = GeckoLibCache.getBakedModels().get(model);
        if (baked == null) return;
        if (glows == null) glows = Minecraft.getInstance().getResourceManager().getResource(glow).isPresent();
        RenderType type = argb >>> 24 < 255 ? RenderType.entityTranslucent(texture) : RenderType.entityCutoutNoCull(texture);
        VertexConsumer to = buffers.getBuffer(type);
        for (GeoBone bone : baked.topLevelBones()) bone(pose, to, bone, light, argb, bend);
        if (!glows) return;
        to = buffers.getBuffer(RenderType.entityTranslucentEmissive(glow));
        for (GeoBone bone : baked.topLevelBones()) bone(pose, to, bone, LightTexture.FULL_BRIGHT, argb, bend);
    }

    private static void bone(PoseStack pose, VertexConsumer to, GeoBone bone, int light, int argb, @Nullable Bend bend) {
        pose.pushPose();
        RenderUtil.translateToPivotPoint(pose, bone);
        if (bend != null) bend.bend(bone.getName(), pose);
        RenderUtil.rotateMatrixAroundBone(pose, bone);
        RenderUtil.translateAwayFromPivotPoint(pose, bone);
        for (GeoCube cube : bone.getCubes()) cube(pose, to, cube, light, argb);
        for (GeoBone child : bone.getChildBones()) bone(pose, to, child, light, argb, bend);
        pose.popPose();
    }

    private static void cube(PoseStack pose, VertexConsumer to, GeoCube cube, int light, int argb) {
        pose.pushPose();
        RenderUtil.translateToPivotPoint(pose, cube);
        RenderUtil.rotateMatrixAroundCube(pose, cube);
        RenderUtil.translateAwayFromPivotPoint(pose, cube);
        PoseStack.Pose last = pose.last();
        for (GeoQuad quad : cube.quads()) {
            if (quad == null) continue;
            Vector3f normal = last.transformNormal(quad.normal(), new Vector3f());
            for (GeoVertex vertex : quad.vertices()) {
                Vector4f at = last.pose().transform(new Vector4f(vertex.position(), 1));
                to.addVertex(at.x, at.y, at.z, argb, vertex.texU(), vertex.texV(), OverlayTexture.NO_OVERLAY, light, normal.x, normal.y, normal.z);
            }
        }
        pose.popPose();
    }
}
