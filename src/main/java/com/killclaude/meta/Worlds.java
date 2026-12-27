package com.killclaude.meta;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.UnaryOperator;
import net.minecraft.core.UUIDUtil;

/**
 * The worlds a player has been to, by the map's id ({@code Levels.MAPS}), for the miniature worlds in the hub. A world of a
 * build this one doesn't know stays in here.
 */
public record Worlds(Map<String, World> visited) {
    private static final int MAX_WORLDS = 64;
    private static final int MAX_COUNT = 1_000_000;
    private static final long MAX_SECONDS = 100_000L * 3600;

    /**
     * @param visits     runs that went there, also those that were lost or left
     * @param beaten     runs that were won there
     * @param seconds    time played there
     * @param lastPlayed as in {@link System#currentTimeMillis}
     * @param lastRun    the last visit's run, so that going on with a saved run is no new visit
     */
    public record World(int visits, int beaten, long seconds, long lastPlayed, Optional<UUID> lastRun) {
        public static final World NEW = new World(0, 0, 0, 0, Optional.empty());

        static final Codec<World> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("visits", 0).forGetter(World::visits),
                Codec.INT.optionalFieldOf("beaten", 0).forGetter(World::beaten),
                Codec.LONG.optionalFieldOf("seconds", 0L).forGetter(World::seconds),
                Codec.LONG.optionalFieldOf("last_played", 0L).forGetter(World::lastPlayed),
                UUIDUtil.CODEC.optionalFieldOf("last_run").forGetter(World::lastRun)).apply(i, World::new));

        public World {
            visits = Math.clamp(visits, 0, MAX_COUNT);
            beaten = Math.clamp(beaten, 0, MAX_COUNT);
            seconds = Math.clamp(seconds, 0, MAX_SECONDS);
            lastPlayed = Math.max(0, lastPlayed);
        }
    }

    public static final Worlds NONE = new Worlds(Map.of());

    public static final ProfilePart<Worlds> PART = new ProfilePart<>("worlds", 1,
            Codec.unboundedMap(Codec.STRING, World.CODEC).xmap(Worlds::new, Worlds::visited), NONE);

    public Worlds {
        Map<String, World> fine = new TreeMap<>();
        visited.forEach((id, world) -> {
            if (ProfileData.isId(id) && fine.size() < MAX_WORLDS) fine.put(id, world);
        });
        visited = Collections.unmodifiableMap(fine);
    }

    public World get(String world) {
        return visited.getOrDefault(world, World.NEW);
    }

    public boolean hasVisited(String world) {
        return get(world).visits() > 0;
    }

    public boolean hasBeaten(String world) {
        return get(world).beaten() > 0;
    }

    private Worlds with(String world, UnaryOperator<World> how) {
        Map<String, World> next = new TreeMap<>(visited);
        next.put(world, how.apply(get(world)));
        return new Worlds(next);
    }

    // ---- What happens to a player, on the server ------------------------------------------------

    /** A player is in this world. Coming back to the same run counts once. */
    public static void visit(UUID player, String world, UUID run) {
        long now = System.currentTimeMillis();
        Profiles.change(player, PART, worlds -> worlds.with(world, w -> w.lastRun().equals(Optional.of(run)) ? w
                : new World(w.visits() + 1, w.beaten(), w.seconds(), now, Optional.of(run))));
    }

    public static void played(UUID player, String world, int seconds) {
        long now = System.currentTimeMillis();
        Profiles.change(player, PART, worlds -> worlds.with(world, w -> new World(w.visits(), w.beaten(), w.seconds() + seconds, now, w.lastRun())));
    }

    public static void beaten(UUID player, String world) {
        long now = System.currentTimeMillis();
        Profiles.change(player, PART, worlds -> worlds.with(world, w -> new World(w.visits(), w.beaten() + 1, w.seconds(), now, w.lastRun())));
    }
}
