package com.killclaude.rooms.content.fine_print;

import com.killclaude.layout.Layer;
import com.killclaude.rooms.content.branches.finders_keepers.FindersKeepers;
import com.killclaude.rooms.content.branches.magic_lantern.MagicLantern;
import com.killclaude.rooms.content.branches.paper_dragon.PaperDragon;
import com.killclaude.rooms.content.cache.HoardArena;
import java.util.List;

/**
 * Layer 3, The Fine Print (docs/layers/fine_print/README.md): The Paper Dragon and The Magic Lantern stand on the land, each with a way in of
 * its own. Iits own final boss is The Ghostwriter, and its third branch The Page Turner. Until they are built The Collector and Finders Keepers stand in,
 * and no run goes here by itself.
 */
public final class FinePrintLayer {
    private FinePrintLayer() {}

    public static final Layer LAYER = new Layer(
            FinePrint.ID,
            List.of(),
            (map, buildings) -> FinePrint.build(),
            List.of(PaperDragon.WING, MagicLantern.WING, FindersKeepers.WING),
            List.of(HoardArena.COLLECTOR));
}
