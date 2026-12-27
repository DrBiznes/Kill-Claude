package com.killclaude.playground.stations;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** A run that starts at the boss of one branch (docs/BOSSES.md). */
@PlaygroundStation
public final class BossStation extends BasicStation {
    public BossStation() {
        super("bosses", "BOSS FIGHTS", District.PLAZA, 30, Blocks.BLACK_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.command("stargazer", "Stargazer", "Line of Sight", "killclaude run boss line_of_sight"),
                StationButton.command("hall_monitor", "Hall Monitor", "Containment", "killclaude run boss containment"),
                StationButton.command("stationmaster", "Stationmaster", "Moving Parts", "killclaude run boss moving_parts"),
                StationButton.command("dockhand", "Dockhand", "Load Test", "killclaude run boss load_test"),
                StationButton.command("high_striker", "High Striker", "Drop Tower", "killclaude run boss drop_tower"),
                StationButton.command("gardener", "Gardener", "Greenhouse", "killclaude run boss greenhouse"),
                // The finale's fight, each time with other lessons in it.
                StationButton.command("finale_a", "The Tutorial 1", "hook, charge", "killclaude run boss finale_a"),
                StationButton.command("finale_b", "The Tutorial 2", "coupling, crate", "killclaude run boss finale_b"),
                StationButton.command("finale_c", "The Tutorial 3", "fall, water", "killclaude run boss finale_c"));
    }
}
