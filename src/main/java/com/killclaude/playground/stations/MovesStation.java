package com.killclaude.playground.stations;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** Movement upgrades, which a run's big chest gives. */
@PlaygroundStation
public final class MovesStation extends BasicStation {
    public MovesStation() {
        super("moves", "MOVES", District.MOVES, 10, Blocks.CYAN_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.asPlayer("wall_kick", "Wall Kick", "on / off", "killclaude playground moves wall_kick"),
                StationButton.asPlayer("slam", "Slam", "on / off", "killclaude playground moves slam"),
                StationButton.asPlayer("leap", "Leap", "on / off", "killclaude playground moves leap"),
                StationButton.asPlayer("air_jump", "Air jumps", "1 > 2 > 3", "killclaude playground moves air_jump"),
                StationButton.asPlayer("tail_call", "Tail Call", "0 > 1 > 3", "killclaude playground moves tail_call"),
                StationButton.asPlayer("all", "All moves", "kick slam leap", "killclaude playground moves all"),
                StationButton.asPlayer("none", "No moves", "back to start", "killclaude playground moves none"),
                StationButton.asPlayer("course", "Jump course", "go to its start", "killclaude playground moves course"));
    }
}
