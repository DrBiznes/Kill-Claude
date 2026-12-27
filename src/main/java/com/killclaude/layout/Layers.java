package com.killclaude.layout;

import com.killclaude.rooms.content.onboarding.Onboarding;
import com.killclaude.rooms.content.sandbox.SandboxLayer;
import java.util.List;
import java.util.stream.Stream;
import org.jetbrains.annotations.Nullable;

/** Every layer of the game, and the ones a run crosses. */
public final class Layers {
    private Layers() {}

    public static final List<Layer> ALL = List.of(Onboarding.LAYER);

    /** Lacks a monument, doors or a final boss, so nothing deals or lists it. The playground can start it by its map all the same. */
    static final List<Layer> UNFINISHED = List.of(SandboxLayer.LAYER);

    /** Where a run goes, in this order. A layer that isn't ready to be played is only in {@link #ALL}, and the playground starts it. */
    public static final List<String> ROUTE = List.of(Onboarding.LAYER.id());

    public static @Nullable Layer find(String id) {
        return known().filter(layer -> layer.id().equals(id)).findFirst().orElse(null);
    }

    public static Layer get(String id) {
        Layer layer = find(id);
        if (layer == null) throw new IllegalArgumentException("No layer " + id);
        return layer;
    }

    /** The layer a map belongs to, or null. */
    public static @Nullable Layer ofMap(String map) {
        return known().filter(layer -> layer.maps().contains(map)).findFirst().orElse(null);
    }

    /** Also those that aren't finished. */
    public static Stream<Layer> known() {
        return Stream.concat(ALL.stream(), UNFINISHED.stream());
    }

    /** The maps of all of them. */
    public static List<String> maps() {
        return ALL.stream().flatMap(layer -> layer.maps().stream()).toList();
    }
}
