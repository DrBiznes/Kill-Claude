package com.killclaude.rooms.content.hub;

import com.killclaude.rooms.sculpt.Sculpt;
import java.util.List;
import net.minecraft.world.phys.AABB;

/** The swimming pool (docs/RANCH.md §4): a paddling tub, a pool with a slide, a diving tower. */
public final class RanchPool {
    private RanchPool() {}

    private static final int CX = RanchLand.CX, CZ = RanchLand.CZ, G = RanchLand.G, F = G + 1;

    /** What level 1 looks like, in a few boxes, for the hologram while nothing stands there. In level coordinates. */
    public static final List<AABB> OUTLINE = List.of();

    public static void paint(Sculpt s, RanchSites.Spot spot, int level) {}
}
