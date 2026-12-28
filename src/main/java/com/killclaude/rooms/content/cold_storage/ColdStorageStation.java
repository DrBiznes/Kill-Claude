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
                StationButton.command("run", "Play it", "a whole run", "killclaude run start cold_storage"),
                StationButton.command("finale", "The Thermostat", "ring the bell", "killclaude run trial finale cold_storage"),
                StationButton.action("in", "Walk it", "the way in", player -> ColdStorageWalk.enter(player, "in")),
                StationButton.action("lake", "Walk it", "the lake", player -> ColdStorageWalk.enter(player, "lake")),
                StationButton.action("ship", "Walk it", "the icebreaker", player -> ColdStorageWalk.enter(player, "ship")),
                StationButton.action("glacier", "Walk it", "the glacier", player -> ColdStorageWalk.enter(player, "glacier")),
                StationButton.command("loot", "Play it", "with 400 Tokens", "killclaude run trial loot cold_storage"),
                StationButton.command("shop", "Play it", "in the hut", "killclaude run trial shop cold_storage"));
    }
}
