package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;

import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.world.hub.people.Post;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * What shows who lives where (docs/HUB_PEOPLE.md §2a): each of the hub's people wants one thing, and you can see it in their
 * house. In the second hub they have it. Nothing in the Old Town: that is the same in both. Only small things: walls, roofs and roads belong to the houses' own classes.
 */
public final class HubLives {
    private HubLives() {}

    /** The greeter's ship lies here, beside the head of the landing's jetty, along z: the middle of her deck, on the water's surface. */
    private static final int SHIP_X = 10, SHIP_Z = HubLanding.END - 4, WATER = 112, HALF = 4;

    static void build(Site site, boolean before) {
        Sculpt s = site.sculpt;
        lighthouse(s, before);
        ship(s, before);
        postOffice(s, before);
        workshop(s, before);
        garden(s, before);
        site.camera("ship_near", -2, 121, 120, SHIP_X, 115, SHIP_Z).camera("ship_far", 52, 126, 112, SHIP_X, 116, SHIP_Z);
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

    /** What the greeter builds on: ribs in the water at first, and in the end she sails, as far as her chain. */
    private static void ship(Sculpt s, boolean before) {
        for (int dz = -HALF; dz <= HALF; dz++) {
            int wide = dz == -HALF ? 0 : dz == 1 - HALF || dz == HALF ? 1 : 2, z = SHIP_Z + dz;
            s.set(SHIP_X, WATER - 1, z, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
            for (int dx = -wide; dx <= wide; dx++) {
                boolean rim = Math.abs(dx) == wide || dz == HALF;
                if (before) {
                    // Ribs, and as many planks as he had.
                    if (dz % 2 == 0 && dx != 0) s.set(SHIP_X + dx, WATER, z, Blocks.STRIPPED_SPRUCE_WOOD);
                    if (dz % 2 == 0 && rim && dx != 0) s.set(SHIP_X + dx, WATER + 1, z, Blocks.SPRUCE_FENCE);
                    if (dx == 0) s.set(SHIP_X, WATER, z, Blocks.STRIPPED_SPRUCE_WOOD);
                    if (dx == -2 && dz < 2) s.set(SHIP_X + dx, WATER, z, Blocks.SPRUCE_PLANKS);
                } else {
                    s.set(SHIP_X + dx, WATER, z, Blocks.SPRUCE_PLANKS);
                    if (rim) s.set(SHIP_X + dx, WATER + 1, z, dz == HALF ? Blocks.ORANGE_TERRACOTTA : Blocks.STRIPPED_SPRUCE_WOOD);
                }
            }
        }
        // Over from the pier.
        s.set(6, 115, SHIP_Z + 1, Sculpt.AIR);
        for (int x = 6; x <= 7; x++) s.set(x, 114, SHIP_Z + 1, slab(Blocks.SPRUCE_SLAB, true));
        if (before) {
            s.set(7, 115, SHIP_Z + 1, slab(Blocks.SPRUCE_SLAB, false));
            return;
        }
        s.box(SHIP_X, WATER + 1, SHIP_Z, SHIP_X, WATER + 10, SHIP_Z, Blocks.SPRUCE_FENCE);
        for (int y : new int[] {WATER + 3, WATER + 9}) s.box(SHIP_X - 2, y, SHIP_Z - 1, SHIP_X + 2, y, SHIP_Z - 1, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        for (int y = WATER + 4; y <= WATER + 8; y++) s.box(SHIP_X - 2, y, SHIP_Z - 1, SHIP_X + 2, y, SHIP_Z - 1, y == WATER + 6 ? Blocks.ORANGE_WOOL : Blocks.WHITE_WOOL);
        s.set(SHIP_X, WATER + 11, SHIP_Z, Blocks.ORANGE_WOOL);
        s.set(SHIP_X, WATER + 11, SHIP_Z + 1, Blocks.ORANGE_WOOL);
        s.set(SHIP_X, WATER + 2, SHIP_Z + HALF, Blocks.LANTERN);
        s.set(SHIP_X - 1, WATER + 1, SHIP_Z + HALF - 1, Blocks.BARREL);
        // The rope. It's a very good rope.
        s.set(SHIP_X - 2, WATER + 2, SHIP_Z + 3, Blocks.CHAIN.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
    }

    /** The postmaster's own pigeonhole, the only one that is kept clean and lit. One day there is a letter in it. */
    private static void postOffice(Sculpt s, boolean before) {
        Plot p = Homestead.plot("post_office");
        int x = p.x() - 7, y = p.y() + 2, z = p.z() - 2;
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
