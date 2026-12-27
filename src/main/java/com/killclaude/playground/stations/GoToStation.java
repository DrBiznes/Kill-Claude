package com.killclaude.playground.stations;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.level.block.Blocks;

/** A way to every other part of the playground. */
@PlaygroundStation
public final class GoToStation extends BasicStation {
    public GoToStation() {
        super("go_to", "GO TO", District.PLAZA, 20, Blocks.LIGHT_GRAY_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return Arrays.stream(District.values()).filter(d -> d != District.PLAZA)
                .map(d -> StationButton.action(d.name().toLowerCase(Locale.ROOT), d.title, "", player -> PlaygroundBuilder.put(player, d.arrive, d.yaw))).toList();
    }
}
