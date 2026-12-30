package com.killclaude.playground.stations;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** What belongs together: whole builds, and a smaller item with the Legendary that makes it (docs/COMBAT_AND_ITEMS.md §3a, §3c). */
@PlaygroundStation
public final class BuildsStation extends BasicStation {
    public BuildsStation() {
        super("builds", "BUILDS", District.LOOT, 21, Blocks.PURPLE_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.asPlayer("build_bleed", "Bleed build", "a whole one", "killclaude playground items build_bleed"),
                StationButton.asPlayer("build_crit", "Crit build", "a whole one", "killclaude playground items build_crit"),
                StationButton.asPlayer("build_chain", "Chain build", "a whole one", "killclaude playground items build_chain"),
                StationButton.asPlayer("build_speed", "Speed", "3 of each", "killclaude playground items build_speed"),
                StationButton.asPlayer("pair_missiles", "Missiles", "with Fan-Out", "killclaude playground items pair_missiles"),
                StationButton.asPlayer("pair_lightning", "Lightning", "Thought + Storm", "killclaude playground items pair_lightning"),
                StationButton.asPlayer("pair_crits", "Big crits", "+ Critical Path", "killclaude playground items pair_crits"),
                StationButton.asPlayer("pair_bands", "Both bands", "hit for 25+", "killclaude playground items pair_bands"));
    }
}
