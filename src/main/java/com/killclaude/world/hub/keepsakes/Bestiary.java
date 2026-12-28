package com.killclaude.world.hub.keepsakes;

import com.killclaude.meta.ProfilePart;
import com.killclaude.meta.Profiles;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/** Every enemy and boss a player has met, by id ({@code EnemyEntities}), and how many of each they beat. Kinds this build doesn't know stay in here. */
public record Bestiary(Map<String, Seen> kinds) {
    private static final int MAX = 256, MOST = 1_000_000;

    /** @param order counts up from 0 in the order they were met: the museum fills its cases like that */
    public record Seen(int order, int beaten) {
        static final Codec<Seen> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("order").forGetter(Seen::order),
                Codec.INT.optionalFieldOf("beaten", 0).forGetter(Seen::beaten)).apply(i, Seen::new));

        public Seen {
            order = Math.clamp(order, 0, MOST);
            beaten = Math.clamp(beaten, 0, MOST);
        }
    }

    public static final Bestiary NONE = new Bestiary(Map.of());

    public static final ProfilePart<Bestiary> PART = new ProfilePart<>("bestiary", 1,
            Codec.unboundedMap(Codec.STRING, Seen.CODEC).xmap(Bestiary::new, Bestiary::kinds), NONE);

    public Bestiary {
        Map<String, Seen> fine = new TreeMap<>();
        kinds.forEach((id, seen) -> {
            if (ProfilePart.isId(id) && fine.size() < MAX) fine.put(id, seen);
        });
        kinds = Collections.unmodifiableMap(fine);
    }

    public boolean has(String kind) {
        return kinds.containsKey(kind);
    }

    public int beaten(String kind) {
        Seen seen = kinds.get(kind);
        return seen == null ? 0 : seen.beaten();
    }

    /** The first one met first. */
    public List<String> inOrder() {
        return kinds.entrySet().stream().sorted(Comparator.comparingInt((Map.Entry<String, Seen> e) -> e.getValue().order()).thenComparing(Map.Entry::getKey)).map(Map.Entry::getKey).toList();
    }

    public Bestiary with(String kind, int beaten) {
        Map<String, Seen> next = new TreeMap<>(kinds);
        Seen seen = next.get(kind);
        int order = kinds.values().stream().mapToInt(Seen::order).max().orElse(-1) + 1;
        next.put(kind, seen == null ? new Seen(order, beaten) : new Seen(seen.order(), (int) Math.min(MOST, (long) seen.beaten() + beaten)));
        return new Bestiary(next);
    }

    /** On the server. Meeting something again changes nothing. */
    static void met(UUID player, String kind) {
        Profiles.change(player, PART, old -> old.has(kind) ? old : old.with(kind, 0));
    }

    static void beat(UUID player, String kind, int times) {
        Profiles.change(player, PART, old -> old.with(kind, times));
    }
}
