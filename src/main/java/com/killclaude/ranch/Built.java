package com.killclaude.ranch;

import com.killclaude.meta.ProfilePart;
import com.killclaude.meta.Worlds;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A player's timber and what they built of it, a part of their profile. Both are in one part so that a purchase is one change.
 *
 * @param levels by {@link Building#id}. A building of another build stays in here
 * @param paid   what the last run paid in timber
 * @param trips  the expeditions under way: by {@code Herd.One#key}, how many runs that Subagent has been out. They are in here so that a
 *               trip's end and its timber are one change
 */
public record Built(int timber, Map<String, Integer> levels, Receipt paid, Map<String, Integer> trips) {
    private static final int MOST = 9999, KEYS = 32, HIGHEST = 99, MOST_PETS = 128;

    public static final Built NONE = new Built(0, Map.of(), Receipt.NONE, Map.of());

    public static final ProfilePart<Built> PART = new ProfilePart<>("ranch_built", 1, RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("timber", 0).forGetter(Built::timber),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("levels", Map.of()).forGetter(Built::levels),
            Receipt.CODEC.optionalFieldOf("paid", Receipt.NONE).forGetter(Built::paid),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("trips", Map.of()).forGetter(Built::trips)).apply(i, Built::new)), NONE);

    /** The receipt's word for a run's share of the expeditions. */
    private static final String TRIPS = "trips";

    public Built {
        timber = Math.clamp(timber, 0, MOST);
        Map<String, Integer> fine = new HashMap<>();
        levels.forEach((id, level) -> {
            // A level this build doesn't know yet stays too: level() is what reads it.
            if (ProfilePart.isId(id) && level > 0 && fine.size() < KEYS) fine.put(id, Math.min(level, HIGHEST));
        });
        levels = Map.copyOf(fine);
        Map<String, Integer> out = new HashMap<>();
        trips.forEach((pet, runs) -> {
            if (isPet(pet) && runs > 0 && out.size() < MOST_PETS) out.put(pet, Math.min(runs, RanchTuning.TRIP_RUNS - 1));
        });
        trips = Map.copyOf(out);
    }

    /** A kind and a skin with a dot between. */
    private static boolean isPet(String key) {
        int dot = key.indexOf('.');
        return dot > 0 && ProfilePart.isId(key.substring(0, dot)) && ProfilePart.isId(key.substring(dot + 1));
    }

    /** How many runs this one's expedition has lasted, 0 if none is under way. */
    public int trip(String pet) {
        return trips.getOrDefault(pet, 0);
    }

    /**
     * A run that counts is over, and those left at home have been out for it (docs/RANCH.md §2a). The {@link RanchTuning#TRIPS_MOST} who
     * have been out longest go on, then the others in their own order; whoever reaches {@link RanchTuning#TRIP_RUNS} is back with timber.
     * Unchanged if this run has been counted.
     *
     * @param home {@code Herd.One#key} of everybody who stayed at home. The trip of one that came along waits for it
     */
    public Built expedition(UUID run, List<String> home) {
        if (paid.has(run, TRIPS) || home.isEmpty()) return this;
        Map<String, Integer> next = new LinkedHashMap<>(trips);
        int more = 0;
        for (String pet : going(home)) {
            int runs = trip(pet) + 1;
            if (runs >= RanchTuning.TRIP_RUNS) {
                more += RanchTuning.TRIP_TIMBER;
                next.remove(pet);
            } else next.put(pet, runs);
        }
        return new Built(timber + more, levels, paid.with(run, TRIPS), next);
    }

    /** Who of those at home is out for the next run. */
    public List<String> going(Collection<String> home) {
        return home.stream().sorted((a, b) -> Integer.compare(trip(b), trip(a))).limit(RanchTuning.TRIPS_MOST).toList();
    }

    public int level(Building building) {
        return Math.clamp(levels.getOrDefault(building.id(), 0), building.first(), Building.TOP);
    }

    /** Layer bosses this player has ever beaten, each time counted. The stages of the ending are no layers. */
    public static int bosses(Worlds worlds) {
        return worlds.visited().values().stream().mapToInt(Worlds.World::beaten).sum();
    }

    /** Whether the next level could be bought now. */
    public boolean canBuy(Building building, int bosses) {
        int next = level(building) + 1;
        return next <= Building.TOP && timber >= building.price(next) && bosses >= building.bosses(next);
    }

    /**
     * Unchanged if it can't be paid for or isn't due.
     *
     * @param level  the one that was asked for. Only the next one is sold, so a click that comes twice buys once
     * @param bosses {@link #bosses(Worlds)}
     */
    public Built buy(Building building, int level, int bosses) {
        return level == level(building) + 1 && canBuy(building, bosses) ? new Built(timber - building.price(level), with(building, level), paid, trips) : this;
    }

    private Map<String, Integer> with(Building building, int level) {
        Map<String, Integer> next = new HashMap<>(levels);
        next.put(building.id(), level);
        return next;
    }

    /** Unchanged if this run has paid for that already. */
    public Built paid(UUID run, String what, int more) {
        return more <= 0 || paid.has(run, what) ? this : new Built(timber + more, levels, paid.with(run, what), trips);
    }

    /** For the playground and tests. */
    public Built plus(int more) {
        return new Built(timber + more, levels, paid, trips);
    }

    /** For the playground and tests: that level for nothing. */
    public Built at(Building building, int level) {
        return new Built(timber, with(building, level), paid, trips);
    }
}
