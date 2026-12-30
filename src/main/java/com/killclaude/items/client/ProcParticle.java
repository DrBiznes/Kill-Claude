package com.killclaude.items.client;

import com.killclaude.items.ProcFx;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import org.joml.Quaternionf;

/** How the particles of {@link ProcFx} look. All of them are drawn at full light, and fade out close to the camera. */
final class ProcParticle extends TextureSheetParticle {
    private final float size;
    /** Blocks across at the end, for the ring; 0 for the others, which shrink. */
    private final float reach;

    private ProcParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites, float size, int life, float reach) {
        super(level, x, y, z);
        this.xd = dx;
        this.yd = dy;
        this.zd = dz;
        this.size = size;
        this.reach = reach;
        this.quadSize = size;
        this.lifetime = life;
        this.friction = 0.82f;
        this.hasPhysics = false;
        this.gravity = 0;
        pickSprite(sprites);
    }

    static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ProcFx.BOLT.get(), sprites -> still(sprites, 0.26f, 3));
        event.registerSpriteSet(ProcFx.ARC.get(), sprites -> still(sprites, 0.13f, 4));
        event.registerSpriteSet(ProcFx.SPARK.get(), sprites -> (type, level, x, y, z, dx, dy, dz) ->
                new ProcParticle(level, x, y, z, dx, dy, dz, sprites, 0.07f + level.random.nextFloat() * 0.04f, 7 + level.random.nextInt(6), 0));
        // The speed it comes with is how far it reaches.
        event.registerSpriteSet(ProcFx.RING.get(), sprites -> (type, level, x, y, z, dx, dy, dz) ->
                new ProcParticle(level, x, y, z, 0, 0, 0, sprites, 0.2f, 7, (float) Math.max(0.5, dx) * 24 / 22));
    }

    private static ParticleProvider<SimpleParticleType> still(SpriteSet sprites, float size, int life) {
        return (type, level, x, y, z, dx, dy, dz) -> new ProcParticle(level, x, y, z, 0, 0, 0, sprites, size, life, 0);
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        float t = Mth.clamp((age + partialTicks) / lifetime, 0, 1);
        if (reach <= 0) {
            quadSize = size * (1 - 0.6f * t * t);
            // Right in front of the eyes a point of light is a wall: it fades out from three blocks to one.
            double near = camera.getPosition().distanceTo(new net.minecraft.world.phys.Vec3(x, y, z));
            alpha = (1 - t * t) * (float) Mth.clamp((near - 1) / 2, 0, 1);
            if (alpha <= 0.02f) return;
            super.render(buffer, camera, partialTicks);
            return;
        }
        // Fast at first, then it settles at its size and goes out. Flat on the ground, and seen from below too.
        float grown = 1 - (1 - t) * (1 - t);
        quadSize = Mth.lerp(grown, 0.2f, reach);
        alpha = 1 - t * t;
        Quaternionf turn = new Quaternionf().rotationX(-Mth.HALF_PI);
        renderRotatedQuad(buffer, camera, turn, partialTicks);
        turn.rotationX(Mth.HALF_PI);
        renderRotatedQuad(buffer, camera, turn, partialTicks);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTicks) {
        return 0xF000F0;
    }
}
