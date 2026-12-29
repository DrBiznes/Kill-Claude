package com.killclaude.world.hub;

import com.killclaude.meta.Profiles;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.world.hub.keepsakes.Examples;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** Straight to the places for what you keep (docs/HUB.md §4c). The green button at the landing leads back. */
@PlaygroundStation
public final class KeepsakesStation extends BasicStation {
    public KeepsakesStation() {
        super("keepsakes", "HUB BUILDINGS", District.HUB, 23, Blocks.WAXED_CUT_COPPER);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("kits", "Kit pavilion", "the three kits", player -> OddPlaces.visit(player, "kits", true)),
                StationButton.action("workshop", "Workshop", "the options", player -> OddPlaces.visit(player, "workshop", true)),
                StationButton.action("museum", "Museum", "who you met", player -> OddPlaces.visit(player, "museum", true)),
                StationButton.action("gallery", "Museum", "the boss gallery", player -> OddPlaces.visit(player, "museum_gallery", true)),
                StationButton.action("trophies", "Trophy house", "what you did", player -> OddPlaces.visit(player, "trophies", true)),
                StationButton.action("lighthouse", "Lighthouse", "the log", player -> OddPlaces.visit(player, "lighthouse", true)),
                StationButton.action("lighthouse_top", "Lighthouse", "the gallery", player -> OddPlaces.visit(player, "lighthouse_top", true)),
                StationButton.action("keepers", "Keepers' corner", "who you freed", player -> OddPlaces.visit(player, "keepers", true)),
                StationButton.action("before", "Workshop", "before the win", player -> OddPlaces.visit(player, "workshop", false)),
                StationButton.action("fill", "Fill them", "all of it", Examples::fill),
                StationButton.action("half", "Half full", "a few runs in", Examples::some),
                StationButton.action("clear", "Empty them", "only this copy", Profiles::clearCopy));
    }
}
