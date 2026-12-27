package com.killclaude.net;

import com.killclaude.KcIds;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * S2C: how the maps look at where the receiver is (HUD_AND_UI §3). Sent when it changes.
 *
 * @param view   {@code run.MapFeed.View.ordinal()}
 * @param run    another number is another run: the map forgets what it has seen
 * @param zone   the level they are in, which is all the big map may show; null for no big map
 * @param places what the level wants to be found again
 */
public record MapViewPayload(int view, int run, @Nullable AABB zone, List<Place> places) implements CustomPacketPayload {
    public static final Type<MapViewPayload> TYPE = new Type<>(KcIds.id("map_view"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MapViewPayload> CODEC = StreamCodec.ofMember(MapViewPayload::write, MapViewPayload::new);

    public record Place(Vec3 pos, Component name, Item icon) {
        private static final StreamCodec<RegistryFriendlyByteBuf, Item> ITEM = ByteBufCodecs.registry(Registries.ITEM);

        private Place(RegistryFriendlyByteBuf buf) {
            this(buf.readVec3(), ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf), ITEM.decode(buf));
        }

        private void write(RegistryFriendlyByteBuf buf) {
            buf.writeVec3(pos);
            ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, name);
            ITEM.encode(buf, icon);
        }
    }

    private MapViewPayload(RegistryFriendlyByteBuf buf) {
        this(buf.readByte(), buf.readVarInt(), buf.readBoolean() ? new AABB(buf.readVec3(), buf.readVec3()) : null, buf.readList(b -> new Place(buf)));
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeByte(view);
        buf.writeVarInt(run);
        buf.writeBoolean(zone != null);
        if (zone != null) {
            buf.writeVec3(zone.getMinPosition());
            buf.writeVec3(zone.getMaxPosition());
        }
        buf.writeCollection(places, (b, place) -> place.write(buf));
    }

    @Override
    public Type<MapViewPayload> type() {
        return TYPE;
    }
}
