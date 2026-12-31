package com.killclaude.rooms.content.hub;

import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Land.Lobe;

/**
 * The land round the ranch (docs/SUBAGENTS.md §6b): a knoll for the house, a rise for the windmill, level ground behind the
 * barn, a pond with a creek that falls to the strait, and low hills behind it all. Offsets are from the middle of the meadow.
 */
final class RanchLand {
    private RanchLand() {}

    static final int CX = 103, CZ = 36, G = Homestead.MEADOW;
    /** The ground block of the knoll the house stands on, and of the windmill's rise. */
    static final int KNOLL = G + 5, MILL = G + 4;

    /** Before roads and plots, which cut into them. */
    static void hills(Land land) {
        land.terrace(KNOLL, 0.55, 1.5, new Lobe(CX + 22, CZ - 36, CX + 30, CZ - 35, 10));
        land.terrace(MILL, 0.8, 1, Lobe.of(CX + 37, CZ + 31, 6));
        land.terrace(G + 6, 0.5, 4, new Lobe(CX + 60, CZ - 18, CX + 58, CZ + 14, 6));
        land.terrace(G + 10, 0.55, 4, Lobe.of(CX + 46, CZ - 55, 8), Lobe.of(CX + 57, CZ - 40, 6));
    }

    /** After the plots. */
    static void ground(Land land) {
        // Behind and beside the meadow: the barn, the silo, the field and the paddock.
        land.plot(CX + 27, CZ - 1, 15, G, 4);
        land.plot(CX + 27, CZ + 19, 10, G, 4);
        land.plot(CX + 43, CZ + 4, 10, G, 4);
        land.plot(CX + 25, CZ - 36, 12, KNOLL, 7);
        land.plot(CX + 37, CZ + 31, 7, MILL, 5);
        // The pond, and the creek out of it, over the edge and down to the strait.
        land.lake(CX + 11, CZ + 36, 6.5, 1.5, G - 1, 3, 3);
        land.stream(2, new double[][] {{CX + 14, CZ + 40, G - 1, 1.8}, {CX + 18, CZ + 45, G - 4, 1.6}, {CX + 21, CZ + 49, SEA_LEVEL + 3, 2}, {CX + 22, CZ + 54, SEA_LEVEL, 3}});
    }

    private static final int SEA_LEVEL = Homestead.SEA;

    /** Where no tree sprouts by itself: the ranch plants its own. */
    static boolean cleared(int x, int z) {
        int dx = x - CX, dz = z - CZ;
        return dx > -30 && dx < 52 && dz > -50 && dz < 46 || dx >= 52 && dx < 66 && dz > -24 && dz < 20;
    }
}
