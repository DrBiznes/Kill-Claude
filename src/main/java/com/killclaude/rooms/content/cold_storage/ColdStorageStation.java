package com.killclaude.rooms.content.cold_storage;

import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.stations.WorldStation;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** One of layer 3's two worlds. */
@PlaygroundStation
public final class ColdStorageStation extends WorldStation {
    public ColdStorageStation() {
        super(ColdStorageLayer.LAYER, 30, Blocks.PACKED_ICE);
    }

    /** On foot, with nothing alive in it. */
    @Override
    protected List<StationButton> more() {
        return List.of(
                StationButton.action("in", "Walk it", "the way in", player -> ColdStorageWalk.enter(player, "in")),
                StationButton.action("lake", "Walk it", "the lake", player -> ColdStorageWalk.enter(player, "lake")),
                StationButton.action("ship", "Walk it", "the icebreaker", player -> ColdStorageWalk.enter(player, "ship")),
                StationButton.action("glacier", "Walk it", "the glacier", player -> ColdStorageWalk.enter(player, "glacier")),
                place("curling", "Curling", "on the lake"),
                place("sled", "The sled run", "up the glacier"));
    }
}
