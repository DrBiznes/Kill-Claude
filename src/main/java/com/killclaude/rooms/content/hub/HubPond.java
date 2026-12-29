package com.killclaude.rooms.content.hub;

import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

/**
 * A small pond on the plot the kit pavilion stood on (docs/HUB.md §2b). It only keeps the place: whatever needs a plot next is built
 * here instead, and this class goes. Nothing else knows it, so taking it out is its line in {@code Homestead} and this file.
 */
public final class HubPond {
    private HubPond() {}

    private static final Plot PLOT = Homestead.plot("storage");
    private static final int F = PLOT.y(), CX = PLOT.x(), CZ = PLOT.z();

    /** 0 in the middle, 1 at the water's edge. */
    private static double far(Sculpt s, int x, int z) {
        return Math.hypot((x - CX) / 6.4, (z - CZ + 1) / 4.6) + (Noise.at(s.seed + 5120, x / 3.5, 0, z / 3.5) - 0.5) * 0.3;
    }

    static void build(Site site) {
        Sculpt s = site.sculpt;
        for (int x = CX - 9; x <= CX + 9; x++) {
            for (int z = CZ - 8; z <= CZ + 6; z++) {
                double far = far(s, x, z), k = s.roll(x, F, z, 5121);
                if (far < 1) {
                    boolean deep = far < 0.62;
                    s.clear(x, F + 1, z, x, F + 3, z);
                    s.set(x, F, z, Blocks.WATER);
                    s.set(x, F - 1, z, deep ? Blocks.WATER : k < 0.5 ? Blocks.SAND : Blocks.GRAVEL);
                    s.set(x, F - 2, z, k < 0.3 ? Blocks.CLAY : k < 0.6 ? Blocks.GRAVEL : Blocks.DIRT);
                    s.set(x, F - 3, z, Blocks.STONE);
                    if (deep && k > 0.8) s.set(x, F - 1, z, Blocks.SEAGRASS);
                    else if (far > 0.35 && k > 0.86 - (deep ? 0 : 0.1)) s.set(x, F + 1, z, Blocks.LILY_PAD);
                } else if (far < 1.22 && s.v.isFull(x, F, z)) {
                    s.clear(x, F + 1, z, x, F + 3, z);
                    s.set(x, F, z, k < 0.45 ? Blocks.SAND : k < 0.7 ? Blocks.GRAVEL : Blocks.GRASS_BLOCK);
                }
            }
        }
        // Reeds at the back, where nobody stands.
        for (int x = CX - 7; x <= CX + 7; x++) {
            for (int z = CZ - 8; z <= CZ - 1; z++) {
                if (far(s, x, z) < 1 || far(s, x, z) > 1.22 || s.roll(x, F, z, 5122) > 0.4 || !s.v.at(x, F, z).is(Blocks.SAND) || !nextToWater(s, x, z)) continue;
                for (int h = 1; h <= 1 + (int) (s.roll(x, F, z, 5123) * 3); h++) s.set(x, F + h, z, Blocks.SUGAR_CANE);
            }
        }
        Lodge.path(s, CX + 0.5, CZ + 6, CX + 0.5, PLOT.approach().getZ() + 3, F, 2.2);
        Lodge.bench(s, CX - 4, F + 1, CZ + 6, Direction.NORTH);
        s.sign(CX + 4, F + 1, CZ + 6, Direction.SOUTH, "killclaude.hub.sign.pond", 4);
        Lodge.lawn(s, PLOT);
        site.arrival("pond", CX + 0.5, F + 1, CZ + 8.5, 180);
        site.camera("pond", CX + 9, F + 7, CZ + 17, CX, F, CZ - 1);
    }

    private static boolean nextToWater(Sculpt s, int x, int z) {
        for (Direction d : Direction.Plane.HORIZONTAL) if (s.v.at(x + d.getStepX(), F, z + d.getStepZ()).is(Blocks.WATER)) return true;
        return false;
    }
}
