package com.killclaude.rooms.content.cold_storage;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** Cold Storage's land, to walk on from the playground before a run leads there. */
@PlaygroundStation
public final class ColdStorageStation extends BasicStation {
    public ColdStorageStation() {
        super("cold_storage", "COLD STORAGE", District.PLOTS, 8, Blocks.PACKED_ICE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("in", "Walk it", "the way in", player -> ColdStorageWalk.enter(player, "in")),
                StationButton.action("lake", "Walk it", "the lake", player -> ColdStorageWalk.enter(player, "lake")),
                StationButton.action("ship", "Walk it", "the icebreaker", player -> ColdStorageWalk.enter(player, "ship")),
                StationButton.action("glacier", "Walk it", "the glacier", player -> ColdStorageWalk.enter(player, "glacier")),
                StationButton.command("thermostat", "The Thermostat", "the last boss", "killclaude run boss finale_thermostat"));
    }
}
