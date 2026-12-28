package com.killclaude.rooms.content.sandbox;

import static com.killclaude.rooms.content.sandbox.Sandbox.BEACH;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.LocalShop;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.LocalStall;
import com.killclaude.world.locals.Act;
import com.killclaude.world.locals.Folk;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Who lives in The Sandbox: eight of the nine. And the stall one of them runs, By the Bucket (docs/LOCALS.md). Their lines are in locals.json. */
final class Ninepins {
    private Ninepins() {}

    private static final LocalStall.Look STALL = new LocalStall.Look(Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState(), Sculpt.slab(Blocks.BIRCH_SLAB, true), Blocks.STRIPPED_ACACIA_LOG.defaultBlockState(),
            Blocks.ACACIA_FENCE.defaultBlockState(), Blocks.WHITE_WOOL, Blocks.ACACIA_STAIRS, Blocks.YELLOW_WOOL, Blocks.BIRCH_PLANKS,
            Blocks.CHISELED_SANDSTONE.defaultBlockState(), Blocks.BARREL.defaultBlockState(), Blocks.RED_WOOL.defaultBlockState());

    static void build(Site site, Sculpt s) {
        Spot p = Spot.of("by_the_bucket");
        int f = p.feet();
        LocalStall.build(site, s, p.plot().x(), f, p.plot().z(), p.faces(), LocalShop.BY_THE_BUCKET, Folk.NINEPIN, 3, STALL);
        // The measure they sell by, full, beside the hut.
        Vec3 pail = p.mid(2, 0, 7);
        s.fill(Sdf.cone(pail.x, pail.z, 1.2, 1.9, f, f + 2), Mix.of(Blocks.RED_CONCRETE));
        s.fill(Sdf.cone(pail.x, pail.z, 1.0, 1.3, f + 3, f + 3), Mix.of(Blocks.SMOOTH_SANDSTONE));
        Vec3 far = p.mid(11, 2, 5), near = p.mid(4, 0.6, 0.5);
        site.camera("by_the_bucket", far.x, far.y, far.z, p.plot().x(), f + 2, p.plot().z()).camera("by_the_bucket_in", near.x, near.y + 1, near.z, p.plot().x(), f + 1.4, p.plot().z());

        site.local("greeter", Folk.NINEPIN, 1, 6, BEACH + 1, 123, 30, Act.IDLE)
                .local("sweeper", Folk.NINEPIN, 2, 5, BEACH + 1, 96, 60, Act.SWEEP)
                .local("digger", Folk.NINEPIN, 3, -39, BEACH + 1, 117, 200, Act.DIG)
                .local("lookout", Folk.NINEPIN, 2, 15, BEACH + 6, 45, -20, Act.LOOK)
                .local("sitter", Folk.NINEPIN, 1, -44, BEACH + 5, -16, 90, Act.SIT)
                .localWalks("counter", Folk.NINEPIN, 3, 8, BEACH + 5, -48, -8, BEACH + 5, -48)
                .local("waterer", Folk.NINEPIN, 1, 43, BEACH + 5, 9, 100, Act.WATER);
    }
}
