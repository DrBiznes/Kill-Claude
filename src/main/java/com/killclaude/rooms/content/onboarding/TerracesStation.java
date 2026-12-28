package com.killclaude.rooms.content.onboarding;

import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.stations.WorldStation;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** Layer 1. */
@PlaygroundStation
public final class TerracesStation extends WorldStation {
    public TerracesStation() {
        super(Onboarding.LAYER, 10, Blocks.GRASS_BLOCK);
    }

    @Override
    protected List<StationButton> more() {
        return List.of(StationButton.command("wool", "Wool show", "take 1, place 3", "killclaude run trial wool terraces"),
                StationButton.command("lift", "The chairlift", "at its foot", "killclaude run trial lift terraces"));
    }
}
