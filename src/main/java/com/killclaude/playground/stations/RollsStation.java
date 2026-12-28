package com.killclaude.playground.stations;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** One roll of a chest. The weapon shrine stands in the middle of the market. */
@PlaygroundStation
public final class RollsStation extends BasicStation {
    public RollsStation() {
        super("rolls", "CHEST ROLLS", District.PLOTS, 22, Blocks.MAGENTA_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.asPlayer("chest", "Whole chest", "random grade", "killclaude playground items chest"),
                StationButton.asPlayer("tier1", "Chest grade 1", "one of each", "killclaude arena give loot 1"),
                StationButton.asPlayer("tier2", "Chest grade 2", "one of each", "killclaude arena give loot 2"),
                StationButton.asPlayer("tier3", "Chest grade 3", "one of each", "killclaude arena give loot 3"));
    }
}
