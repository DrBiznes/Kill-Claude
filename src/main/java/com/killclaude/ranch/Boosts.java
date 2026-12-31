package com.killclaude.ranch;

import com.killclaude.meta.Profiles;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunEvents;
import com.killclaude.run.RunManager;
import com.killclaude.run.save.SavePart;
import com.killclaude.world.Playground;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Who has which {@link Sheet} (docs/RANCH.md §6). It is worked out once for each player and run, when they are in it for the first time, and
 * stays in the run's save through every layer, so what is bought or cooked meanwhile counts from the next run. Server thread only.
 */
public final class Boosts {
    private Boosts() {}

    /** Something at the ranch that gives a player a boost. */
    @FunctionalInterface
    public interface Source {
        /**
         * @param sheet what the sources before this one gave
         * @param run   the run it is worked out for, or null to only look. A meal is used up here: note this id with it, because a player whose
         *              game broke down before the first save is asked again with the same one
         * @return the sheet with this source's share on it
         */
        Sheet add(ServerPlayer player, Sheet sheet, @Nullable UUID run);
    }

    private static final List<Source> SOURCES = new CopyOnWriteArrayList<>();
    /** Of the run that is on, or was last. */
    private static final Map<UUID, Sheet> SHEETS = new HashMap<>();
    /** What the playground gave somebody to try. */
    private static final Map<UUID, Sheet> TRIED = new HashMap<>();

    /** Add yours once, when the mod loads. */
    public static void source(Source source) {
        SOURCES.add(source);
    }

    static void init(IEventBus bus) {
        RunEvents.listen((run, event) -> {
            if (event instanceof RunEvent.Began) {
                SHEETS.clear();
                run.keep(new Kept(SHEETS));
            }
        });
        // Not at RunEvent.Arrived: somebody's profile may come a moment after they do.
        bus.addListener((ServerTickEvent.Post event) -> {
            Run run = RunManager.current();
            if (run == null || !run.counts()) return;
            for (ServerPlayer player : run.party()) if (!SHEETS.containsKey(player.getUUID()) && Profiles.ready(player)) SHEETS.put(player.getUUID(), sheet(player, run.id()));
        });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> TRIED.remove(event.getEntity().getUUID()));
        bus.addListener((ServerStoppedEvent event) -> {
            SHEETS.clear();
            TRIED.clear();
        });
    }

    private static Sheet sheet(ServerPlayer player, @Nullable UUID run) {
        Sheet sheet = Sheet.NONE;
        for (Source source : SOURCES) sheet = source.add(player, sheet, run);
        return sheet;
    }

    /** What this player has in the run they are in. {@link Sheet#NONE} outside of one, in practice, and for whoever has nothing. */
    public static Sheet of(ServerPlayer player) {
        Sheet tried = tried(player);
        if (tried != null) return tried;
        Run run = RunManager.current();
        return run == null || !run.counts() ? Sheet.NONE : SHEETS.getOrDefault(player.getUUID(), Sheet.NONE);
    }

    /** What this player would have in a run that starts now. For the training dummy at the ranch; nothing is used up. */
    public static Sheet atRanch(ServerPlayer player) {
        Sheet tried = tried(player);
        return tried != null ? tried : Profiles.ready(player) ? sheet(player, null) : Sheet.NONE;
    }

    // ---- The playground ------------------------------------------------------------------------------

    private static @Nullable Sheet tried(ServerPlayer player) {
        Sheet tried = TRIED.get(player.getUUID());
        return tried != null && Playground.owns(player.server) ? tried : null;
    }

    /** This player has that sheet everywhere until they leave, or their own again with null. Counts for nothing outside of the playground. */
    public static void test(ServerPlayer player, @Nullable Sheet sheet) {
        if (sheet == null) TRIED.remove(player.getUUID());
        else TRIED.put(player.getUUID(), sheet);
    }

    /** A run's share of it. Whoever dropped out still has theirs in it, for when they come back. Public for tests. */
    public record Kept(Map<UUID, Sheet> sheets) implements SavePart {
        @Override
        public String id() {
            return "ranch_boosts";
        }

        @Override
        public CompoundTag save(HolderLookup.Provider registries) {
            CompoundTag tag = new CompoundTag();
            sheets.forEach((player, sheet) -> tag.put(player.toString(), sheet.save()));
            return tag;
        }

        @Override
        public CompoundTag carry(HolderLookup.Provider registries) {
            return save(registries);
        }

        @Override
        public void load(CompoundTag tag, int version, HolderLookup.Provider registries) {
            Map<UUID, Sheet> had = new HashMap<>();
            for (String player : tag.getAllKeys()) had.put(UUID.fromString(player), Sheet.load(tag.getCompound(player)));
            sheets.putAll(had);
        }
    }
}
