package com.killclaude.net;

import com.killclaude.KcIds;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jetbrains.annotations.Nullable;

/**
 * S2C: what the locator bar shows (HUD_AND_UI §2a). Sent a few times a second while there is
 * something to show, and once, empty, when there stops being anything.
 */
public record LocatorPayload(List<Entry> entries) implements CustomPacketPayload {
    public static final Type<LocatorPayload> TYPE = new Type<>(KcIds.id("locator"));
    public static final StreamCodec<FriendlyByteBuf, LocatorPayload> CODEC = StreamCodec.ofMember(LocatorPayload::write, LocatorPayload::new);

    public static final int FLAG_DOWNED = 1;

    /**
     * @param kind    {@code Locator.Kind.ordinal()}
     * @param profile whose face to draw (teammates only); null otherwise
     */
    public record Entry(int kind, int flags, double x, double y, double z, @Nullable UUID profile) {
        public boolean downed() {
            return (flags & FLAG_DOWNED) != 0;
        }
    }

    private LocatorPayload(FriendlyByteBuf buf) {
        this(buf.readList(b -> new Entry(b.readByte(), b.readByte(), b.readDouble(), b.readDouble(), b.readDouble(),
                b.readBoolean() ? b.readUUID() : null)));
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeCollection(entries, (b, e) -> {
            b.writeByte(e.kind());
            b.writeByte(e.flags());
            b.writeDouble(e.x());
            b.writeDouble(e.y());
            b.writeDouble(e.z());
            b.writeBoolean(e.profile() != null);
            if (e.profile() != null) b.writeUUID(e.profile());
        });
    }

    @Override
    public Type<LocatorPayload> type() {
        return TYPE;
    }
}
