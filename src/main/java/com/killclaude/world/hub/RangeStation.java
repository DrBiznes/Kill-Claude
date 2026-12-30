package com.killclaude.world.hub;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** Straight to the practice range's counter, in both versions of the hub. Click its Claude for his screen. */
@PlaygroundStation
public final class RangeStation extends BasicStation {
    public RangeStation() {
        super("range", "PRACTICE RANGE", District.HUB, 33, Blocks.TERRACOTTA);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("range_before", "The range", "before", player -> TrainingGround.visit(player, false)),
                StationButton.action("range_after", "The range", "after", player -> TrainingGround.visit(player, true)));
    }
}
