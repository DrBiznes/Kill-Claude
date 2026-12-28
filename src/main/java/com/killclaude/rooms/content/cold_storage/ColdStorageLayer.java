package com.killclaude.rooms.content.cold_storage;

import com.killclaude.layout.Layer;
import java.util.List;

/**
 * Layer 3: Cold Storage (docs/layers/cold_storage/README.md).
 *
 * <p>Registered in {@link com.killclaude.layout.Layers#ALL} so {@code /killclaude run start cold_storage}
 * plays it directly with {@link FloeArena#THERMOSTAT} as its final boss. Branches are added one PR each
 * (The Rink, Thaw, The Snow Globe).
 */
public final class ColdStorageLayer {
    private ColdStorageLayer() {}

    public static final Layer LAYER = new Layer(
            "cold_storage",
            List.of(),
            (map, buildings) -> ColdStorage.build(),
            List.of(),
            List.of(FloeArena.THERMOSTAT));
}
