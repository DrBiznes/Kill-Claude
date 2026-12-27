package com.killclaude.net;

import com.killclaude.KcIds;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/** S2C: what each party member carries, for the party list (HUD_AND_UI §2d). About once a second. */
public record BuildsPayload(List<Build> builds) implements CustomPacketPayload {
    public static final Type<BuildsPayload> TYPE = new Type<>(KcIds.id("builds"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BuildsPayload> CODEC = StreamCodec.ofMember(BuildsPayload::write, BuildsPayload::new);

    /**
     * @param gear     weapons and tools, as they are
     * @param passives one stack for each kind, counting every copy
     */
    public record Build(UUID id, int tokens, List<ItemStack> gear, List<ItemStack> passives) {}

    private BuildsPayload(RegistryFriendlyByteBuf buf) {
        this(buf.readList(b -> new Build(b.readUUID(), b.readVarInt(), ItemStack.OPTIONAL_LIST_STREAM_CODEC.decode(buf),
                ItemStack.OPTIONAL_LIST_STREAM_CODEC.decode(buf))));
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeCollection(builds, (b, build) -> {
            b.writeUUID(build.id());
            b.writeVarInt(build.tokens());
            ItemStack.OPTIONAL_LIST_STREAM_CODEC.encode(buf, build.gear());
            ItemStack.OPTIONAL_LIST_STREAM_CODEC.encode(buf, build.passives());
        });
    }

    @Override
    public Type<BuildsPayload> type() {
        return TYPE;
    }
}
