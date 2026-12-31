package com.killclaude.rooms.content.hub;

import com.killclaude.rooms.sculpt.Sculpt;
import java.util.List;
import net.minecraft.world.phys.AABB;

/** The sparring stage (docs/RANCH.md §4): a mat, a ring with ropes, a stage with lamps and a crowd. */
public final class RanchStage {
    private RanchStage() {}

    private static final int CX = RanchLand.CX, CZ = RanchLand.CZ, G = RanchLand.G, F = G + 1;

    /** What level 1 looks like, in a few boxes, for the hologram while nothing stands there. In level coordinates. */
    public static final List<AABB> OUTLINE = List.of();

    public static void paint(Sculpt s, RanchSites.Spot spot, int level) {}
}
