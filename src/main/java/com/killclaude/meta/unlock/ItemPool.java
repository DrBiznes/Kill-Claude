package com.killclaude.meta.unlock;

import com.killclaude.meta.Profiles;
import com.killclaude.run.save.SavePart;
import com.killclaude.world.Playground;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * Which items the run under way may give. <b>Always the host's,</b> for everybody in it, whoever has more: so friends find things they
 * don't have yet. It is settled when the run begins and saved with it, because the shop is stocked from the seed again each time.
 * The odds of a tier don't depend on it. Server thread only.
 */
public final class ItemPool {
    private ItemPool() {}

    /** Empty outside of a run. */
    private static Set<String> locked = Set.of();
    /** The playground is for trying things, so a run there has every item unless a tester asks for their own. */
    private static boolean everything = true;

    /** @param item its id, as in {@link Unlocks} */
    public static boolean allows(String item) {
        return !locked.contains(item);
    }

    /** What the host lacks. */
    public static Set<String> lockedFor(MinecraftServer server) {
        if (server instanceof GameTestServer || everything && Playground.owns(server)) return Set.of();
        ServerPlayer host = host(server);
        return lockedFor(host == null ? Unlocked.NONE : Profiles.get(host, Unlocked.PART));
    }

    /** What this player lacks themselves, for the hub's practice range. Nothing where a run would have everything. */
    public static Set<String> lockedFor(ServerPlayer player) {
        if (player.server instanceof GameTestServer || everything && Playground.owns(player.server)) return Set.of();
        return lockedFor(Profiles.ready(player) ? Profiles.get(player, Unlocked.PART) : Unlocked.NONE);
    }

    public static Set<String> lockedFor(Unlocked unlocked) {
        Set<String> out = new HashSet<>();
        for (String item : Unlocks.all().keySet()) if (!unlocked.has(item)) out.add(item);
        return Set.copyOf(out);
    }

    /** On a server that is nobody's, whoever has the most. */
    private static @Nullable ServerPlayer host(MinecraftServer server) {
        return server.getPlayerList().getPlayers().stream()
                .max(Comparator.<ServerPlayer, Boolean>comparing(p -> server.isSingleplayerOwner(p.getGameProfile())).thenComparing(p -> Catalogue.count(Profiles.get(p, Unlocked.PART)))).orElse(null);
    }

    /** A run begins, new or again. Keep the part before anything is rolled. */
    public static SavePart begin(MinecraftServer server) {
        return begin(lockedFor(server));
    }

    public static SavePart begin(Set<String> without) {
        locked = Set.copyOf(without);
        return new SavePart() {
            @Override
            public String id() {
                return "items";
            }

            @Override
            public CompoundTag save(HolderLookup.Provider registries) {
                CompoundTag tag = new CompoundTag();
                ListTag list = new ListTag();
                locked.forEach(item -> list.add(StringTag.valueOf(item)));
                tag.put("Locked", list);
                return tag;
            }

            /** One run, one pool, however many layers. */
            @Override
            public CompoundTag carry(HolderLookup.Provider registries) {
                return save(registries);
            }

            @Override
            public void load(CompoundTag tag, int version, HolderLookup.Provider registries) {
                Set<String> read = new HashSet<>();
                for (Tag item : tag.getList("Locked", Tag.TAG_STRING)) read.add(item.getAsString());
                locked = Set.copyOf(read);
            }
        };
    }

    public static void end() {
        locked = Set.of();
    }

    /** Tells a guest whose items these are. */
    static void greet(ServerPlayer guest) {
        ServerPlayer host = host(guest.server);
        if (host == null || host == guest) return;
        long there = Catalogue.all().stream().filter(shown -> allows(shown.id())).count();
        guest.sendSystemMessage(Component.translatable("killclaude.unlock.host", host.getDisplayName(), there, Catalogue.all().size()));
    }

    static boolean everything() {
        return everything;
    }

    static void setEverything(boolean on) {
        everything = on;
    }
}
