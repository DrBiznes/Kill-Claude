package com.killclaude.items.fx.client;

import com.killclaude.items.fx.FxParticles;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/** A piece of an effect: plays its sprites once over its life, drifts, and fades close to the viewer's eyes. */
final class FxParticle extends TextureSheetParticle {
    /** How one sort behaves. {@code size} is half its width in blocks; {@code near} is where it is gone, fading in over {@code span} blocks more. */
    private record Look(float size, float end, int life, float friction, float fall, boolean glow, double near, double span) {}

    private final Look look;
    private final SpriteSet sprites;
    /** Larger or smaller than its sort. */
    private float scaled = 1;

    private FxParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites, Look look) {
        super(level, x, y, z);
        this.look = look;
        this.sprites = sprites;
        this.xd = dx;
        this.yd = dy;
        this.zd = dz;
        this.friction = look.friction;
        this.gravity = look.fall;
        this.hasPhysics = look.fall > 0;
        this.lifetime = look.life + (look.life > 5 ? random.nextInt(look.life / 3 + 1) : 0);
        this.quadSize = look.size;
        setSpriteFromAge(sprites);
    }

    static void register(RegisterParticleProvidersEvent event) {
        // Flames and lights glow. What lies at the feet fades later than the rest, or your own jump's cloud would not be seen.
        one(event, FxParticles.FLAME, new Look(0.3f, 0.2f, 9, 0.86f, -0.06f, true, 1, 2));
        one(event, FxParticles.EMBER, new Look(0.07f, 0.05f, 14, 0.9f, 0.25f, true, 1, 2));
        one(event, FxParticles.SMOKE, new Look(0.14f, 0.3f, 15, 0.9f, -0.015f, false, 1, 2));
        one(event, FxParticles.CLOUD, new Look(0.2f, 0.34f, 10, 0.78f, 0, false, 0.5, 1.2));
        one(event, FxParticles.DUST, new Look(0.2f, 0.36f, 12, 0.8f, 0, false, 0.5, 1.2));
        one(event, FxParticles.FROST, new Look(0.1f, 0.07f, 11, 0.85f, 0.3f, true, 1, 2));
        one(event, FxParticles.DROP, new Look(0.075f, 0.06f, 12, 0.95f, 0.7f, false, 1, 2));
        one(event, FxParticles.SPARK, new Look(0.18f, 0.1f, 5, 0.75f, 0, true, 1, 2));
        one(event, FxParticles.FLASH, new Look(0.5f, 0.55f, 5, 1, 0, true, 1, 2));
        // Your own heals and gold arrive at your chest: they must be seen close up.
        one(event, FxParticles.PLUS, new Look(0.08f, 0.07f, 13, 0.92f, -0.02f, true, 0.4, 0.8));
        one(event, FxParticles.GOLD, new Look(0.08f, 0.06f, 9, 0.85f, 0, true, 0.4, 0.8));
    }

    private static void one(RegisterParticleProvidersEvent event, DeferredHolder<ParticleType<?>, SimpleParticleType> type, Look look) {
        event.registerSpriteSet(type.get(), sprites -> (options, level, x, y, z, dx, dy, dz) -> new FxParticle(level, x, y, z, dx, dy, dz, sprites, look));
    }

    FxParticle sized(float by) {
        scaled = by;
        return this;
    }

    @Override
    public void tick() {
        super.tick();
        if (isAlive()) setSpriteFromAge(sprites);
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        float t = Mth.clamp((age + partialTicks) / lifetime, 0, 1);
        double dx = Mth.lerp(partialTicks, xo, x) - camera.getPosition().x, dy = Mth.lerp(partialTicks, yo, y) - camera.getPosition().y,
                dz = Mth.lerp(partialTicks, zo, z) - camera.getPosition().z;
        alpha = (1 - t * t * t) * (float) Mth.clamp((Math.sqrt(dx * dx + dy * dy + dz * dz) - look.near) / look.span, 0, 1);
        if (alpha <= 0.02f) return;
        quadSize = Mth.lerp(t, look.size, look.end) * scaled;
        super.render(buffer, camera, partialTicks);
    }

    @Override
    public float getQuadSize(float partialTicks) {
        return quadSize;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTicks) {
        if (look.glow) return 0xF000F0;
        // Dust and smoke take the light of the place, but never go black with it.
        int world = super.getLightColor(partialTicks);
        return world & 0xFFFF0000 | Math.max(world & 0xFFFF, 0xA0);
    }
}
