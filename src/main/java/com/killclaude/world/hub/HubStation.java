package com.killclaude.world.hub;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.rooms.content.hub.HubLayout;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** Claude's house in both its states. The green block by its arrival leads back here. */
@PlaygroundStation
public final class HubStation extends BasicStation {
    public HubStation() {
        super("hub", "THE HUB", District.PLOTS, 15, Blocks.TERRACOTTA);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("before", "Before", "renovated", player -> Hub.visit(player, HubLayout.OLD, false)),
                StationButton.action("win", "The first win", "then after", Hub::showWin),
                StationButton.action("after", "After", "Claude is saved", player -> Hub.visit(player, HubLayout.OLD, true)),
                StationButton.action("land_before", "New land", "before", player -> LandWalk.enter(player, false)),
                StationButton.action("land_after", "New land", "after", player -> LandWalk.enter(player, true)));
    }
}
