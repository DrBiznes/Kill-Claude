package com.killclaude.world.hub.people;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** Straight to the people of the new hub, in both versions. The green button at its landing leads back. */
@PlaygroundStation
public final class PeopleStation extends BasicStation {
    public PeopleStation() {
        super("people", "HUB PEOPLE", District.PLOTS, 22, Blocks.TERRACOTTA);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("fire_before", "Campfire", "before", player -> People.visit(player, "campfire", false)),
                StationButton.action("fire_after", "Campfire", "after", player -> People.visit(player, "campfire", true)),
                StationButton.action("post_before", "Post office", "before", player -> People.visit(player, "post_office", false)),
                StationButton.action("post_after", "Post office", "made-up address", player -> People.visit(player, "post_office", true)),
                StationButton.action("house_before", "Claude's house", "before", player -> People.visit(player, "house", false)),
                StationButton.action("house_after", "Claude's house", "after", player -> People.visit(player, "house", true)),
                StationButton.action("oak_before", "Old Man Mythos", "before", player -> People.visit(player, "oak", false)),
                StationButton.action("oak_after", "Old Man Mythos", "after", player -> People.visit(player, "oak", true)));
    }
}
