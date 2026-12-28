package com.killclaude.rooms.content.fine_print;

import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.stations.WorldStation;
import java.util.List;

/** One of layer 3's worlds, while no run goes there by itself: play it, or start at one of its places. */
@PlaygroundStation
public final class FinePrintWorldStation extends WorldStation {
    public FinePrintWorldStation() {
        super(FinePrintLayer.LAYER, PaperBlocks.PRINT.get());
    }

    @Override
    protected List<StationButton> more() {
        return List.of(place("court", "The castle", "a run in its court"), place("hollow", "The Hollow", "a run at its bottom"), place("sheets", "The loose sheets", "a run on the highest"));
    }
}
