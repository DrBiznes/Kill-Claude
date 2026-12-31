package com.killclaude.combat.gun.own.client;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.gun.own.OwnGun;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** Textured shapes for shots and {@link GunVisuals}, always bright. Colours are 0xAARRGGBB here: the alpha fades them. */
public final class GunDraw {
    private GunDraw() {}

    private static final Map<ResourceLocation, Integer> FRAMES = new HashMap<>();

    /** Minecraft's glowing eyes add their light too, but they don't know clear: a soft edge would be a square. */
    private static final class Light extends RenderStateShard {
        static final Function<ResourceLocation, RenderType> OF = Util.memoize(texture -> RenderType.create("killclaude_gun_light", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, true,
                RenderType.CompositeState.builder().setShaderState(RENDERTYPE_EYES_SHADER).setTextureState(new TextureStateShard(texture, false, false))
                        .setTransparencyState(LIGHTNING_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false)));

        private Light() {
            super("", () -> {}, () -> {});
        }
    }

    /** {@code textures/gun/<gun>/<name>.png}. */
    public static ResourceLocation texture(OwnGun gun, String name) {
        return KcIds.id("textures/gun/" + gun.id() + "/" + name + ".png");
    }

    /** {@code textures/gun/kit/<name>.png}. */
    public static ResourceLocation kit(String name) {
        return KcIds.id("textures/gun/kit/" + name + ".png");
    }

    /** How many squares stand one above the other in it. */
    public static int frames(ResourceLocation texture) {
        return FRAMES.computeIfAbsent(texture, key -> {
            try (InputStream in = Minecraft.getInstance().getResourceManager().open(key); NativeImage image = NativeImage.read(in)) {
                return Math.max(1, image.getHeight() / image.getWidth());
            } catch (IOException e) {
                KillClaude.LOGGER.warn("No picture {}: {}", key, e.toString());
                return 1;
            }
        });
    }

    /** Adds light: energy and fire. On a bright floor it goes white, so what has to keep its colour there needs a {@link #solid} under it. */
    public static VertexConsumer lit(MultiBufferSource buffers, ResourceLocation texture) {
        return buffers.getBuffer(Light.OF.apply(texture));
    }

    /** Covers what is behind it: paper, smoke, ink. */
    public static VertexConsumer solid(MultiBufferSource buffers, ResourceLocation texture) {
        return buffers.getBuffer(RenderType.entityTranslucentEmissive(texture));
    }

    /** A picture round the middle of the pose that looks at the camera. The pose must not be turned. */
    public static void billboard(PoseStack pose, VertexConsumer to, Camera camera, float size, float roll, int argb, int frame, int frames) {
        pose.pushPose();
        pose.mulPose(camera.rotation());
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(roll));
        float h = size / 2, v0 = frame / (float) frames, v1 = (frame + 1) / (float) frames;
        PoseStack.Pose p = pose.last();
        vertex(to, p, -h, -h, 0, 0, v1, argb);
        vertex(to, p, h, -h, 0, 1, v1, argb);
        vertex(to, p, h, h, 0, 1, v0, argb);
        vertex(to, p, -h, h, 0, 0, v0, argb);
        pose.popPose();
    }

    /** One on the floor round the middle of the pose, seen from above and below. */
    public static void floor(PoseStack pose, VertexConsumer to, float size, int argb) {
        float h = size / 2;
        PoseStack.Pose p = pose.last();
        both(to, p, new Vec3(-h, 0, -h), new Vec3(-h, 0, h), new Vec3(h, 0, h), new Vec3(h, 0, -h), 0, 1, argb);
    }

    /**
     * A band from one point to another that turns its flat side to the eye: a beam, a wire, a ribbon of paper. Points are in the space of the pose.
     *
     * @param eye    where one looks from, in the same space
     * @param along  how often the picture repeats on the way
     * @param offset moves it along, for one that flows
     */
    public static void ribbon(PoseStack pose, VertexConsumer to, Vec3 from, Vec3 end, Vec3 eye, float width, float along, float offset, int argb) {
        Vec3 side = end.subtract(from).cross(eye.subtract(from));
        if (side.lengthSqr() < 1e-8) return;
        side = side.normalize().scale(width / 2);
        both(to, pose.last(), from.subtract(side), from.add(side), end.add(side), end.subtract(side), offset, offset + along, argb);
    }

    private static void both(VertexConsumer to, PoseStack.Pose p, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float v0, float v1, int argb) {
        corner(to, p, a, 0, v0, argb);
        corner(to, p, b, 1, v0, argb);
        corner(to, p, c, 1, v1, argb);
        corner(to, p, d, 0, v1, argb);
        corner(to, p, d, 0, v1, argb);
        corner(to, p, c, 1, v1, argb);
        corner(to, p, b, 1, v0, argb);
        corner(to, p, a, 0, v0, argb);
    }

    private static void corner(VertexConsumer to, PoseStack.Pose p, Vec3 at, float u, float v, int argb) {
        vertex(to, p, (float) at.x, (float) at.y, (float) at.z, u, v, argb);
    }

    private static void vertex(VertexConsumer to, PoseStack.Pose p, float x, float y, float z, float u, float v, int argb) {
        to.addVertex(p, x, y, z).setColor(argb).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0, 1, 0);
    }
}
