package com.killclaude.playground.stations;

import com.killclaude.layout.FinalBoss;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layers;
import com.killclaude.layout.Wings;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.rooms.content.onboarding.Onboarding;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.world.level.block.Blocks;

/** A run that starts at a boss, for every boss of the game (docs/BOSSES.md). Fills itself from the layers. */
@PlaygroundStation
public final class BossStation extends BasicStation {
    public BossStation() {
        super("bosses", "BOSS FIGHTS", District.WORLDS, 5, Blocks.BLACK_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        List<StationButton> out = new ArrayList<>();
        out.add(StationButton.command("again", "Again", "the last one", "killclaude run again"));
        for (Layer layer : Layers.ALL) {
            for (Wings.Wing wing : layer.branches()) {
                if (wing.boss() != null) out.add(StationButton.command(wing.boss().getPath(), BranchBoards.boss(wing.boss()), layer.title().getString(), "killclaude run boss " + wing.id()));
            }
            if (layer != Onboarding.LAYER) for (FinalBoss boss : layer.finals()) out.add(WorldStation.lastBoss(boss));
        }
        // The Tutorial, each time with other helpers.
        out.add(StationButton.command("finale_a", "The Tutorial 1", "light, sign", "killclaude run boss finale_a"));
        out.add(StationButton.command("finale_b", "The Tutorial 2", "rails, crate", "killclaude run boss finale_b"));
        out.add(StationButton.command("finale_c", "The Tutorial 3", "plate, wheel", "killclaude run boss finale_c"));
        out.add(StationButton.command("finale_d", "The Tutorial 4", "kegs, sign", "killclaude run boss finale_d"));
        // Two worlds may share one while either has none of its own yet.
        Set<String> had = new HashSet<>();
        out.removeIf(button -> !had.add(button.id()));
        return out;
    }
}
