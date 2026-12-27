package com.killclaude.playground.stations;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.run.MapFeed;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** The minimap's two views (HUD_AND_UI §3). In a run the level chooses; go into a stamped room to compare them here. */
@PlaygroundStation
public final class MapStation extends BasicStation {
    public MapStation() {
        super("map", "MINIMAP", District.ROOMS, 40, Blocks.GREEN_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.toggle("view", "View", () -> MapFeed.extraInside ? "inside" : "from the sky", player -> MapFeed.extraInside = !MapFeed.extraInside),
                StationButton.action("forget", "Forget", "as a new run does", player -> MapFeed.forget()));
    }
}
