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
                StationButton.asPlayer("pair_bands", "Both bands", "hit for 25+", "killclaude playground items pair_bands"),
                StationButton.asPlayer("new_shock", "NEW Shock", "Static Charge", "killclaude playground items new_shock"),
                StationButton.asPlayer("new_frost", "NEW Frost", "Freeze Frame", "killclaude playground items new_frost"),
                StationButton.asPlayer("new_blasts", "NEW Blasts", "Overheat, Payload", "killclaude playground items new_blasts"),
                StationButton.asPlayer("new_sky", "NEW Sky", "Jump Table", "killclaude playground items new_sky"),
                StationButton.asPlayer("new_bolts", "NEW Bolts", "Callback", "killclaude playground items new_bolts"),
                StationButton.asPlayer("new_healing", "NEW Healing", "and low health", "killclaude playground items new_healing"),
                StationButton.asPlayer("new2_guns", "NEW2 Guns", "Last Token, Flush", "killclaude playground items new2_guns"),
                StationButton.asPlayer("new2_wands", "NEW2 Wands", "Recursion", "killclaude playground items new2_wands"),
                StationButton.asPlayer("new2_melee", "NEW2 Melee", "Follow-Through", "killclaude playground items new2_melee"),
                StationButton.asPlayer("new2_frost", "NEW2 Frost", "Deep Freeze", "killclaude playground items new2_frost"),
                StationButton.asPlayer("new2_storm", "NEW2 Storm", "Power Surge", "killclaude playground items new2_storm"),
                StationButton.asPlayer("new2_sky", "NEW2 Sky", "Terminal Velocity", "killclaude playground items new2_sky"));
    }
}
