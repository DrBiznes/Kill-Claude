package com.killclaude.rooms.content.fine_print;

import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** What grows and glows here: trees of two crossed pieces of card, bushes, clouds on sticks, and lamps with paper shades. */
final class Woods {
    private Woods() {}

    private static final Block[] GREENS = {Blocks.GREEN_TERRACOTTA, Blocks.GREEN_CONCRETE, Blocks.DARK_PRISMARINE, Blocks.LIME_TERRACOTTA};

    static void build(Site site, Sculpt s, Land land) {
        // The wood is thick round the lantern's house and in the north, thin near the castle, and never on a way.
        for (int gx = FinePrint.WEST + 6; gx < FinePrint.EAST - 6; gx += 7) for (int gz = FinePrint.NORTH + 4; gz < FinePrint.SOUTH - 4; gz += 7) {
            int x = gx + (int) (s.roll(gx, 0, gz, 91) * 5), z = gz + (int) (s.roll(gx, 0, gz, 92) * 5);
            double thick = Noise.fbm(93, x / 34.0, z / 34.0, 2) + (x < -52 && z < 18 && z > -72 ? 0.2 : 0) + (Math.abs(x) < 54 && Math.abs(z) < 60 ? -0.25 : 0);
            if (thick < 0.58 || !free(s, land, x, z)) continue;
            int y = land.top(x, z) + 1, high = 9 + (int) (s.roll(x, 0, z, 94) * 9);
            Block green = GREENS[(int) (s.roll(x, 0, z, 95) * GREENS.length)];
            if (s.roll(x, 0, z, 96) < 0.7) fir(s, x, y, z, high, green);
            else round(s, x, y, z, high, green);
        }
        // Lamps along the ways, one every sixteen blocks or so.
        for (Land.Road road : land.allRoads()) for (int i = 12; i < road.steps().size() - 8; i += 34) {
            var across = road.steps().get(i);
            var at = across.get(0);
            for (int out = 0; out < 5; out++) {
                int x = at.getX(), z = at.getZ();
                var far = across.get(across.size() - 1);
                int dx = Integer.signum(at.getX() - far.getX()), dz = Integer.signum(at.getZ() - far.getZ());
                x += dx * out;
                z += dz * out;
                if (land.toRoad(x, z) < 3.8 || land.top(x, z) == Land.NONE || land.onPlot(x, z) || Book.toInk(x, z) < 1 || !clear(s, land, x, z, 1, 5) || PaperFinds.near(x, z)) continue;
                lamp(s, x, land.top(x, z) + 1, z);
                break;
            }
        }
    }

    private static boolean free(Sculpt s, Land land, int x, int z) {
        return FinePrint.toPlot(x, z) > 4 && land.toRoad(x, z) > 6 && land.relief(x, z, 1) <= 1 && Book.toInk(x, z) > 3 && !PaperFinds.near(x, z) && !(z < -24 && z > -56 && Math.abs(x) < 46)
                && clear(s, land, x, z, 3, 18);
    }

    private static boolean clear(Sculpt s, Land land, int x, int z, int r, int high) {
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) for (int h = 2; h <= high; h++) if (!s.v.isAir(x + dx, land.top(x, z) + h, z + dz)) return false;
        return true;
    }

    /** Two flat firs pushed into each other crosswise, with a pale edge where they were cut. */
    static void fir(Sculpt s, int x, int y, int z, int high, Block green) {
        for (int h = -1; h < 3; h++) s.set(x, y + h, z, PaperBlocks.CARD.get());
        for (int h = 3; h <= high; h++) {
            // Three skirts, each narrower than the one below.
            int tier = Math.min(2, (h - 3) * 3 / (high - 2)), in = (h - 3) - tier * (high - 2) / 3;
            double wide = Math.max(0, (high - 2) * 0.42 - tier * 1.1 - in * 0.75);
            cross(s, x, y + h, z, (int) Math.round(wide), green, false);
        }
        s.set(x, y + high + 1, z, PaperBlocks.CARD_PALE.get());
    }

    static void round(Sculpt s, int x, int y, int z, int high, Block green) {
        double r = high * 0.36, mid = high - r;
        for (int h = -1; h < high; h++) if (h < mid) s.set(x, y + h, z, PaperBlocks.CARD.get());
        for (int h = (int) (mid - r); h <= high; h++) {
            double wide = Math.sqrt(Math.max(0, r * r - (h - mid) * (h - mid)));
            cross(s, x, y + h, z, (int) Math.round(wide), green, true);
        }
    }

    private static void cross(Sculpt s, int x, int y, int z, int wide, Block green, boolean rim) {
        for (int d = -wide; d <= wide; d++) {
            Block block = rim && Math.abs(d) == wide && wide > 1 ? PaperBlocks.CARD_PALE.get() : green;
            s.set(x + d, y, z, block);
            s.set(x, y, z + d, block);
        }
    }

    /** The world's lamp: a paper shade on a cane. */
    static void lamp(Sculpt s, int x, int y, int z) {
        s.set(x, y, z, PaperBlocks.CARD_PALE.get());
        s.box(x, y + 1, z, x, y + 2, z, PaperBlocks.cane(Direction.Axis.Y));
        s.set(x, y + 3, z, PaperBlocks.SHADE.get());
        s.set(x, y + 4, z, Sculpt.slab(PaperBlocks.CARD_SLAB.get(), false));
    }
}
