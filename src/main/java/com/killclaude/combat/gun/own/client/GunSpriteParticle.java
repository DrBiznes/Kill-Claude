package com.killclaude.combat.gun.own.client;

import com.killclaude.combat.gun.own.GunSprite;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/** Plays a {@link GunSprite}. Every texture is a file of its own, outside the particle atlas, so it needs no list anywhere. */
final class GunSpriteParticle extends SingleQuadParticle {
    /** How a texture is drawn, one for each and for each way to blend it: particles of one kind are drawn together. */
    private record Sheet(ResourceLocation texture, boolean lit) implements ParticleRenderType {
        private static final Map<Sheet, Sheet> ALL = new HashMap<>();

        static Sheet of(GunSprite sprite) {
            return ALL.computeIfAbsent(new Sheet(sprite.texture(), sprite.lit()), sheet -> sheet);
        }

        @Override
        public BufferBuilder begin(Tesselator tesselator, TextureManager textures) {
            // It never hides what is behind it: the corners of a picture are clear.
            RenderSystem.depthMask(false);
            RenderSystem.setShaderTexture(0, texture);
            RenderSystem.enableBlend();
            if (lit) RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            else RenderSystem.defaultBlendFunc();
            return tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public boolean isTranslucent() {
            return true;
        }
    }

    private final GunSprite sprite;
    private final int frames;

    GunSpriteParticle(GunSprite sprite, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
        super(level, x, y, z);
        this.sprite = sprite;
        this.frames = GunDraw.frames(sprite.texture());
        this.lifetime = Math.max(1, sprite.life());
        this.hasPhysics = false;
        this.friction = 0.9f;
        this.xd = dx;
        this.yd = dy;
        this.zd = dz;
        setColor(FastColor.ARGB32.red(sprite.colour()) / 255f, FastColor.ARGB32.green(sprite.colour()) / 255f, FastColor.ARGB32.blue(sprite.colour()) / 255f);
        // One that doesn't have to stand upright lands each time a little differently.
        if (sprite.lit()) this.oRoll = this.roll = random.nextFloat() * Mth.TWO_PI;
    }

    /** From 0 to 1. */
    private float part(float partial) {
        return Mth.clamp((age + partial) / lifetime, 0, 1);
    }

    @Override
    public float getQuadSize(float partial) {
        alpha = 1 - Mth.square(Mth.square(part(partial)));
        return sprite.size() / 2 * Mth.lerp(1 - Mth.square(1 - part(partial)), 1, sprite.grow());
    }

    @Override
    public FacingCameraMode getFacingCameraMode() {
        return sprite.flat() ? (turn, camera, partial) -> turn.rotationX(-Mth.HALF_PI) : FacingCameraMode.LOOKAT_XYZ;
    }

    private int frame() {
        return Math.min(frames - 1, age * frames / lifetime);
    }

    @Override
    protected float getU0() {
        return 0;
    }

    @Override
    protected float getU1() {
        return 1;
    }

    @Override
    protected float getV0() {
        return frame() / (float) frames;
    }

    @Override
    protected float getV1() {
        return (frame() + 1) / (float) frames;
    }

    @Override
    protected int getLightColor(float partial) {
        return LightTexture.FULL_BRIGHT;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return Sheet.of(sprite);
    }
}
