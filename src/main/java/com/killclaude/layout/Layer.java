package com.killclaude.layout;

import com.killclaude.rooms.level.Site;
import it.unimi.dsi.fastutil.HashCommon;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;

/**
 * One world of the game, whole: its map, its branches and who waits at its end. A new one is an entry in its own package,
 * named in {@link Layers}, its levels and its text ({@code killclaude.map.<id>}).
 *
 * @param spots    the landmark spots on the map, and the branches that can stand on each (docs/ROOMS_AND_PUZZLES.md §3b)
 * @param land     builds the map
 * @param branches all of them: hidden ones, and those that stand on a spot
 * @param finals   the bosses its last fight can have; none in a {@link #stage}
 * @param mix      whether these branches, three of them, make a good run together
 */
public record Layer(String id, List<Spot> spots, Land land, List<Wings.Wing> branches, List<FinalBoss> finals, Predicate<Collection<String>> mix) {
    /** Any three branches go together. */
    public Layer(String id, List<Spot> spots, Land land, List<Wings.Wing> branches, List<FinalBoss> finals) {
        this(id, spots, land, branches, finals, dealt -> true);
    }

    /**
     * A part of the ending (docs/FINALE.md): one level that goes straight ahead, after the last layer. It has no branches, wools,
     * shop or final boss, and is over when it calls {@link com.killclaude.run.Run#finishStage}.
     */
    public static Layer stage(String id, Supplier<Site> level) {
        return new Layer(id, List.of(), (map, buildings) -> level.get(), List.of(), List.of());
    }

    /** Whether this is one of those. */
    public boolean stage() {
        return finals.isEmpty();
    }

    /** @param buildings branch ids. A run finds one of them there */
    public record Spot(String id, List<String> buildings) {}

    @FunctionalInterface
    public interface Land {
        /**
         * @param map       what the level has to be called
         * @param buildings the branch on each spot, in the order of the spots
         */
        Site build(String map, List<String> buildings);
    }

    public Layer {
        if (id.contains(".") || finals.isEmpty() && !branches.isEmpty() || spots.stream().anyMatch(spot -> spot.buildings().isEmpty())) throw new IllegalArgumentException("Not a whole layer: " + id);
        spots = List.copyOf(spots);
        branches = List.copyOf(branches);
        finals = List.copyOf(finals);
    }

    public Component title() {
        return Component.translatable("killclaude.map." + id);
    }

    public Component subtitle() {
        return Component.translatable("killclaude.map." + id + ".sub");
    }

    /**
     * The ids of its maps. With a choice at a spot every other combination is a map of its own ({@code terraces.clock_tower.greenhouse}),
     * because everything keeps levels by id. All of them stand on the same ground, one at a time.
     */
    public List<String> maps() {
        List<String> out = List.of(id);
        if (spots.stream().allMatch(spot -> spot.buildings().size() == 1)) return out;
        for (Spot spot : spots) {
            List<String> longer = new ArrayList<>();
            for (String map : out) for (String building : spot.buildings()) longer.add(map + "." + building);
            out = longer;
        }
        // The first of everything goes by the layer's own name.
        out.set(0, id);
        return out;
    }

    /** The world a level belongs to, by name, whichever of its maps this is. What is the same on all of them goes by this. The id of any other level is its own. */
    public static String of(String map) {
        int dot = map.indexOf('.');
        return dot < 0 ? map : map.substring(0, dot);
    }

    /** Which branch stands on each spot of a map. */
    public List<String> buildings(String map) {
        if (!maps().contains(map)) throw new IllegalArgumentException(id + " has no map " + map);
        return map.equals(id) ? spots.stream().map(spot -> spot.buildings().getFirst()).toList() : Arrays.asList(map.split("\\.")).subList(1, spots.size() + 1);
    }

    public Site build(String map) {
        return land.build(map, buildings(map));
    }

    /** The map the seed picks. */
    public String map(long seed) {
        return pick(maps(), seed ^ 0x3A9L);
    }

    /** The final boss the seed picks. Not in a stage. */
    public FinalBoss finalBoss(long seed) {
        return pick(finals, seed ^ 0xF1A1L);
    }

    /** @return the one with this id, or the first where a build no longer has it */
    public FinalBoss finalBoss(String id) {
        return finals.stream().filter(boss -> boss.id().equals(id)).findFirst().orElse(finals.getFirst());
    }

    private static <T> T pick(List<T> from, long seed) {
        // Mixed, because seeds are small numbers, and close ones would nearly always give the same pick.
        return from.get(new Random(HashCommon.mix(seed)).nextInt(from.size()));
    }

    /** Its handmade branches with a level of their own. */
    public List<String> sealed() {
        return branches.stream().filter(wing -> !wing.building() && !wing.made()).map(Wings.Wing::id).toList();
    }

    /**
     * Deals branches to a map's slots: three open. A slot named after a branch always holds that one; the others take sealed
     * ones that have no slot of their own. One made from a set takes its turn like the others (docs/ROOMS_AND_PUZZLES.md §3c).
     *
     * @return slot to branch id; a slot that stays shut is missing
     */
    public Map<String, String> deal(List<String> slots, long seed) {
        Map<String, String> out = draw(slots, seed);
        for (int again = 1; again < 100 && !mix.test(out.values()); again++) out = draw(slots, HashCommon.mix(seed + again));
        return out;
    }

    private Map<String, String> draw(List<String> slots, long seed) {
        Random random = new Random(seed ^ 0x3A11);
        List<String> open = new ArrayList<>(slots);
        while (open.size() > 3) open.remove(random.nextInt(open.size()));
        List<String> pool = new ArrayList<>(sealed());
        pool.removeAll(slots);
        Collections.shuffle(pool, random);
        Map<String, String> out = new LinkedHashMap<>();
        for (String slot : open) out.put(slot, branches.stream().anyMatch(wing -> wing.id().equals(slot)) ? slot : pool.remove(pool.size() - 1));
        return out;
    }
}
