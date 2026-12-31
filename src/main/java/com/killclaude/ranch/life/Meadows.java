package com.killclaude.ranch.life;

import com.killclaude.meta.Profiles;
import com.killclaude.ranch.RanchLook;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.world.hub.Hub;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/** The ranches of the two versions of the hub. Each lives only while somebody is near enough to see it. */
public final class Meadows {
    private Meadows() {}

    /** From the middle of the meadow. */
    static final double SEEN_FROM = 72;

    private static final Map<Boolean, Meadow> OPEN = new HashMap<>();

    static void init(IEventBus bus) {
        bus.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        bus.addListener((ServerStoppingEvent event) -> closeAll());
        bus.addListener((ServerStoppedEvent event) -> {
            OPEN.clear();
            LATER.clear();
        });
    }

    private record Later(UUID player, Consumer<Meadow> what) {}

    private static final List<Later> LATER = new ArrayList<>();

    /** Once this player's ranch has been open for a moment, so that everybody on it is out. */
    static void when(ServerPlayer player, Consumer<Meadow> what) {
        LATER.removeIf(later -> later.player.equals(player.getUUID()));
        LATER.add(new Later(player.getUUID(), what));
    }

    private static void closeAll() {
        OPEN.values().forEach(Meadow::close);
        OPEN.clear();
    }

    private static void tick(MinecraftServer server) {
        for (boolean after : new boolean[] {false, true}) {
            ServerLevel level = server.getLevel(HubLayout.LAND.dimension(after));
            Meadow meadow = OPEN.get(after);
            if (level == null || !near(level, after)) {
                if (meadow != null) {
                    meadow.close();
                    OPEN.remove(after);
                }
                continue;
            }
            if (meadow == null) OPEN.put(after, meadow = new Meadow(level, HubLayout.LAND.world(Vec3.ZERO), building -> RanchLook.level(level, building)));
            meadow.tick(level.players().stream().filter(Profiles::ready).toList());
            if (LATER.isEmpty() || meadow.ticks() < 40) continue;
            Meadow now = meadow;
            for (Later later : List.copyOf(LATER)) {
                if (level.getPlayerByUUID(later.player) == null || !LATER.remove(later)) continue;
                later.what.accept(now);
            }
        }
    }

    /** Somebody is near, and the land is there: not while it is still being put down. */
    private static boolean near(ServerLevel level, boolean after) {
        if (level.players().isEmpty() || !Hub.ready(after)) return false;
        Vec3 middle = HubLayout.LAND.world(HubRanch.MIDDLE);
        for (ServerPlayer player : level.players()) {
            if (!player.position().closerThan(middle, SEEN_FROM)) continue;
            BlockPos ground = BlockPos.containing(middle).below();
            return level.isLoaded(ground) && !level.isEmptyBlock(ground);
        }
        return false;
    }

    /** The ranch on that level, or null while nobody is near it. */
    public static @Nullable Meadow of(ServerLevel level) {
        for (Meadow meadow : OPEN.values()) if (meadow.level == level) return meadow;
        return null;
    }

    /** For tests and robots: every ranch there is now. */
    public static List<Meadow> all() {
        return List.copyOf(OPEN.values());
    }
}
