package com.killclaude.run.kits;

import com.killclaude.KillClaude;
import com.killclaude.world.ArenaSession;
import com.mojang.serialization.Codec;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Which starting set each player carries into the next run. The one place class selection goes through:
 * the invite lobby, the hub's class room and the pedestals at the start of a run all call {@link #choose}.
 * Saved on the player. Server thread only.
 */
public final class Loadouts {
    private Loadouts() {}

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, KillClaude.MODID);

    /** The set's id; empty until the player has picked one. A string, so a set that is ever removed reads as "not chosen". */
    private static final Supplier<AttachmentType<String>> CHOSEN = ATTACHMENTS.register("starting_set",
            () -> AttachmentType.builder(() -> "").serialize(Codec.STRING).copyOnDeath().build());

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }

    public static boolean hasChosen(ServerPlayer player) {
        return StartingSet.byId(player.getData(CHOSEN.get())) != null;
    }

    /** The player's set, or the Blade if they never picked one. */
    public static StartingSet get(ServerPlayer player) {
        StartingSet set = StartingSet.byId(player.getData(CHOSEN.get()));
        return set == null ? StartingSet.BLADE : set;
    }

    /** Remembers the choice, and swaps the items in hand wherever those are ours to swap (hub, run, playground). */
    public static void choose(ServerPlayer player, StartingSet set) {
        player.setData(CHOSEN.get(), set.id());
        ArenaSession.rekit(player, set.startingItems());
    }
}
