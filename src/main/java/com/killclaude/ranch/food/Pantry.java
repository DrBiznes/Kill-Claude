package com.killclaude.ranch.food;

import com.killclaude.meta.ProfilePart;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;

/**
 * How much a player has of each {@link Ingredient}, a part of their profile.
 *
 * @param all by id. One of another build stays in here
 */
public record Pantry(Map<String, Integer> all) {
    private static final int MOST = 999, KEYS = 32;

    public static final Pantry NONE = new Pantry(Map.of());

    public static final ProfilePart<Pantry> PART = new ProfilePart<>("ranch_pantry", 1, RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("all", Map.of()).forGetter(Pantry::all)).apply(i, Pantry::new)), NONE);

    public Pantry {
        Map<String, Integer> fine = new HashMap<>();
        all.forEach((id, n) -> {
            if (ProfilePart.isId(id) && n > 0 && fine.size() < KEYS) fine.put(id, Math.min(n, MOST));
        });
        all = Map.copyOf(fine);
    }

    public int count(Ingredient ingredient) {
        return all.getOrDefault(ingredient.id(), 0);
    }

    /** @param more below zero to use some up. It never goes below nothing, so look at {@link #count} in the same change first */
    public Pantry plus(Ingredient ingredient, int more) {
        Map<String, Integer> next = new HashMap<>(all);
        next.merge(ingredient.id(), more, Integer::sum);
        return new Pantry(next);
    }
}
