package com.killclaude.rooms.content.parked.collector;

import com.killclaude.layout.Layers;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** The Collector, which no world has for now, alone on a bare deck ({@link CollectorCourt}). Beside the squid and the elevator it came with. */
@PlaygroundStation
public final class CollectorStation extends BasicStation {
    public CollectorStation() {
        super("collector_court", "THE COLLECTOR", District.WORLDS, 10 + 10 * Layers.ALL.size() + 5, Blocks.WAXED_CUT_COPPER);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.command("collector", "The Collector", "on a bare deck", "killclaude run court collector"),
                StationButton.command("collector_again", "Again", "the last one", "killclaude run again"));
    }
}
