package com.killclaude.rooms.content.hub;

import com.killclaude.rooms.sculpt.Sculpt;
import java.util.List;
import net.minecraft.world.phys.AABB;

/** The trampoline yard (docs/RANCH.md §4): one trampoline, three in a row, a springboard tower. */
public final class RanchTrampoline {
    private RanchTrampoline() {}

    private static final int CX = RanchLand.CX, CZ = RanchLand.CZ, G = RanchLand.G, F = G + 1;

    /** What level 1 looks like, in a few boxes, for the hologram while nothing stands there. In level coordinates. */
    public static final List<AABB> OUTLINE = List.of();

    public static void paint(Sculpt s, RanchSites.Spot spot, int level) {}
}
