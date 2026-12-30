package com.killclaude.net;

import com.killclaude.KcIds;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jetbrains.annotations.Nullable;

/**
 * S2C: what the locator bar shows (HUD_AND_UI §2a). Sent a few times a second while there is
 * something to show, and once, empty, when there stops being anything.
 */
public record LocatorPayload(List<Entry> entries) implements CustomPacketPayload {
    public static final Type<LocatorPayload> TYPE = new Type<>(KcIds.id("locator"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LocatorPayload> CODEC = StreamCodec.ofMember(LocatorPayload::write, LocatorPayload::new);

    public static final int FLAG_DOWNED = 1;
    /** A teammate in another part of the layer. The position is the way there, and the label says where they are. */
    public static final int FLAG_AWAY = 2;
    /** On the minimap and the big map, never on the bar: a shop. */
    public static final int FLAG_MAP_ONLY = 4;
    /** Something to pick up on the way rather than a goal: the minimap shows it only once it is on the map, and the bar never says how far it is unasked. */
    public static final int FLAG_FIND = 8;

    /**
     * @param kind    {@code Locator.Kind.ordinal()}
     * @param profile whose face to draw (teammates only); null otherwise
     * @param label   what it is called; for a teammate, null unless they are away
     * @param colour  tints the icon
     */
    public record Entry(int kind, int flags, double x, double y, double z, @Nullable UUID profile, @Nullable Component label, int colour) {
        public boolean downed() {
            return (flags & FLAG_DOWNED) != 0;
        }

        public boolean away() {
            return (flags & FLAG_AWAY) != 0;
        }

        public boolean mapOnly() {
            return (flags & FLAG_MAP_ONLY) != 0;
        }

        public boolean find() {
            return (flags & FLAG_FIND) != 0;
        }
    }

    private LocatorPayload(RegistryFriendlyByteBuf buf) {
        this(buf.readList(b -> new Entry(b.readByte(), b.readByte(), b.readDouble(), b.readDouble(), b.readDouble(),
                b.readBoolean() ? b.readUUID() : null,
                b.readBoolean() ? ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf) : null, b.readInt())));
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeCollection(entries, (b, e) -> {
            b.writeByte(e.kind());
            b.writeByte(e.flags());
            b.writeDouble(e.x());
            b.writeDouble(e.y());
            b.writeDouble(e.z());
            b.writeBoolean(e.profile() != null);
            if (e.profile() != null) b.writeUUID(e.profile());
            b.writeBoolean(e.label() != null);
            if (e.label() != null) ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, e.label());
            b.writeInt(e.colour());
        });
    }

    @Override
    public Type<LocatorPayload> type() {
        return TYPE;
    }
}
