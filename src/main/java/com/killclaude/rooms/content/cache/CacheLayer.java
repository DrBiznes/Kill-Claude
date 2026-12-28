package com.killclaude.rooms.content.cache;

import com.killclaude.layout.Layer;
import com.killclaude.layout.Layer.Spot;
import com.killclaude.rooms.content.branches.finders_keepers.FindersKeepers;
import com.killclaude.rooms.content.branches.sonar.Sonar;
import java.util.List;

/**
 * Layer 3, The Cache (docs/layers/cache/README.md): three branches for 0.1.0
 * (The Pump House on tall_spot, Finders Keepers and Sonar behind the west/east hatches)
 * and HoardArena.COLLECTOR as its final boss.
 */
public final class CacheLayer {
    private CacheLayer() {}

    public static final Layer LAYER = new Layer(
            Cache.ID,
            List.of(new Spot("tall_spot", List.of(PumpHouse.ID))),
            (map, buildings) -> Cache.build(),
            List.of(PumpHouse.WING, FindersKeepers.WING, Sonar.WING),
            List.of(HoardArena.COLLECTOR));
}
