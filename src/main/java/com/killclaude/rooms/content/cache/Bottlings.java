package com.killclaude.rooms.content.cache;

import static com.killclaude.rooms.content.cache.Cache.SAND;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.LocalShop;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.LocalStall;
import com.killclaude.world.locals.Act;
import com.killclaude.world.locals.Folk;
import net.minecraft.world.level.block.Blocks;

/** Who lives in The Cache, where they stand, and the stall one of them runs, Finest Findings (docs/LOCALS.md). Their lines are in locals.json. */
final class Bottlings {
    private Bottlings() {}

    private static final LocalStall.Look STALL = new LocalStall.Look(Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState(), Sculpt.slab(Blocks.SPRUCE_SLAB, true), Blocks.DARK_OAK_LOG.defaultBlockState(),
            Blocks.DARK_OAK_FENCE.defaultBlockState(), Blocks.DARK_OAK_PLANKS, Blocks.DARK_PRISMARINE_STAIRS, Blocks.WAXED_CUT_COPPER, Blocks.SPRUCE_PLANKS,
            Blocks.BARREL.defaultBlockState(), Blocks.DECORATED_POT.defaultBlockState(), Blocks.BOOKSHELF.defaultBlockState(), Blocks.GREEN_STAINED_GLASS.defaultBlockState());

    static void build(Site site, Sculpt s) {
        Plot stall = Cache.plot("finest_findings");
        int x = stall.x(), f = stall.y() + 1, z = stall.z();
        LocalStall.build(site, s, x, f, z, stall.faces(), LocalShop.FINEST_FINDINGS, Folk.BOTTLING, 2, STALL);
        // The biggest find of all stands beside the hut, corked.
        double bx = x + 1.5, bz = z + 8.5;
        s.fill(Sdf.cylinder(bx, bz, 1.6, f, f + 2), Mix.of(Blocks.GREEN_STAINED_GLASS));
        s.set(x + 1, f + 3, z + 8, Blocks.GREEN_STAINED_GLASS);
        s.set(x + 1, f + 4, z + 8, Blocks.STRIPPED_OAK_WOOD);
        s.set(x + 1, f + 1, z + 8, Blocks.WHITE_WOOL);
        site.camera("finest_findings", x + 11, f + 2.6, z + 6, x, f + 2, z).camera("finest_findings_in", x + 4, f + 1.6, z + 0.5, x, f + 1.4, z + 0.5);

        site.local("greeter", Folk.BOTTLING, 1, 7, SAND + 1, 98, 35, Act.IDLE)
                .localWalks("tagger", Folk.BOTTLING, 3, 8, SAND + 1, 90, 8, SAND + 1, 79)
                .local("digger", Folk.BOTTLING, 2, -44, SAND + 1, 71, 240, Act.DIG)
                .local("sitter", Folk.BOTTLING, 1, 30, SAND + 1, 60, 153, Act.SIT)
                .local("lookout", Folk.BOTTLING, 3, -74, SAND + 1, 2, 158, Act.LOOK)
                .local("waterer", Folk.BOTTLING, 2, 60, SAND + 1, -42, 70, Act.WATER)
                .local("diver", Folk.BOTTLING, 1, 45, SAND + 1, -73, 215, Act.IDLE)
                .local("sweeper", Folk.BOTTLING, 3, -7, SAND + 1, -96, 200, Act.SWEEP);
    }
}
