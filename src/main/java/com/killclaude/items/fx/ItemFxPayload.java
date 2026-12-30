package com.killclaude.items.fx;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/**
 * S2C: draw one item effect. What the fields mean depends on the {@link Kind}.
 *
 * @param size     a radius in blocks, for what has one
 * @param strength how hard it hit, 0 to 1
 * @param id       a missile's number, the entity a bolt starts at or an effect belongs to (-1: none), or the tag bits of an impact
 * @param other    the entity a bolt ends at (-1: none), or what lasts on {@code id} ({@link Kind#STATE})
 */
public record ItemFxPayload(Kind kind, Vec3 a, Vec3 b, float size, float strength, int id, int other) implements CustomPacketPayload {
    public enum Kind {
        /** A ring of fire from a out to size. */
        FIRE_RING,
        /** Ice breaking out of the ground round a, size out. */
        FROST,
        /** A plain shockwave from a out to size. */
        SHOCKWAVE,
        /** Lightning from a to b; each end stays on its entity while that is there. */
        BOLT,
        /** One tick of missile {@code id}, from a to b. */
        MISSILE,
        /** Missile {@code id} struck at a. */
        MISSILE_END,
        /** A cloud under the feet at a. */
        PUFF,
        /** Dust off the ground round a, size out. */
        DUST,
        /** What a hit of these tags looks like, at a: {@code id} holds one bit for each HitTag. */
        IMPACT,
        /** A shocked enemy's passed-on lightning from a to b. */
        ZAP,
        /** What lasts on entity {@code id}: the bits of {@code other}, for {@code size} ticks unless told again. */
        STATE,
        /** A ring that pushes out and down from the feet at a, size out. */
        JUMP_RING,
        /** A bolt turns at a and flies on toward b. */
        TURN,
        /** Somebody at a catches fire. */
        IGNITE,
        /** Healed: from a to entity {@code id}, {@code strength} of a big one. */
        HEAL,
        /** A piece of golden heart from a to entity {@code id}. */
        GOLD,
        /** What an explosion made bigger by Payload has on top. */
        PAYLOAD
    }

    public static final Type<ItemFxPayload> TYPE = new Type<>(KcIds.id("item_fx"));
    public static final StreamCodec<FriendlyByteBuf, ItemFxPayload> CODEC = StreamCodec.ofMember(ItemFxPayload::write, ItemFxPayload::new);

    private ItemFxPayload(FriendlyByteBuf buf) {
        this(buf.readEnum(Kind.class), buf.readVec3(), buf.readVec3(), buf.readFloat(), buf.readFloat(), buf.readInt(), buf.readInt());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeEnum(kind);
        buf.writeVec3(a);
        buf.writeVec3(b);
        buf.writeFloat(size);
        buf.writeFloat(strength);
        buf.writeInt(id);
        buf.writeInt(other);
    }

    @Override
    public Type<ItemFxPayload> type() {
        return TYPE;
    }
}
