package com.killclaude.rooms.level;

import com.google.common.collect.Iterables;
import com.killclaude.KillClaude;
import com.killclaude.layout.Wings;
import com.killclaude.rooms.content.hub.Homestead;
import com.killclaude.rooms.content.hub.HubPlan;
import com.killclaude.rooms.content.onboarding.Campus;
import com.killclaude.rooms.content.onboarding.Plateau;
import com.killclaude.rooms.content.onboarding.Terraces;
import com.killclaude.rooms.content.sandbox.Sandbox;
import com.killclaude.rooms.sets.Layouts;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.stream.Stream;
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

    public static final List<String> MAPS = List.of("terraces");

    /** The maps The Terraces replaced. No run picks one by itself; the playground still starts them, to compare. */
    public static final List<String> OLD_MAPS = List.of("plateau", "campus");

    /** Every main area a run can start on. */
    public static List<String> mainAreas() {
        return Stream.concat(MAPS.stream(), OLD_MAPS.stream()).toList();
    }

    private static final Map<String, Supplier<Site>> ALL = new LinkedHashMap<>();
    private static final Map<String, CompletableFuture<Site>> BUILT = new ConcurrentHashMap<>();

    static {
        ALL.put("plateau", Plateau::build);
        ALL.put("campus", Campus::build);
        // Layer 1's main area (docs/layers/onboarding/TERRAIN.md).
        ALL.put("terraces", Terraces::build);
        // Layer 2's main area (docs/layers/sandbox/README.md). Only a rough shape so far, and no run goes there.
        ALL.put("sandbox", Sandbox::build);
        for (Wings.Wing wing : Wings.all()) if (!wing.building()) ALL.put(wing.id(), wing.level());
        for (Wings.Wing wing : Wings.hidden()) ALL.put(wing.id(), wing.level());
        ALL.put("hub", HubPlan::build);
        ALL.put("hub_before", HubPlan::buildBefore);
        // The hub's new land (docs/HUB.md). It takes the place of the two above once its buildings are in.
        ALL.put("homestead", () -> Homestead.build(false));
        ALL.put("homestead_before", () -> Homestead.build(true));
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
