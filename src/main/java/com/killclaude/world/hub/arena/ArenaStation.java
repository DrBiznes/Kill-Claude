package com.killclaude.world.hub.arena;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** The hub's PvP arena. Fighting in it takes a friend; the board can be looked at alone. */
@PlaygroundStation
public final class ArenaStation extends BasicStation {
    public ArenaStation() {
        super("hub_arena", "PVP ARENA", District.HUB, 29, Blocks.COARSE_DIRT);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("ring", "The ring", "bring a friend", Arena::visit),
                StationButton.action("ring_score", "The ring", "made-up score", Arena::visitWithScore));
    }
}
