package com.killclaude.setup;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** The first-time setup without a new game folder. What it sets is really set. */
@PlaygroundStation
public final class SetupStation extends BasicStation {
    public SetupStation() {
        super("setup", "FIRST START", District.PLAZA, 50, Blocks.WHITE_TERRACOTTA);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("all", "From the start", "all pages", player -> FirstSetup.show(player, 0)),
                StationButton.action("screen", "Screen size", "page 2", player -> FirstSetup.show(player, 1)),
                StationButton.action("comfort", "Comfort", "page 3", player -> FirstSetup.show(player, 2)),
                StationButton.action("voice", "Voice chat", "page 4", player -> FirstSetup.show(player, 3)));
    }
}
