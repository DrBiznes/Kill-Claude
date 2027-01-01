package com.killclaude.rooms.content.onboarding;

import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The place of the Fork's quest (docs/SUBAGENTS.md §4): under the cherry trees west of the welcome arch. The lost one stands in sight of the
 * road, and three little things to hide behind lie within a dozen blocks of it.
 */
final class ForkHides {
    private ForkHides() {}

    private static final int F = Terraces.LAWN + 1;
    /** Where the lost one stands. */
    static final BlockPos HOME = new BlockPos(-9, F, 92);
    /** Where each little one stands, behind its cover as seen from the lost one. */
    private static final BlockPos[] HIDES = {new BlockPos(-20, F, 89), new BlockPos(-8, F, 100), new BlockPos(-20, F, 98)};

    static void build(Site site, Sculpt s) {
        // A clear patch for the lost one, with a mat to stand on.
        clear(s, HOME, 2);
        s.set(HOME.getX(), F - 1, HOME.getZ(), Blocks.MOSS_BLOCK);
        cover(s, HIDES[0], 1, 0, Blocks.HAY_BLOCK.defaultBlockState(), Blocks.HAY_BLOCK.defaultBlockState());
        cover(s, HIDES[1], 0, -1, Blocks.BARREL.defaultBlockState(), Blocks.COMPOSTER.defaultBlockState());
        cover(s, HIDES[2], 1, -1, Blocks.FLOWERING_AZALEA.defaultBlockState(), Blocks.BARREL.defaultBlockState());
        site.quest("fork", HOME, HIDES);
        site.camera("fork_quest", 0.5, F + 4, 90, -12, F, 93);
    }

    private static void clear(Sculpt s, BlockPos middle, int radius) {
        for (int x = middle.getX() - radius; x <= middle.getX() + radius; x++) {
            for (int z = middle.getZ() - radius; z <= middle.getZ() + radius; z++) {
                s.set(x, F - 1, z, Blocks.GRASS_BLOCK);
                s.clear(x, F, z, x, F + 2, z);
            }
        }
    }

    /** Two things side by side between the hider and the lost one, {@code dx, dz} toward it. */
    private static void cover(Sculpt s, BlockPos at, int dx, int dz, BlockState one, BlockState two) {
        clear(s, at, 1);
        int x = at.getX() + dx, z = at.getZ() + dz;
        s.set(x, F - 1, z, Blocks.GRASS_BLOCK);
        s.set(x, F, z, one);
        // Across the line of sight.
        int sx = x - Math.abs(dz), sz = z + (dz == 0 ? 1 : 0);
        s.set(sx, F - 1, sz, Blocks.GRASS_BLOCK);
        s.set(sx, F, sz, two);
    }
}
