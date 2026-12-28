package com.killclaude.rooms.content.cache;

import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.stations.WorldStation;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** One of layer 3's two worlds. */
@PlaygroundStation
public final class CacheStation extends WorldStation {
    public CacheStation() {
        super(CacheLayer.LAYER, Blocks.DARK_PRISMARINE);
    }

    /** On foot, with nothing alive in it, and a run that begins at the first torpedo tube. */
    @Override
    protected List<StationButton> more() {
        return List.of(
                StationButton.action("in", "Walk it", "the entry ledge", player -> CacheWalk.enter(player, "in")),
                StationButton.action("lagoon", "Walk it", "the lagoon", player -> CacheWalk.enter(player, "lagoon")),
                StationButton.action("shelf", "Walk it", "the high shelf", player -> CacheWalk.enter(player, "shelf")),
                StationButton.action("whale", "Walk it", "the iron whale", player -> CacheWalk.enter(player, "whale")),
                StationButton.action("deep", "Walk it", "the lost city", player -> CacheWalk.enter(player, "deep")),
                StationButton.action("grotto", "Walk it", "the grotto", player -> CacheWalk.enter(player, "grotto")),
                place("tube", "Torpedo tubes", "a run beside one"));
    }
}
