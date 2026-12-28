package com.killclaude.rooms.content.cold_storage;

import static com.killclaude.rooms.content.cold_storage.ColdStorage.LAKE;
import static com.killclaude.rooms.content.cold_storage.ColdStorage.SHORE;

import com.killclaude.rooms.level.LocalShop;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Frost;
import com.killclaude.rooms.style.LocalStall;
import com.killclaude.world.locals.Act;
import com.killclaude.world.locals.Folk;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Who lives in Cold Storage, where they stand, and the stall one of them runs, Lost and Warm (docs/LOCALS.md). Their lines are in locals.json. */
final class Flurries {
    private Flurries() {}

    private static final LocalStall.Look STALL = new LocalStall.Look(Blocks.SPRUCE_LOG.defaultBlockState(), Sculpt.slab(Blocks.SPRUCE_SLAB, true), Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(),
            Blocks.SPRUCE_FENCE.defaultBlockState(), Blocks.SPRUCE_PLANKS, Blocks.RED_NETHER_BRICK_STAIRS, Blocks.SNOW_BLOCK, Blocks.SPRUCE_PLANKS,
            Blocks.RED_WOOL.defaultBlockState(), Blocks.BARREL.defaultBlockState(), Blocks.LIGHT_BLUE_WOOL.defaultBlockState(), Blocks.YELLOW_WOOL.defaultBlockState());

    static void build(Site site, Sculpt s) {
        Plot stall = ColdStorage.plot("lost_and_warm");
        int x = stall.x(), f = stall.y() + 1, z = stall.z();
        LocalStall.build(site, s, x, f, z, stall.faces(), LocalShop.LOST_AND_WARM, Folk.FLURRY, 1, STALL);
        for (int u : new int[] {-3, 3}) Frost.lamp(s, x + u, f, z + 5);
        // What people have lost, hung up to dry beside the hut.
        Block[] lost = {Blocks.RED_CARPET, Blocks.WHITE_CARPET, Blocks.LIGHT_BLUE_CARPET, Blocks.YELLOW_CARPET, Blocks.GREEN_CARPET};
        for (int i = 0; i < lost.length; i++) {
            boolean end = i == 0 || i == lost.length - 1;
            s.box(x - 6, end ? f : f + 2, z - 2 + i, x - 6, f + 2, z - 2 + i, Blocks.SPRUCE_FENCE);
            s.set(x - 6, f + 3, z - 2 + i, lost[i]);
        }
        site.camera("lost_and_warm", x + 6, f + 2.6, z + 11, x, f + 2, z).camera("lost_and_warm_in", x + 0.5, f + 1.6, z + 4, x + 0.5, f + 1.4, z);

        site.local("greeter", Folk.FLURRY, 2, 7, SHORE + 2, 117, 30, Act.IDLE)
                .local("fisher", Folk.FLURRY, 3, -40, LAKE + 1, 36, 100, Act.SIT)
                .local("digger", Folk.FLURRY, 1, 49, SHORE, 78, 235, Act.DIG)
                .localWalks("skater", Folk.FLURRY, 2, 14, LAKE + 1, 58, 26, LAKE + 1, 62)
                .local("waterer", Folk.FLURRY, 3, -26, LAKE + 1, 72, 40, Act.WATER)
                .local("builder", Folk.FLURRY, 1, -38, LAKE + 1, -5, 190, Act.IDLE)
                .local("lookout", Folk.FLURRY, 2, 63, LAKE + 2, 2, 135, Act.LOOK)
                .local("stargazer", Folk.FLURRY, 3, 60, LAKE + 3, -66, 20, Act.SIT);
    }
}
