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
 * @param item     the {@code Passive} ordinal of the worn model it comes from (-1: none)
 */
public record ItemFxPayload(Kind kind, Vec3 a, Vec3 b, float size, float strength, int id, int other, int item) implements CustomPacketPayload {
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
        PAYLOAD,
        /** A flash on the model of {@code item} worn by player {@code id}; {@code strength} 1 is a big one. */
        SPOT,
        /** Cascading Failure's blast at a, out to size. */
        CASCADE,
        /** Blast Radius' blast at a, out to size. */
        BLAST,
        /** Orphan Process bursts out of whoever fell at a. */
        ORPHANS,
        /** A crit of Critical Path at a. */
        CRIT,
        /** Cherry-Pick paid off for player {@code id}. */
        CHERRY,
        /** Deep Freeze: the ice bursts at a, out to size. */
        SHATTER,
        /** Power Surge's storm stands at a for {@code other} ticks and reaches size. */
        SURGE,
        /** Terminal Velocity lands at a, out to size. */
        CRATER,
        /** And takes off again from a. */
        COLUMN,
        /** A ghost of a hit on entity {@code id} at a, landing in {@code other} ticks; {@code strength} 1 is Double Dispatch's. */
        GHOST,
        /** Last Token's shot from a to b. */
        LANCE,
        /** Flush at a, out to size. */
        FLUSH,
        /** Follow-Through's wave from a to b, {@code size} to each side. */
        CRESCENT,
        /** Thermal Throttle softened what entity {@code id} did. */
        THROTTLE,
        /** Root Access made a hit on entity {@code id} bigger. */
        ROOT,
        /** Under Load: {@code other} enemies count for player {@code id}. */
        LOAD,
        /** Package Manager delivers to player {@code id}. */
        PARCEL,
        /** A bleed is opened on entity {@code id} at a. */
        WOUND,
        /** One beat of the bleeding of entity {@code id}, of {@code other} wounds. */
        BLEED_BEAT,
        /** Segfault: the fallen bursts at a, out to size. */
        BLOOD_BURST,
        /** And reaches entity {@code id}, from a to b. */
        BLOOD_LINK,
        /** The sign of {@code item}, one of those from before 2.0; what the numbers mean is the sign's own (client/Signs). */
        SIGN,
        /** Player {@code id}'s Attention Head is on entity {@code other} with {@code strength} of its focus, for {@code size} ticks unless told again. */
        GAZE,
        /** The playground's stand-in runs from a to b, for whoever asked. */
        STAND_IN
    }

    public static final Type<ItemFxPayload> TYPE = new Type<>(KcIds.id("item_fx"));
    public static final StreamCodec<FriendlyByteBuf, ItemFxPayload> CODEC = StreamCodec.ofMember(ItemFxPayload::write, ItemFxPayload::new);

    private ItemFxPayload(FriendlyByteBuf buf) {
        this(buf.readEnum(Kind.class), buf.readVec3(), buf.readVec3(), buf.readFloat(), buf.readFloat(), buf.readInt(), buf.readInt(), buf.readInt());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeEnum(kind);
        buf.writeVec3(a);
        buf.writeVec3(b);
        buf.writeFloat(size);
        buf.writeFloat(strength);
        buf.writeInt(id);
        buf.writeInt(other);
        buf.writeInt(item);
    }

    @Override
    public Type<ItemFxPayload> type() {
        return TYPE;
    }
}
