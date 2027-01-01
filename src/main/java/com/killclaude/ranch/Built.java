package com.killclaude.ranch;

import com.killclaude.meta.ProfilePart;
import com.killclaude.meta.Worlds;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A player's timber and what they built of it, a part of their profile. Both are in one part so that a purchase is one change.
 *
 * @param levels by {@link Building#id}. A building of another build stays in here
 * @param paid   what the last run paid in timber
 */
public record Built(int timber, Map<String, Integer> levels, Receipt paid) {
    private static final int MOST = 9999, KEYS = 32, HIGHEST = 99;

    public static final Built NONE = new Built(0, Map.of(), Receipt.NONE);

    public static final ProfilePart<Built> PART = new ProfilePart<>("ranch_built", 1, RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("timber", 0).forGetter(Built::timber),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("levels", Map.of()).forGetter(Built::levels),
            Receipt.CODEC.optionalFieldOf("paid", Receipt.NONE).forGetter(Built::paid)).apply(i, Built::new)), NONE);

    public Built {
        timber = Math.clamp(timber, 0, MOST);
        Map<String, Integer> fine = new HashMap<>();
        levels.forEach((id, level) -> {
            // A level this build doesn't know yet stays too: level() is what reads it.
            if (ProfilePart.isId(id) && level > 0 && fine.size() < KEYS) fine.put(id, Math.min(level, HIGHEST));
        });
        levels = Map.copyOf(fine);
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
        return level == level(building) + 1 && canBuy(building, bosses) ? new Built(timber - building.price(level), with(building, level), paid) : this;
    }

    private Map<String, Integer> with(Building building, int level) {
        Map<String, Integer> next = new HashMap<>(levels);
        next.put(building.id(), level);
        return next;
    }

    /** Unchanged if this run has paid for that already. */
    public Built paid(UUID run, String what, int more) {
        return more <= 0 || paid.has(run, what) ? this : new Built(timber + more, levels, paid.with(run, what));
    }

    /** For the playground and tests. */
    public Built plus(int more) {
        return new Built(timber + more, levels, paid);
    }

    /** For the playground and tests: that level for nothing. */
    public Built at(Building building, int level) {
        return new Built(timber, with(building, level), paid);
    }
}
