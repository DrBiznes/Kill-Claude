package com.killclaude.playground.stations;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** The items that give a move, any number of them, and moves lent as a branch lends them. */
@PlaygroundStation
public final class MovesStation extends BasicStation {
    public MovesStation() {
        super("moves", "MOVES", District.MOVES, 10, Blocks.CYAN_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.asPlayer("wall_kick", "Wall Kick", "0 > 1 > 3", "killclaude playground moves wall_kick"),
                StationButton.asPlayer("slam", "Slam", "0 > 1 > 3", "killclaude playground moves slam"),
                StationButton.asPlayer("leap", "Leap", "0 > 1 > 3", "killclaude playground moves leap"),
                StationButton.asPlayer("air_jump", "Air jumps", "1 > 2 > 3", "killclaude playground moves air_jump"),
                StationButton.asPlayer("tail_call", "Tail Call", "0 > 1 > 3", "killclaude playground moves tail_call"),
                StationButton.asPlayer("all", "All moves", "one of each", "killclaude playground moves all"),
                StationButton.asPlayer("lend", "Lent", "as in a branch", "killclaude playground moves lend"),
                StationButton.asPlayer("none", "No moves", "back to start", "killclaude playground moves none"),
                StationButton.asPlayer("course", "Jump course", "go to its start", "killclaude playground moves course"));
    }
}
