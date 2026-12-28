package com.killclaude.credits;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** The credits without winning first. */
@PlaygroundStation
public final class CreditsStation extends BasicStation {
    public CreditsStation() {
        super("credits", "CREDITS", District.ENDING, 25, Blocks.TERRACOTTA);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("won", "Roll them", "as after a win", player -> Credits.roll(player, true)),
                StationButton.action("before", "Before a win", "no spoilers", player -> Credits.roll(player, false)));
    }
}
