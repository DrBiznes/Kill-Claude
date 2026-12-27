package com.killclaude.playground.stations;

import com.google.common.collect.Iterables;
import com.killclaude.layout.Wings;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.world.level.block.Blocks;

/** A run that starts at the boss of one branch (docs/BOSSES.md). */
@PlaygroundStation
public final class BossStation extends BasicStation {
    public BossStation() {
        super("bosses", "BOSS FIGHTS", District.PLAZA, 30, Blocks.BLACK_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        List<StationButton> out = new ArrayList<>();
        for (Wings.Wing wing : Iterables.concat(Wings.all(), Wings.unfinished())) {
            out.add(StationButton.command(wing.boss().getPath(), words(wing.boss().getPath()), words(wing.id()), "killclaude run boss " + wing.id()));
        }
        // Its flowers teach the fight, so it is worth playing from the start.
        out.add(StationButton.command("greenhouse_whole", "The Greenhouse", "from its door", "killclaude run branch greenhouse"));
        out.add(StationButton.command("hourglass_whole", "The Hourglass", "from its door", "killclaude run branch hourglass"));
        // The finale's fight, each time with other lessons in it.
        out.add(StationButton.command("finale_a", "The Tutorial 1", "light, sign", "killclaude run boss finale_a"));
        out.add(StationButton.command("finale_b", "The Tutorial 2", "rails, crate", "killclaude run boss finale_b"));
        out.add(StationButton.command("finale_c", "The Tutorial 3", "plate, wheel", "killclaude run boss finale_c"));
        out.add(StationButton.command("finale_king", "King of the Castle", "The Sandbox's last", "killclaude run boss finale_king"));
        return out;
    }

    private static String words(String id) {
        return Arrays.stream(id.split("_")).map(w -> w.equals("of") ? w : Character.toUpperCase(w.charAt(0)) + w.substring(1)).collect(Collectors.joining(" "));
    }
}
