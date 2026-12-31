package com.killclaude.rooms.content.hub;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.world.level.block.Blocks;

/**
 * The ground and water of the port (docs/HUB.md §2e): level ground for the gatehouse and the arrival square, a deep basin for
 * the boats, and the stone cores of the two breakwaters that curve round the bay. What stands on them is built elsewhere.
 */
final class HarbourLand {
    private HarbourLand() {}

    private static final int G = Homestead.LANDING;
    /** The gatehouse: from -HOUSE_HALF to HOUSE_HALF, HOUSE_NORTH to HOUSE_SOUTH. The square is south of it, up to the quay at 90. */
    static final int HOUSE_HALF = 24, HOUSE_NORTH = 66, HOUSE_SOUTH = 78, QUAY_EDGE = 93;
    /** The top block of the harbour's floor. */
    static final int BED = Homestead.SEA - 5;

    /** The middle of the west breakwater, from the shore to its tip, as x and z; the east one is its mirror image. */
    static final double[][] ARM = {{-37, 89}, {-39, 104}, {-35, 118}, {-27, 127}, {-16, 132}};
    /** From the middle of a breakwater to the edge of its flat top, and the radius of the flat pad at its tip. */
    static final double WALK = 2.6, PAD = 4.6;

    /** Level ground: after the roads and plots, before the water. */
    static void level(Land land) {
        land.flat(-28, 64, 28, QUAY_EDGE, G, 15);
        // The gatehouse's back door yard, up to the west road, and Claudius's patch west of its end.
        land.flat(-30, 60, 30, 66, G, 5);
        land.flat(-38, 74, -28, 86, G, 4);
        // A promenade to each breakwater's root.
        land.flat(-39, 85, 39, QUAY_EDGE, G, 5);
    }

    /** Deep water in front of the quay, after the sea. */
    static void basin(Land land) {
        land.basin((x, z) -> {
            int ax = Math.abs(x);
            return ax <= 33 && z > QUAY_EDGE + Math.max(0, ax - 26) * 0.6 && z <= 134;
        }, Homestead.SEA, BED);
    }

    /** How far outside a breakwater's flat top a column is, zero and less on it. */
    static double outside(int x, int z) {
        double px = -Math.abs(x), out = 1e9;
        for (int i = 0; i + 1 < ARM.length; i++) {
            double[] a = ARM[i], b = ARM[i + 1];
            double dx = b[0] - a[0], dz = b[1] - a[1], t = Math.max(0, Math.min(1, ((px - a[0]) * dx + (z - a[1]) * dz) / (dx * dx + dz * dz)));
            out = Math.min(out, Math.hypot(px - a[0] - dx * t, z - a[1] - dz * t) - WALK);
        }
        double[] tip = ARM[ARM.length - 1];
        return Math.min(out, Math.hypot(px - tip[0], z - tip[1]) - PAD);
    }

    /** The gatehouse and the square before it: no tube post stands there. */
    static boolean built(int x, int z) {
        return Math.abs(x) <= HOUSE_HALF + 2 && z >= HOUSE_NORTH - 2 && z <= QUAY_EDGE;
    }

    /** Ground that stays free of trees, boulders and lamps: the buildings, the square and the view up to the gate. */
    static boolean keepClear(int x, int z) {
        int ax = Math.abs(x);
        return ax <= HOUSE_HALF + 8 && z >= HOUSE_NORTH - 8 && z <= QUAY_EDGE || ax <= 40 && z >= 83 && z <= QUAY_EDGE || ax <= 12 && z >= -90 && z < HOUSE_NORTH;
    }

    /** The stone of the breakwaters: flat on top at the landing's height, rough and steep down to the sea floor. */
    static void build(Site site, Land land) {
        Sculpt s = site.sculpt;
        Mix rock = Mix.patches(Blocks.STONE, 4, Blocks.ANDESITE, 2, Blocks.COBBLESTONE, 2, Blocks.MOSSY_COBBLESTONE, 1, Blocks.TUFF, 1);
        for (int x = -56; x <= 56; x++) {
            for (int z = 80; z <= 150; z++) {
                double out = outside(x, z);
                if (out > 12) continue;
                int top = land.top(x, z);
                if (top == Land.NONE) continue;
                double rough = (Noise.at(s.seed + 2401, x / 3.0, 0, z / 3.0) - 0.5) * 2;
                // Down to the water a block a block, then steep, so that the boats inside have room.
                double h = out <= 0 ? G : out <= 1.5 ? G - out + rough * 0.5 : G - 1.5 - (out - 1.5) * 2.2 + rough * 1.5;
                int y = Math.min(G, (int) Math.round(h));
                if (out <= 0 && top <= G) {
                    s.set(x, G, z, rock);
                    s.clear(x, G + 1, z, x, G + 4, z);
                }
                for (int up = top + 1; up <= y; up++) s.set(x, up, z, rock);
                if (y > top && top >= BED - 8) s.set(x, top, z, rock);
            }
        }
        site.camera("harbour_top", 0, 185, 108, 0, 114, 100).camera("harbour_air", 52, 146, 168, -6, 112, 100).camera("harbour_sea", 0, 124, 168, 0, 116, 90)
                .camera("harbour_quay", 0.5, 122, 80, 0.5, 112, 124).camera("harbour_west", -56, 128, 128, -10, 112, 104).camera("harbour_house", 0.5, 134, 112, 0, 116, 66)
                .camera("harbour_road", 0.5, 126, 40, 0.5, 116, 90).camera("harbour_roads", 0, 190, 70, 0, 114, 66);
    }
}
