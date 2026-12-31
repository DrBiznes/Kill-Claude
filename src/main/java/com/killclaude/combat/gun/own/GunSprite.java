package com.killclaude.combat.gun.own;

import com.killclaude.KcIds;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * A picture that plays once in the world: a flash, an impact, a puff, a ring. It is a particle, so the server can send it, a muzzle flash can hold it
 * ({@link GunFx#flash}) and no gun has to register anything: a new one is a file.
 *
 * @param texture a square, or a strip of squares from top to bottom that are its frames
 * @param life    ticks
 * @param size    blocks from edge to edge, at first
 * @param grow    how many times its size it has at the end
 * @param colour  multiplies the picture; white leaves it as it is
 * @param lit     adds its light to what is behind it, for fire and energy; without, it covers it, for paper and smoke
 * @param flat    lies on the floor in place of turning to the camera
 */
public record GunSprite(ResourceLocation texture, int life, float size, float grow, int colour, boolean lit, boolean flat) implements ParticleOptions {
    static final MapCodec<GunSprite> CODEC = RecordCodecBuilder.mapCodec(b -> b.group(
            ResourceLocation.CODEC.fieldOf("texture").forGetter(GunSprite::texture),
            Codec.INT.fieldOf("life").forGetter(GunSprite::life),
            Codec.FLOAT.fieldOf("size").forGetter(GunSprite::size),
            Codec.FLOAT.fieldOf("grow").forGetter(GunSprite::grow),
            Codec.INT.fieldOf("colour").forGetter(GunSprite::colour),
            Codec.BOOL.fieldOf("lit").forGetter(GunSprite::lit),
            Codec.BOOL.fieldOf("flat").forGetter(GunSprite::flat)).apply(b, GunSprite::new));
    static final StreamCodec<RegistryFriendlyByteBuf, GunSprite> STREAM_CODEC = StreamCodec.ofMember(GunSprite::write, GunSprite::read);

    /** {@code textures/gun/<gun>/<name>.png}. */
    public static GunSprite of(OwnGun gun, String name, int life, float size) {
        return at("gun/" + gun.id() + "/" + name, life, size);
    }

    /** One that every gun may use and tint: flash, impact, ring, spark, puff, star ({@code textures/gun/kit}). */
    public static GunSprite kit(String name, int life, float size) {
        return at("gun/kit/" + name, life, size);
    }

    private static GunSprite at(String path, int life, float size) {
        return new GunSprite(KcIds.id("textures/" + path + ".png"), life, size, 1, 0xFFFFFF, false, false);
    }

    /** Swells to so many times its size while it lasts. */
    public GunSprite growing(float times) {
        return new GunSprite(texture, life, size, times, colour, lit, flat);
    }

    public GunSprite tint(int rgb) {
        return new GunSprite(texture, life, size, grow, rgb, lit, flat);
    }

    /** Adds its light to what is behind it. */
    public GunSprite glowing() {
        return new GunSprite(texture, life, size, grow, colour, true, flat);
    }

    /** Lies down in place of turning to the camera. */
    public GunSprite onFloor() {
        return new GunSprite(texture, life, size, grow, colour, lit, true);
    }

    private void write(RegistryFriendlyByteBuf buf) {
        ResourceLocation.STREAM_CODEC.encode(buf, texture);
        ByteBufCodecs.VAR_INT.encode(buf, life);
        buf.writeFloat(size);
        buf.writeFloat(grow);
        buf.writeInt(colour);
        buf.writeBoolean(lit);
        buf.writeBoolean(flat);
    }

    private static GunSprite read(RegistryFriendlyByteBuf buf) {
        return new GunSprite(ResourceLocation.STREAM_CODEC.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), buf.readFloat(), buf.readFloat(), buf.readInt(), buf.readBoolean(), buf.readBoolean());
    }

    @Override
    public ParticleType<?> getType() {
        return GunFx.SPRITE.get();
    }
}
