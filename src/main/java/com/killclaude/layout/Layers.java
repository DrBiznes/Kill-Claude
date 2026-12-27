package com.killclaude.layout;

import com.killclaude.rooms.content.onboarding.Onboarding;
import com.killclaude.rooms.content.sandbox.SandboxDraft;
import java.util.List;
import java.util.stream.Stream;
import org.jetbrains.annotations.Nullable;

/** Every layer of the game, and the ones a run crosses. */
public final class Layers {
    private Layers() {}

    public static final List<Layer> ALL = List.of(Onboarding.LAYER);

    /** Where a run goes, in this order. A layer that isn't ready to be played is only in {@link #ALL}, and the playground starts it. */
    public static final List<String> ROUTE = List.of(Onboarding.LAYER.id());

    /**
     * Not whole yet, and lent what they lack by another layer, so that their main area can be tried in a run from the playground. Nothing
     * that goes through the layers sees them. One moves to {@link #ALL} when it has its own branches, monument and final boss.
     */
    public static final List<Layer> DRAFTS = List.of(SandboxDraft.LAYER);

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

    private static Stream<Layer> known() {
        return Stream.concat(ALL.stream(), DRAFTS.stream());
    }

    /** The maps of all of them. */
    public static List<String> maps() {
        return ALL.stream().flatMap(layer -> layer.maps().stream()).toList();
    }
}
