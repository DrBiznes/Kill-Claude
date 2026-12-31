package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.world.hub.people.Post;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * What shows who lives where (docs/HUB_PEOPLE.md §2a): each of the hub's people wants one thing, and you can see it in their
 * house. In the second hub they have it. Nothing in the Old Town: that is the same in both. Only small things: walls, roofs and roads belong to the houses' own classes.
 */
public final class HubLives {
    private HubLives() {}

    /** The greeter's ship lies here, off the east side of the head of the landing's jetty, along x: the middle of her deck, on the water's surface. */
    private static final int SHIP_X = 14, SHIP_Z = HubLanding.END - 3, WATER = 112, HALF = 5;

    static void build(Site site, boolean before) {
        Sculpt s = site.sculpt;
        lighthouse(s, before);
        ship(s, before);
        postOffice(s, before);
        workshop(s, before);
        garden(s, before);
        site.camera("ship_near", 3, 120, 103, SHIP_X, 115, SHIP_Z).camera("ship_far", 34, 124, 100, SHIP_X, 116, SHIP_Z);
    }

    /** He has waited years for a ship: a bed made up for her captain, and on a shelf the ones he carved. */
    private static void lighthouse(Sculpt s, boolean before) {
        Plot p = Homestead.plot("lighthouse");
        int f = p.y() + 1, x = p.x() - 4, z = p.z() - 2;
        s.set(x, f, z, facing(Blocks.ORANGE_BED, Direction.EAST).setValue(BlockStateProperties.BED_PART, BedPart.FOOT));
        s.set(x + 1, f, z, facing(Blocks.ORANGE_BED, Direction.EAST).setValue(BlockStateProperties.BED_PART, BedPart.HEAD));
        // A hull each, with a mast. One is lit once a real one has come.
        for (int k = 0; k < 2; k++) {
            s.set(x + k, f + 2, z, slab(Blocks.SPRUCE_SLAB, true));
            s.set(x + k, f + 3, z, Blocks.WHITE_CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 2 - k).setValue(BlockStateProperties.LIT, !before));
        }
    }

    /**
     * What the greeter builds on: a hull on its keel at first, ribs standing out of it, and in the end she sails, as far as her
     * chain. She lies broadside to the party's camera, so that bow, ribs and stern read at once: eleven long and five wide.
     */
    private static void ship(Sculpt s, boolean before) {
        BlockState keel = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int dx = -HALF; dx <= HALF; dx++) {
            int wide = Math.abs(dx) == HALF ? 0 : Math.abs(dx) == HALF - 1 ? 1 : 2, x = SHIP_X + dx;
            s.set(x, WATER - 1, SHIP_Z, keel);
            for (int dz = -wide; dz <= wide; dz++) {
                boolean rim = Math.abs(dz) == wide;
                int z = SHIP_Z + dz;
                s.set(x, WATER - 1, z, Blocks.DARK_OAK_PLANKS);
                s.set(x, WATER, z, rim ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS);
                s.clear(x, WATER + 1, z, x, WATER + 4, z);
                if (!before) {
                    s.set(x, WATER + 1, z, rim ? Blocks.ORANGE_TERRACOTTA : Blocks.SPRUCE_PLANKS);
                    if (rim) s.set(x, WATER + 2, z, slab(Blocks.DARK_OAK_SLAB, false));
                } else if (rim) {
                    s.set(x, WATER + 1, z, Blocks.DARK_OAK_PLANKS);
                    // The sheer rises to bow and stern. Amidships only the ribs stand, thin, with their heads turned out.
                    if (Math.abs(dx) >= HALF - 1) s.set(x, WATER + 2, z, slab(Blocks.DARK_OAK_SLAB, false));
                    else if (Math.floorMod(dx, 2) == 1) {
                        s.set(x, WATER + 2, z, Blocks.SPRUCE_FENCE);
                        s.set(x, WATER + 3, z, slab(Blocks.SPRUCE_SLAB, false));
                    }
                }
            }
        }
        // Stem and stern, rising higher than anything between them, each with a curl.
        for (int end : new int[] {-1, 1}) {
            int x = SHIP_X + end * HALF;
            s.box(x, WATER - 1, SHIP_Z, x, WATER + 3, SHIP_Z, Blocks.STRIPPED_DARK_OAK_LOG);
            s.set(x + end, WATER + 3, SHIP_Z, stairs(Blocks.DARK_OAK_STAIRS, end > 0 ? Direction.WEST : Direction.EAST, true));
            s.set(x + end, WATER + 4, SHIP_Z, stairs(Blocks.DARK_OAK_STAIRS, end > 0 ? Direction.EAST : Direction.WEST, false));
        }
        // Over from the pier.
        int over = SHIP_Z - 2;
        for (int x = 7; x < SHIP_X - 3; x++) {
            s.set(x, 114, over, slab(Blocks.SPRUCE_SLAB, true));
            s.clear(x, 115, over, x, 117, over);
        }
        s.clear(SHIP_X - 3, WATER + 2, over, SHIP_X - 3, WATER + 3, over);
        if (before) {
            // What he has not used yet.
            s.set(7, 115, over, slab(Blocks.SPRUCE_SLAB, false));
            s.set(SHIP_X + HALF, WATER + 4, SHIP_Z, Blocks.LANTERN);
            return;
        }
        int mast = SHIP_X + 3;
        s.box(mast, WATER, SHIP_Z, mast, WATER + 9, SHIP_Z, Blocks.STRIPPED_DARK_OAK_LOG);
        BlockState yard = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int y : new int[] {WATER + 4, WATER + 9}) s.box(mast - 2, y, SHIP_Z - 1, mast + 2, y, SHIP_Z - 1, yard);
        for (int y = WATER + 5; y <= WATER + 8; y++) s.box(mast - 2, y, SHIP_Z - 2, mast + 2, y, SHIP_Z - 2, y == WATER + 6 ? Blocks.ORANGE_WOOL : Blocks.WHITE_WOOL);
        s.set(mast, WATER + 10, SHIP_Z, Blocks.ORANGE_WOOL);
        s.set(SHIP_X + HALF, WATER + 4, SHIP_Z, Blocks.LANTERN);
        s.set(SHIP_X - 1, WATER + 2, SHIP_Z + 1, Blocks.BARREL);
        // The rope. It's a very good rope.
        for (int x = 7; x < SHIP_X - HALF; x++) s.set(x, WATER + 2, SHIP_Z + 2, Blocks.CHAIN.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
    }

    /** The postmaster's own pigeonhole, the only one that is kept clean and lit. One day there is a letter in it. */
    private static void postOffice(Sculpt s, boolean before) {
        Plot p = Homestead.plot("post_office");
        int x = HubGatehouse.HOLES, y = p.y() + 2, z = p.z() - 2;
        s.set(x, y, z, before ? Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true) : Post.ENVELOPES.get().defaultBlockState());
        s.set(x, y + 1, z, before ? Sculpt.AIR : Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
    }

    /** The helper on the crane wakes up, and waves. */
    private static void workshop(Sculpt s, boolean before) {
        if (before) return;
        Plot p = Homestead.plot("workshop");
        for (int x = p.x() - 6; x <= p.x(); x++) for (int y = p.y() + 1; y <= p.y() + 5; y++) for (int z = p.z() - 8; z <= p.z() + 6; z++) {
            if (!s.v.at(x, y, z).is(Blocks.CARVED_PUMPKIN)) continue;
            s.set(x, y, z, facing(Blocks.JACK_O_LANTERN, Direction.SOUTH));
            s.set(x + 1, y - 1, z, slab(Blocks.WAXED_CUT_COPPER_SLAB, true));
            s.set(x + 1, y, z, Blocks.LIGHTNING_ROD.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
            return;
        }
        throw new IllegalStateException("the workshop has no helper on its crane");
    }

    /** Something gray grew beside the kitchen, and it wasn't the gardener's. Later a Keeper's seed stands there. */
    private static void garden(Sculpt s, boolean before) {
        Plot p = Homestead.plot("claude_house");
        int x = p.x() + 12, y = p.y(), z = p.z() + 10;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            boolean corner = dx != 0 && dz != 0;
            s.set(x + dx, y, z + dz, before ? corner ? Blocks.COARSE_DIRT : Blocks.LIGHT_GRAY_CONCRETE : corner ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK);
            s.set(x + dx, y + 1, z + dz, before || corner ? Sculpt.AIR : dx == 0 && dz == 0 ? Blocks.TORCHFLOWER.defaultBlockState() : Blocks.PINK_PETALS.defaultBlockState());
        }
        if (before) s.set(x, y + 1, z, Blocks.LIGHT_GRAY_CONCRETE);
    }
}
