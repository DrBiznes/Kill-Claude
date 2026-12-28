package com.killclaude.run;

import com.killclaude.layout.FinalBoss;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layers;
import com.killclaude.layout.Wings;
import it.unimi.dsi.fastutil.HashCommon;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jetbrains.annotations.Nullable;

/**
 * Everything that is settled before a layer begins, and kept by the save. The seed makes every choice. Whoever wants to choose
 * instead replaces it here, while the run is prepared: the seed's pick has been drawn by then, so nothing after it shifts.
 *
 * @param route     the ids of the layers this run crosses, in order, and after them the stages of the ending
 * @param layer     which of them this is, from 1. For how deep in the game that is, see {@link #depth}
 * @param runSeed   the one players see and type in
 * @param map       of this layer
 * @param dealt     entrance to branch, in order; empty until the map is known
 * @param finalBoss who waits at the end of this layer; empty in a stage
 */
public record RunChoices(List<String> route, int layer, long runSeed, String map, Map<String, String> dealt, String finalBoss) {
    public RunChoices {
        route = List.copyOf(route);
        dealt = Collections.unmodifiableMap(new LinkedHashMap<>(dealt));
        if (layer < 1 || layer > route.size()) throw new IllegalArgumentException("No layer " + layer + " in " + route);
    }

    /** The first layer of a new run. */
    public static RunChoices start(List<String> route, long runSeed) {
        return at(route, 1, runSeed);
    }

    private static RunChoices at(List<String> route, int layer, long runSeed) {
        if (layer > route.size()) throw new IllegalArgumentException("No layer " + layer + " in " + route);
        Layer world = Layers.get(route.get(layer - 1));
        long seed = seed(runSeed, layer);
        return new RunChoices(route, layer, runSeed, world.map(seed), Map.of(), world.stage() ? "" : world.finalBoss(seed).id());
    }

    /** Whether the run is won at the end of this. */
    public boolean last() {
        return layer == route.size();
    }

    /** How many layers deep this is, from 1. A stage of the ending is as deep as the last layer. */
    public int depth() {
        return Math.max(1, (int) route.subList(0, layer).stream().filter(id -> !Layers.get(id).stage()).count());
    }

    /** Whether this is a layer and no other comes after it, only the ending. */
    public boolean lastLayer() {
        return !world().stage() && (last() || Layers.get(route.get(layer)).stage());
    }

    public RunChoices next() {
        return at(route, layer + 1, runSeed);
    }

    public RunChoices onMap(String other) {
        return new RunChoices(route, layer, runSeed, other, dealt, finalBoss);
    }

    public RunChoices deal(Map<String, String> branches) {
        return new RunChoices(route, layer, runSeed, map, branches, finalBoss);
    }

    public Layer world() {
        return Layers.get(route.get(layer - 1));
    }

    /** Null in a stage. */
    public @Nullable FinalBoss boss() {
        return world().stage() ? null : world().finalBoss(finalBoss);
    }

    /** What everything in this layer is drawn from. The first layer's is the run's own. */
    public long seed() {
        return seed(runSeed, layer);
    }

    private static long seed(long runSeed, int layer) {
        return layer == 1 ? runSeed : HashCommon.mix(runSeed + layer);
    }

    /** Whether this build still has all of it. */
    public boolean exists() {
        return route.stream().allMatch(id -> Layers.find(id) != null) && world().maps().contains(map) && dealt.values().stream().allMatch(Wings::exists);
    }
}
