package com.killclaude.items.worn;

import com.killclaude.items.Passive;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * How many copies of each passive a player carries, sent to that player and to everyone who can see them. Written by the
 * server when the count changes. Not saved: it is counted again from the inventory.
 */
public final class Worn {
    private Worn() {}

    /** Copies by {@link Passive#ordinal()}. */
    private static Supplier<AttachmentType<List<Integer>>> counts;

    public static void register(DeferredRegister<AttachmentType<?>> attachments) {
        counts = attachments.register("worn", () -> AttachmentType.builder(() -> List.<Integer>of())
                .sync(ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list())).build());
    }

    /** Server side. */
    public static void set(Player player, int[] copies) {
        player.setData(counts, Arrays.stream(copies).boxed().toList());
    }

    /** Server side. */
    public static void clear(Player player) {
        player.removeData(counts);
    }

    /** Copies by {@link Passive#ordinal()}, on either side; empty if the player carries nothing that counts. */
    public static List<Integer> of(Player player) {
        return player.getExistingData(counts).orElse(List.of());
    }
}
