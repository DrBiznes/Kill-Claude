package com.killclaude.net;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/**
 * S2C: draw one spell effect. Looks only: damage was already decided on the server. What {@code a},
 * {@code b} and {@code size} mean depends on the {@link Shape}.
 *
 * @param caster entity id of who cast it, or -1; shapes that start at the hand follow this entity
 * @param ticks  how long the shape lasts, for shapes whose length the server decides
 * @param look   which of a spell's own effects, for {@link Shape#CUSTOM}; else empty
 */
public record SpellFxPayload(Shape shape, School school, int caster, Vec3 a, Vec3 b, float size, int ticks, String look) implements CustomPacketPayload {
    public enum School { SHOCK, FIRE, FROST, VOID, LIGHT, EARTH, NIGHT, HOP }

    public enum Shape {
        /** A rune circle at the caster's hand for {@code ticks}, {@code size} wide. */
        CAST,
        /** A rune circle on the floor at a, radius size: this is where it lands in {@code ticks}. */
        MARK,
        /** A lightning arc from a to b. */
        ARC,
        /** A bolt out of the sky: from a (top) to b (floor), radius size. */
        STRIKE,
        /** A small hit at a; b is the direction it came from. */
        HIT,
        /** An explosion at a, radius size. */
        BLAST,
        /** A rock falling from a to b in {@code ticks}. */
        METEOR,
        /** Ice crystals breaking out of the floor at a, leaning along b, size tall. */
        SPIKES,
        /** A black hole at a, pull radius size, for {@code ticks}. */
        HOLE,
        /** A beam from the caster's hand along their look, up to size blocks, for {@code ticks}. */
        BEAM,
        /** An expanding ring on the floor at a, radius size. */
        RING,
        /** A streak from a to b where someone teleported. */
        STREAK,
        /** Pieces of the floor at a rise to b in {@code ticks}. */
        LIFT,
        /** The pieces that this caster lifted last fly from a to b in {@code ticks}. */
        HURL,
        /** An upright wall along the floor from a to b, size tall, for {@code ticks}. */
        WALL,
        /** Weight is gone in a circle on the floor at a, radius size: pieces of the floor float up for {@code ticks}, then drop. */
        FLOAT,
        /** A stream of fire from the caster's hand along their look, size blocks long, for {@code ticks}. */
        BREATH,
        /** A ring of fire pillars round a, radius size: b.x is how many, b.y the angle of the first, b.z how tall. */
        PILLARS,
        /** A sword of light, size blocks long, in the caster's hand: raised for {@code ticks} less the swing, then swung from right to left. */
        SWEEP,
        /** A whirlwind at a for {@code ticks}, radius size at the top. It walks b.x and b.z a tick along the floor, for b.y ticks. */
        TORNADO,
        /** A spell's own effect, by {@code look} (combat/spell/client/SpellLooks). */
        CUSTOM
    }

    public SpellFxPayload(Shape shape, School school, int caster, Vec3 a, Vec3 b, float size, int ticks) {
        this(shape, school, caster, a, b, size, ticks, "");
    }

    public static final Type<SpellFxPayload> TYPE = new Type<>(KcIds.id("spell_fx"));
    public static final StreamCodec<FriendlyByteBuf, SpellFxPayload> CODEC = StreamCodec.ofMember(SpellFxPayload::write, SpellFxPayload::new);

    private SpellFxPayload(FriendlyByteBuf buf) {
        this(buf.readEnum(Shape.class), buf.readEnum(School.class), buf.readVarInt(), buf.readVec3(), buf.readVec3(), buf.readFloat(), buf.readVarInt(), buf.readUtf());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeEnum(shape);
        buf.writeEnum(school);
        buf.writeVarInt(caster);
        buf.writeVec3(a);
        buf.writeVec3(b);
        buf.writeFloat(size);
        buf.writeVarInt(ticks);
        buf.writeUtf(look);
    }

    @Override
    public Type<SpellFxPayload> type() {
        return TYPE;
    }
}
