package com.killclaude.playground.stations;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** One roll of a chest. The Reroll Shrine stands in the middle of the market. */
@PlaygroundStation
public final class RollsStation extends BasicStation {
    public RollsStation() {
        super("rolls", "CHEST ROLLS", District.LOOT, 20, Blocks.MAGENTA_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.asPlayer("chest", "Whole chest", "random tier", "killclaude playground items chest"),
                StationButton.asPlayer("tier1", "Weapon, tier 1", "one roll", "killclaude arena give loot 1"),
                StationButton.asPlayer("tier2", "Weapon, tier 2", "one roll", "killclaude arena give loot 2"),
                StationButton.asPlayer("tier3", "Weapon, tier 3", "one roll", "killclaude arena give loot 3"));
    }
}
