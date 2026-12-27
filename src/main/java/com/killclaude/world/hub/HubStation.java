package com.killclaude.world.hub;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** Claude's house in both its states. The green block by its arrival leads back here. */
@PlaygroundStation
public final class HubStation extends BasicStation {
    public HubStation() {
        super("hub", "THE HUB", District.PLAZA, 15, Blocks.TERRACOTTA);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("before", "Before", "renovated", player -> Hub.visit(player, false)),
                StationButton.action("win", "The first win", "before, then after", Hub::showWin),
                StationButton.action("after", "After", "Claude is saved", player -> Hub.visit(player, true)));
    }
}
