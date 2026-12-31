package com.killclaude.subagent;

import com.killclaude.meta.ProfilePart;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * What a player has carved and what they made of it, a part of their profile.
 *
 * @param scraps by world, and so the crests
 * @param made   the pieces made, by id; a build that doesn't know one keeps it
 */
public record Gear(Map<String, Integer> scraps, Map<String, Integer> crests, List<String> made) {
    private static final int MOST = 999, KEYS = 32;

    public static final Gear NONE = new Gear(Map.of(), Map.of(), List.of());

    public static final ProfilePart<Gear> PART = new ProfilePart<>("subagent_gear", 1, RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("scraps", Map.of()).forGetter(Gear::scraps),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("crests", Map.of()).forGetter(Gear::crests),
            Codec.STRING.listOf().optionalFieldOf("made", List.of()).forGetter(Gear::made)).apply(i, Gear::new)), NONE);

    public Gear {
        scraps = fine(scraps);
        crests = fine(crests);
        made = List.copyOf(new LinkedHashSet<>(made.stream().filter(ProfilePart::isId).limit(64).toList()));
    }

    private static Map<String, Integer> fine(Map<String, Integer> counts) {
        Map<String, Integer> out = new HashMap<>();
        counts.forEach((world, n) -> {
            if (ProfilePart.isId(world) && n > 0 && out.size() < KEYS) out.put(world, Math.min(n, MOST));
        });
        return Map.copyOf(out);
    }

    public int scraps(GearSet set) {
        return scraps.getOrDefault(set.world(), 0);
    }

    public int crests(GearSet set) {
        return crests.getOrDefault(set.world(), 0);
    }

    public boolean has(Clothes piece) {
        return made.contains(piece.id());
    }

    public boolean canMake(Clothes piece) {
        GearSet set = piece.set();
        return set != null && !has(piece) && scraps(set) >= GearSet.scraps(piece) && crests(set) >= GearSet.crests(piece);
    }

    private static Map<String, Integer> plus(Map<String, Integer> to, String world, int n) {
        Map<String, Integer> out = new HashMap<>(to);
        out.merge(world, n, Integer::sum);
        return out;
    }

    public Gear carved(GearSet set, int scrap, int crest) {
        return new Gear(plus(scraps, set.world(), scrap), plus(crests, set.world(), crest), made);
    }

    /** Unchanged if it can't be paid for. */
    public Gear make(Clothes piece) {
        if (!canMake(piece)) return this;
        List<String> next = new ArrayList<>(made);
        next.add(piece.id());
        GearSet set = piece.set();
        return new Gear(plus(scraps, set.world(), -GearSet.scraps(piece)), plus(crests, set.world(), -GearSet.crests(piece)), next);
    }
}
