package com.killclaude.rooms.level;

import com.google.common.collect.Iterables;
import com.killclaude.KillClaude;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layers;
import com.killclaude.layout.Wings;
import com.killclaude.rooms.content.hub.Homestead;
import com.killclaude.rooms.content.hub.HubPlan;
import com.killclaude.rooms.sets.Layouts;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.Util;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Every level, by id. A level is sculpted from code off the server thread the first time it is
 * needed, then kept: the code is seeded and pure, so it is the same level every time.
 */
public final class Levels {
    private Levels() {}

    /** Every main area a run can start on. */
    public static List<String> mainAreas() {
        return Layers.maps();
    }

    private static final Map<String, Supplier<Site>> ALL = new LinkedHashMap<>();
    private static final Map<String, CompletableFuture<Site>> BUILT = new ConcurrentHashMap<>();

    static {
        for (Layer layer : Layers.ALL) {
            for (String map : layer.maps()) ALL.put(map, () -> layer.build(map));
            for (Wings.Wing wing : layer.branches()) if (!wing.building() && !wing.made()) ALL.put(wing.id(), wing.level());
        }
        for (Layer stage : Layers.ENDING) ALL.put(stage.id(), () -> stage.build(stage.id()));
        ALL.put("hub", HubPlan::build);
        ALL.put("hub_before", HubPlan::buildBefore);
        // The hub's new land (docs/HUB.md). It takes the place of the two above once its buildings are in.
        ALL.put("homestead", () -> Homestead.build(false));
        ALL.put("homestead_before", () -> Homestead.build(true));
        ALL.put("rink", com.killclaude.rooms.content.branches.rink.Rink::build);
        ALL.put("cold_storage", com.killclaude.rooms.content.cold_storage.ColdStorage::build);
        ALL.put(com.killclaude.rooms.content.branches.finders_keepers.FindersKeepers.WING.id(),
                com.killclaude.rooms.content.branches.finders_keepers.FindersKeepers.WING.level());
        ALL.put(com.killclaude.rooms.content.cache.Cache.ID, com.killclaude.rooms.content.cache.Cache::build);
    }

    public static List<String> ids() {
        return List.copyOf(ALL.keySet());
    }

    /** The level somebody stands in, run or not, or null. Only levels that have been needed already. */
    public static @Nullable Site at(ResourceKey<Level> dimension, Vec3 pos) {
        for (CompletableFuture<Site> built : Iterables.concat(BUILT.values(), Layouts.sites())) {
            Site site = built.isCompletedExceptionally() ? null : built.getNow(null);
            if (site == null || site.dimension != dimension) continue;
            // Above and below it still counts: falling, or flying over it.
            AABB zone = site.zone();
            if (pos.x >= zone.minX && pos.x <= zone.maxX && pos.z >= zone.minZ && pos.z <= zone.maxZ) return site;
        }
        return null;
    }

    /** A branch made from a set is the one {@link Layouts} holds now, so only that one is kept. */
    public static CompletableFuture<Site> get(String id) {
        return Layouts.has(id) ? Layouts.get(id) : BUILT.computeIfAbsent(id, key -> sculpt(key, ALL.get(key)));
    }

    /** Builds a level off the server thread and works out what every level needs. */
    public static CompletableFuture<Site> sculpt(String key, Supplier<Site> level) {
        return CompletableFuture.supplyAsync(() -> {
            long start = System.nanoTime();
            Site site = level.get();
            site.sculpt.connect();
            long built = System.nanoTime();
            Site.Arrival in = site.arrivals.get("in");
            Reachable reach = new Reachable(site);
            site.traps = reach.traps(net.minecraft.core.BlockPos.containing(in.pos()));
            KillClaude.LOGGER.info("[levels] sculpted {}: {} sections in {} ms; {} spots to stand, {} without a way out, {} ms", key, site.volume.sectionCount(), (built - start) / 1_000_000,
                    reach.count(), site.traps.size(), (System.nanoTime() - built) / 1_000_000);
            return site;
        }, Util.backgroundExecutor());
    }
}
