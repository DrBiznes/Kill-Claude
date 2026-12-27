package com.killclaude.world.hub;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** Straight to the places for what you keep (docs/HUB.md §4c). The green button at the landing leads back. */
@PlaygroundStation
public final class KeepsakesStation extends BasicStation {
    public KeepsakesStation() {
        super("keepsakes", "HUB BUILDINGS", District.PLOTS, 24, Blocks.WAXED_CUT_COPPER);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("workshop", "Workshop", "the options", player -> OddPlaces.visit(player, "workshop", true)),
                StationButton.action("museum", "Museum", "still covered", player -> OddPlaces.visit(player, "museum", true)),
                StationButton.action("trophies", "Trophy house", "still empty", player -> OddPlaces.visit(player, "trophies", true)),
                StationButton.action("lighthouse", "Lighthouse", "", player -> OddPlaces.visit(player, "lighthouse", true)),
                StationButton.action("lighthouse_top", "Lighthouse", "the gallery", player -> OddPlaces.visit(player, "lighthouse_top", true)),
                StationButton.action("keepers", "Keepers' corner", "nobody home yet", player -> OddPlaces.visit(player, "keepers", true)),
                StationButton.action("before", "Workshop", "before the win", player -> OddPlaces.visit(player, "workshop", false)));
    }
}
