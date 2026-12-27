package com.killclaude.world.miniature;

import com.killclaude.meta.ProfilePart;
import com.mojang.serialization.Codec;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/**
 * How much of each miniature world a player has seen being uncovered. It follows what they earned ({@link MiniWorld#earned}) once they
 * stand in front of the table, so that nobody misses the sheet coming off.
 */
public record Unveiled(Map<String, Integer> worlds) {
    private static final int MAX = 64;

    public static final Unveiled NONE = new Unveiled(Map.of());

    public static final ProfilePart<Unveiled> PART = new ProfilePart<>("unveiled", 1, Codec.unboundedMap(Codec.STRING, Codec.INT).xmap(Unveiled::new, Unveiled::worlds), NONE);

    public Unveiled {
        Map<String, Integer> fine = new TreeMap<>();
        worlds.forEach((id, stage) -> {
            if (ProfilePart.isId(id) && fine.size() < MAX) fine.put(id, Math.clamp(stage, MiniWorld.COVERED, MiniWorld.FINISHED));
        });
        worlds = Collections.unmodifiableMap(fine);
    }

    public int get(String world) {
        return worlds.getOrDefault(world, MiniWorld.COVERED);
    }

    /** Never back. */
    public Unveiled with(String world, int stage) {
        if (stage <= get(world)) return this;
        Map<String, Integer> next = new TreeMap<>(worlds);
        next.put(world, stage);
        return new Unveiled(next);
    }
}
