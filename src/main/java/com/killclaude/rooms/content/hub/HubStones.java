package com.killclaude.rooms.content.hub;

import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;

/** The stones (docs/HUB.md §2f): where the modifiers of a run will be. Only the hollow so far. */
public final class HubStones {
    private HubStones() {}

    private static final Plot PLOT = Homestead.plot("stones");

    static void build(Site site, boolean before) {
        Lodge.lawn(site.sculpt, PLOT);
        site.arrival("stones", PLOT.x() + 0.5, PLOT.y() + 1, PLOT.z() + 9.5, 180);
        site.camera("stones_out", PLOT.x() + 13, PLOT.y() + 10, PLOT.z() + 20, PLOT.x(), PLOT.y() + 3, PLOT.z());
    }
}
