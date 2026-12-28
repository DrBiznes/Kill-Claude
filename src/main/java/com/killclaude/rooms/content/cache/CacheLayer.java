package com.killclaude.rooms.content.cache;

import com.killclaude.layout.Layer;
import com.killclaude.layout.Layer.Spot;
import com.killclaude.rooms.content.branches.finders_keepers.FindersKeepers;
import com.killclaude.rooms.content.branches.sonar.Sonar;
import com.killclaude.rooms.content.branches.wreck.Wreck;
import java.util.List;

/**
 * Layer 3, The Cache (docs/layers/cache/README.md): four branches
 * (The Pump House on tall_spot, Finders Keepers and Sonar behind the west/east hatches, The Wreck in the ship that hangs over wide_spot)
 * and HoardArena.COLLECTOR as its final boss.
 */
public final class CacheLayer {
    private CacheLayer() {}

    public static final Layer LAYER = new Layer(
            Cache.ID,
            List.of(new Spot("tall_spot", List.of(PumpHouse.ID))),
            (map, buildings) -> Cache.build(),
            List.of(PumpHouse.WING, FindersKeepers.WING, Sonar.WING, Wreck.WING),
            List.of(HoardArena.COLLECTOR));
}
