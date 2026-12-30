package com.killclaude.rooms.content.fine_print;

import com.killclaude.layout.Layer;
import com.killclaude.rooms.content.fine_print.built.magic_lantern.MagicLantern;
import com.killclaude.rooms.content.fine_print.hidden.page_turner.PageTurner;
import com.killclaude.rooms.content.fine_print.built.paper_dragon.PaperDragon;
import java.util.List;

/**
 * Layer 3, The Fine Print (docs/layers/fine_print/README.md): The Paper Dragon and The Magic Lantern stand on the land, each with a way in of
 * its own, The Page Turner is behind a door, and The Ghostwriter waits in the court of the castle.
 */
public final class FinePrintLayer {
    private FinePrintLayer() {}

    public static final Layer LAYER = new Layer(
            FinePrint.ID,
            List.of(),
            (map, buildings) -> FinePrint.build(),
            List.of(PaperDragon.WING, MagicLantern.WING, PageTurner.WING),
            List.of(LastPage.GHOSTWRITER));
}
