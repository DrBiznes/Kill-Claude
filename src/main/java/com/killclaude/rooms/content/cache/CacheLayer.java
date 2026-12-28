package com.killclaude.rooms.content.cache;

import com.killclaude.layout.Layer;
import com.killclaude.rooms.content.branches.finders_keepers.FindersKeepers;
import java.util.List;

/**
 * Layer 3, The Cache (docs/layers/cache/README.md).
 *
 * <p>Starts with Finders Keepers and HoardArena.COLLECTOR; Pump House and Sonar join in Steps 4b/4c.
 */
public final class CacheLayer {
    private CacheLayer() {}

    public static final Layer LAYER = new Layer(
            Cache.ID,
            List.of(),
            (map, buildings) -> Cache.build(),
            List.of(FindersKeepers.WING),
            List.of(HoardArena.COLLECTOR));
}
