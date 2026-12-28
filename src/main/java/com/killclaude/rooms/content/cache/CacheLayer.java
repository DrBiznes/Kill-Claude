package com.killclaude.rooms.content.cache;

import com.killclaude.layout.Layer;
import com.killclaude.layout.Layer.Spot;
import com.killclaude.rooms.content.branches.finders_keepers.FindersKeepers;
import java.util.List;

/**
 * Layer 3, The Cache (docs/layers/cache/README.md).
 */
public final class CacheLayer {
    private CacheLayer() {}

    public static final Layer LAYER = new Layer(
            Cache.ID,
            List.of(new Spot("tall_spot", List.of(PumpHouse.ID))),
            (map, buildings) -> Cache.build(),
            List.of(PumpHouse.WING, FindersKeepers.WING),
            List.of(HoardArena.COLLECTOR));
}
