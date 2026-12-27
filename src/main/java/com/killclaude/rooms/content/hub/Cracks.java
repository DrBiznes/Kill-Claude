package com.killclaude.rooms.content.hub;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Wilds;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Where the hub's land did not quite load the way it was saved: cracks before Claude is saved, mended after it (docs/HUB.md §5). */
final class Cracks {
    private Cracks() {}

    /** Where two chunks no longer quite meet: along x or z, from here to there. */
    private static final int[][] SEAMS = {{16, 34, 16, 100, 0}, {-32, -34, -32, 34, 0}, {-60, 64, -110, 64, 0}, {64, -32, 112, -32, 0}, {-16, -64, -16, -88, 0}, {80, 16, 80, 70, 0}};

    /**
     * Before Claude is saved: thin cracks along a few chunk borders, a gray patch where one crosses a path, one chunk that sits
     * too high, and one oak planted five times. After it the cracks are full of flowers, and copper holds the paths together.
     */
    static void draw(Sculpt s, Land land, boolean before) {
        for (int[] seam : SEAMS) {
            int n = Math.max(Math.abs(seam[2] - seam[0]), Math.abs(seam[3] - seam[1])), dx = Integer.signum(seam[2] - seam[0]), dz = Integer.signum(seam[3] - seam[1]);
            for (int i = 0; i <= n; i++) {
                int x = seam[0] + dx * i, z = seam[1] + dz * i, y = land.top(x, z);
                // It comes and goes, and steps to the side now and then.
                double here = Noise.at(961, x / 5.0, 0, z / 5.0);
                if (here < 0.34 || y == Land.NONE || land.water(x, z) != Land.NONE || land.onPlot(x, z)) continue;
                if (here > 0.72) {
                    x -= Math.abs(dz);
                    z -= Math.abs(dx);
                    if (land.top(x, z) != y) continue;
                }
                BlockState over = s.v.at(x, y + 1, z);
                if (land.paved(x, z)) {
                    if (s.v.isAir(x, y + 1, z)) s.set(x, y, z, before ? Blocks.GRAY_CONCRETE : Blocks.WAXED_CUT_COPPER);
                } else if (Wilds.soil(s.v.at(x, y, z)) && !Wilds.log(over)) {
                    if (before) {
                        s.set(x, y, z, Sculpt.AIR);
                        if (!over.isAir() && !(over.getBlock() instanceof LeavesBlock)) s.set(x, y + 1, z, Sculpt.AIR);
                        s.set(x, y - 1, z, here > 0.6 ? Blocks.TUFF : Blocks.COARSE_DIRT);
                    } else {
                        s.set(x, y, z, Blocks.MOSS_BLOCK);
                        s.set(x, y + 1, z, Blocks.PINK_PETALS.defaultBlockState().setValue(BlockStateProperties.FLOWER_AMOUNT, 2 + (int) (s.roll(x, y, z, 962) * 3)));
                    }
                }
            }
        }
        if (!before) return;
        // One chunk in the woods was put back three blocks too high.
        int cx = -9 * 16, cz = -2 * 16;
        for (int x = cx; x < cx + 16; x++) for (int z = cz; z < cz + 16; z++) for (int y = 230; y > Homestead.FOOT + 3; y--) s.v.set(x, y, z, s.v.get(x, y - 3, z));
        // The same oak, five times.
        for (int i = 0; i < 5; i++) {
            int x = 128, z = -20 + i * 6, y = land.top(x, z);
            if (land.relief(x, z, 1) > 3) continue;
            s.box(x, y + 1, z, x, y + 5, z, Blocks.OAK_LOG);
            s.fillAir(Sdf.box(x - 1, y + 4, z - 1, x + 1, y + 6, z + 1), Mix.of(Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true)));
        }
    }
}
