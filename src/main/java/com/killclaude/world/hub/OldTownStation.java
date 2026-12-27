package com.killclaude.world.hub;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** Straight to the Old Town and the hub's small finds. The green button at the landing leads back. */
@PlaygroundStation
public final class OldTownStation extends BasicStation {
    public OldTownStation() {
        super("old_town", "OLD TOWN", District.PLOTS, 23, Blocks.COBBLESTONE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("before", "Old Town", "before", player -> OddPlaces.visit(player, "old_town", false)),
                StationButton.action("after", "Old Town", "after", player -> OddPlaces.visit(player, "old_town", true)),
                StationButton.action("shed", "The shed", "15 rooms", player -> OddPlaces.visit(player, "shed", true)),
                StationButton.action("bridge", "Red bridge", "", player -> OddPlaces.visit(player, "red_bridge", true)),
                StationButton.action("stall", "Tungsten cubes", "at a loss", player -> OddPlaces.visit(player, "stall", true)),
                StationButton.action("lost", "The lost Claude", "in the mine", player -> OddPlaces.visit(player, "lost", true)),
                StationButton.action("jetty", "The jetty", "mountain lake", player -> OddPlaces.visit(player, "jetty", true)));
    }
}
