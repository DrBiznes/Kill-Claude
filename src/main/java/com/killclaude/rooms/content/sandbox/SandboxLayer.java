package com.killclaude.rooms.content.sandbox;

import com.killclaude.KcIds;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layer.Spot;
import com.killclaude.layout.Wings;
import com.killclaude.layout.Wings.Wing;
import com.killclaude.rooms.content.onboarding.Onboarding;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.world.level.block.Blocks;

/**
 * Layer 2, The Sandbox, as far as it goes (docs/layers/sandbox/README.md): its two landmark spots and
 * its hidden branches. The monument and a final boss of its own are missing, so it borrows The Terraces' boss and only the playground starts it.
 */
public final class SandboxLayer {
    private SandboxLayer() {}

    public static final Layer LAYER = new Layer("sandbox",
            List.of(new Spot("tall_spot", List.of(Hourglass.ID)), new Spot("wide_spot", List.of(ToyBoat.ID))),
            (map, buildings) -> Sandbox.build(),
            branches(
                    new Wing(Hourglass.ID, null, KcIds.id("egg_timer"), Blocks.WHITE_WOOL, 0xF4EAD2,
                            "An hourglass as tall as a tower. You fight on sand that runs out under you; wheels fill it and lift you again. Boss: the Egg Timer, stuck in the neck when it stands on the ring as the sand goes."),
                    new Wing(ToyBoat.ID, null, KcIds.id("skipper"), Blocks.BLUE_WOOL, 0x4F7FE0,
                            "A toy boat as big as a ship. Its decks tip to the heavier side; barrels, enemies and players slide, and whoever goes overboard is out or put back. Boss: the Skipper, open when it slides into the mast.")),
            Onboarding.LAYER.finals());

    /** The Toy Chest isn't finished, so no run is dealt it (docs/layers/sandbox/NOON_AND_TOYS.md §3). */
    private static List<Wing> branches(Wing... buildings) {
        return Stream.concat(Stream.of(buildings), Wings.hidden().stream().filter(wing -> !wing.id().equals("toy_chest"))).toList();
    }
}
