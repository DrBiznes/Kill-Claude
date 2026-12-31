package com.killclaude.ranch.life;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Whose pets are out on the meadow, and whose have a nap (docs/RANCH.md §7). No world in here, so that it can be tested by itself. */
public final class Shares {
    private Shares() {}

    /** Places on the meadow for everybody's pets together. Whoever has no place naps in the barn. */
    public static final int AWAKE = 16;

    /** One pet, by its owner and its {@code Herd.One#key}: two players may well have the same one. */
    public record Who(UUID owner, String key) {}

    /** @param awake at most {@link #AWAKE} @param naps as many as there are beds */
    public record Plan(Set<Who> awake, Set<Who> naps) {}

    /** So many places for each, one at a time all round, until there are no more or nobody wants one. Whoever stands first gets the odd ones. */
    public static int[] split(int[] wants, int places) {
        int[] got = new int[wants.length];
        for (boolean more = true; more && places > 0;) {
            more = false;
            for (int i = 0; i < wants.length && places > 0; i++) {
                if (got[i] >= wants[i]) continue;
                got[i]++;
                places--;
                more = true;
            }
        }
        return got;
    }

    /**
     * @param homes for each player here, the longest here first, who of theirs is at home, those that should be out soonest first
     * @param out   who is out now: they stay out as long as their owner's share lasts, or somebody would vanish whenever a friend picks one
     */
    public static Plan plan(Map<UUID, List<String>> homes, int beds, Collection<Who> out, Collection<Who> first) {
        List<UUID> owners = List.copyOf(homes.keySet());
        int[] wants = owners.stream().mapToInt(owner -> homes.get(owner).size()).toArray(), awake = split(wants, AWAKE), left = new int[wants.length];
        for (int i = 0; i < left.length; i++) left[i] = wants[i] - awake[i];
        int[] naps = split(left, beds);
        Plan plan = new Plan(new java.util.LinkedHashSet<>(), new java.util.LinkedHashSet<>());
        Set<Who> now = new HashSet<>(out), soon = new HashSet<>(first);
        for (int i = 0; i < owners.size(); i++) {
            UUID owner = owners.get(i);
            List<Who> all = new ArrayList<>(homes.get(owner).stream().map(key -> new Who(owner, key)).toList());
            all.sort(Comparator.comparingInt(who -> soon.contains(who) ? 0 : now.contains(who) ? 1 : 2));
            plan.awake.addAll(all.subList(0, awake[i]));
            plan.naps.addAll(all.subList(awake[i], awake[i] + naps[i]));
        }
        return plan;
    }

    /** In the order they came. */
    static <V> Map<UUID, V> map() {
        return new LinkedHashMap<>();
    }
}
