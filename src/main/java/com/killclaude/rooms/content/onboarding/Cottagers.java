package com.killclaude.rooms.content.onboarding;

import static com.killclaude.rooms.content.onboarding.Terraces.CLIFFTOP;
import static com.killclaude.rooms.content.onboarding.Terraces.DOORSTEP;
import static com.killclaude.rooms.content.onboarding.Terraces.LAWN;
import static com.killclaude.rooms.content.onboarding.Terraces.SHORE;
import static com.killclaude.rooms.content.onboarding.Terraces.SHOULDER;
import static com.killclaude.rooms.content.onboarding.Terraces.STATION;

import com.killclaude.rooms.level.LocalShop;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Cottage;
import com.killclaude.rooms.style.LocalStall;
import com.killclaude.world.locals.Act;
import com.killclaude.world.locals.Folk;
import net.minecraft.world.level.block.Blocks;

/** Who lives in The Terraces, where they stand, and the Garden Shed that one of them runs (docs/LOCALS.md). Their lines are in locals.json. */
final class Cottagers {
    private Cottagers() {}

    private static final LocalStall.Look SHED = new LocalStall.Look(Blocks.MUD_BRICKS.defaultBlockState(), Sculpt.slab(Blocks.BIRCH_SLAB, true), Cottage.TRIM, Blocks.BIRCH_FENCE.defaultBlockState(),
            Blocks.MOSS_BLOCK, Blocks.BRICK_STAIRS, Blocks.TERRACOTTA, Blocks.CUT_SANDSTONE,
            Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true), Blocks.BARREL.defaultBlockState(), Blocks.COMPOSTER.defaultBlockState());

    static void build(Site site, Sculpt s) {
        Plot shed = Terraces.plot("garden_shed");
        int x = shed.x(), f = shed.y() + 1, z = shed.z();
        LocalStall.build(site, s, x, f, z, shed.faces(), LocalShop.GARDEN_SHED, Folk.COTTAGER, 2, SHED);
        // Pots by the door, and the way down to the road.
        s.box(x - 2, shed.y(), z + 3, x + 2, shed.y(), z + 6, Cottage.PAVING);
        s.clear(x - 2, f, z + 3, x + 2, f + 1, z + 6);
        for (int u : new int[] {-4, 4}) s.set(x + u, f, z + 3, u < 0 ? Blocks.POTTED_AZALEA : Blocks.POTTED_PINK_TULIP);
        Cottage.lawn(s, x, z, shed.radius(), shed.y(), Blocks.PINK_TULIP);
        site.camera("garden_shed", x + 5, f + 2.6, z + 10, x, f + 2, z).camera("garden_shed_in", x + 0.5, f + 1.6, z + 4, x + 0.5, f + 1.4, z);

        site.local("greeter", Folk.COTTAGER, 1, 14, DOORSTEP + 1, 116, 20, Act.IDLE)
                .local("sweeper", Folk.COTTAGER, 3, 4, LAWN + 1, 84, 60, Act.SWEEP)
                .local("gardener", Folk.COTTAGER, 2, -17, LAWN + 1, 74, 170, Act.WATER)
                .local("bather", Folk.COTTAGER, 1, 10, SHORE + 1, 45, 170, Act.SIT)
                .localWalks("postie", Folk.COTTAGER, 3, 27, LAWN + 1, 75, 13, LAWN + 1, 78)
                .local("digger", Folk.COTTAGER, 1, 42, LAWN + 1, 58, 100, Act.DIG)
                .local("lookout", Folk.COTTAGER, 2, -77, SHOULDER + 1, -10, -60, Act.LOOK)
                .local("traveller", Folk.COTTAGER, 3, 66, STATION + 1, -76, 210, Act.IDLE)
                .local("stargazer", Folk.COTTAGER, 1, -72, CLIFFTOP + 1, -77, 30, Act.SIT);
    }
}
