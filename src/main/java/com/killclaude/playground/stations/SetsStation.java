package com.killclaude.playground.stations;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.run.kits.StartingSet;
import java.util.Arrays;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** The starting sets (COMBAT §2.1). Each replaces the inventory. */
@PlaygroundStation
public final class SetsStation extends BasicStation {
    public SetsStation() {
        super("sets", "START SETS", District.WEAPONS, 30, Blocks.LIGHT_BLUE_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return Arrays.stream(StartingSet.values()).map(set -> StationButton.asPlayer(set.id(), set.displayName().getString(), "new inventory",
                "killclaude arena " + set.id())).toList();
    }
}
