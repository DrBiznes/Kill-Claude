package com.killclaude.rooms.chest;

import com.killclaude.KcIds;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * S2C: how one chest is for the receiver, and only for them.
 *
 * @param what  why it is sent
 * @param open  they have opened it. With nothing in {@code items} it is empty
 * @param tier  of the best thing in it, -1 for none
 * @param items what lies in it, the best last. Of a shut chest only what a note lets them see
 * @param note  the director's line on the lid
 * @param price what it costs them, in Tokens
 * @param shines whether they see it from far off until they open it
 */
public record ChestPayload(BlockPos pos, What what, boolean open, int tier, List<Item> items, @Nullable Component note, int price, boolean shines) implements CustomPacketPayload {
    public enum What {
        /** So that they know. */
        IS,
        /** They have just opened it. */
        OPENS,
        /** They can't open it: it rattles. */
        REFUSES,
        /** A friend has just opened it for themselves. The rest says nothing. */
        FRIEND
    }

    /** @param stack one of it, however many there are */
    public record Item(int id, ItemStack stack, int count) {
        private Item(RegistryFriendlyByteBuf buf) {
            this(buf.readVarInt(), ItemStack.STREAM_CODEC.decode(buf), buf.readVarInt());
        }

        private void write(RegistryFriendlyByteBuf buf) {
            buf.writeVarInt(id);
            ItemStack.STREAM_CODEC.encode(buf, stack);
            buf.writeVarInt(count);
        }
    }

    public static final Type<ChestPayload> TYPE = new Type<>(KcIds.id("chest"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ChestPayload> CODEC = StreamCodec.ofMember(ChestPayload::write, ChestPayload::new);

    /** Assigned only from client code. */
    public static volatile Consumer<ChestPayload> onReceive = payload -> {};

    private ChestPayload(RegistryFriendlyByteBuf buf) {
        this(buf.readBlockPos(), buf.readEnum(What.class), buf.readBoolean(), buf.readByte(), buf.readList(b -> new Item(buf)),
                buf.readBoolean() ? ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf) : null, buf.readVarInt(), buf.readBoolean());
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeEnum(what);
        buf.writeBoolean(open);
        buf.writeByte(tier);
        buf.writeCollection(items, (b, item) -> item.write(buf));
        buf.writeBoolean(note != null);
        if (note != null) ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, note);
        buf.writeVarInt(price);
        buf.writeBoolean(shines);
    }

    @Override
    public Type<ChestPayload> type() {
        return TYPE;
    }
}
