package com.killclaude.playground.stations;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** The game itself (docs/FIRST_PLAYABLE.md). */
@PlaygroundStation
public final class RunStation extends BasicStation {
    public RunStation() {
        super("run", "PLAY A RUN", District.PLAZA, 10, Blocks.WHITE_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.command("start", "Start", "a whole run", "killclaude run start"),
                StationButton.command("continue", "Go on", "the run you left", "killclaude run continue"),
                StationButton.command("terraces", "The Terraces", "the new map", "killclaude run start terraces"),
                StationButton.command("plateau", "The Plateau", "old map", "killclaude run start plateau"),
                StationButton.command("campus", "The Campus", "old map", "killclaude run start campus"),
                StationButton.command("again", "Again", "same seed", "killclaude run again"),
                StationButton.command("wool", "Wool show", "take 1, place 3", "killclaude run trial wool terraces"),
                StationButton.command("loot", "Loot run", "200 Tokens", "killclaude run trial loot terraces"),
                StationButton.command("finale", "Finale run", "ring the bell", "killclaude run trial finale terraces"));
    }
}
