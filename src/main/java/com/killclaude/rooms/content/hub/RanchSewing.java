package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** The west half upstairs in the ranch house, the sewing room (docs/RANCH.md §5): a loom, a sewing machine, a dye pot and a mirror. It keeps to its spot in {@link RanchSites}. */
public final class RanchSewing {
    private RanchSewing() {}

    private static final int X0 = RanchHouse.X0, Z1 = RanchHouse.Z1, UP = RanchHouse.UP, RIDGE = RanchHouse.RIDGE;

    /** What one clicks, at every level in the same place: against the west wall, and the mirror, two high, against the south wall. */
    public static final BlockPos LOOM = HubRanch.BENCH, MACHINE = new BlockPos(X0 + 1, UP + 1, RIDGE), POT = new BlockPos(X0 + 1, UP + 1, RIDGE - 3), MIRROR = new BlockPos(X0 + 5, UP + 1, Z1 - 1);

    /** Where one stands on the floor, and the north and south ends of the room inside the walls. */
    private static final int Y = UP + 1, NORTH = RIDGE - 4, SOUTH = Z1 - 1;

    /** Levels 2 and 3, on level 1. */
    public static void paint(Sculpt s, RanchSites.Spot spot, int level) {
        workshop(s);
        if (level >= 3) atelier(s);
    }

    // ---- Level 1: a beginner's corner -------------------------------------------------------------

    static void build(Sculpt s) {
        rug(s, X0 + 3, RIDGE - 1, X0 + 4, RIDGE + 1, Blocks.BROWN_CARPET, Blocks.BROWN_CARPET, Blocks.WHITE_CARPET);
        plainLoom(s);
        // The little machine on its table, the lamp beside it, and a chair.
        s.set(X0 + 1, Y, RIDGE - 1, slab(Blocks.SPRUCE_SLAB, true));
        s.set(X0 + 1, Y, RIDGE, stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH, true));
        s.set(X0 + 1, Y, RIDGE + 1, slab(Blocks.SPRUCE_SLAB, true));
        s.set(X0 + 1, Y + 1, RIDGE, wheel(Direction.NORTH));
        s.set(X0 + 1, Y + 1, RIDGE + 1, Blocks.WHITE_CARPET);
        s.set(X0 + 1, Y + 1, RIDGE - 1, Blocks.LANTERN);
        s.set(X0 + 2, Y, RIDGE + 1, stairs(Blocks.SPRUCE_STAIRS, Direction.EAST, false));
        // The dye pot, and a few flowers for it.
        s.set(POT.getX(), Y, POT.getZ(), water());
        s.set(X0 + 1, Y, NORTH, facing(Blocks.BARREL, Direction.UP));
        s.set(X0 + 1, Y + 1, NORTH, Blocks.POTTED_DANDELION);
        // A plain mirror: a thin wooden edge round it.
        mirrorGlass(s, 2);
        for (int y = Y; y <= Y + 1; y++) {
            s.set(X0 + 4, y, SOUTH, shut(Blocks.SPRUCE_TRAPDOOR, Direction.WEST));
            s.set(X0 + 6, y, SOUTH, shut(Blocks.SPRUCE_TRAPDOOR, Direction.EAST));
        }
        s.set(X0 + 5, Y + 2, SOUTH, slab(Blocks.SPRUCE_SLAB, false));
    }

    /** The loom in a light wooden frame, a few threads on it, and a length of linen rolled at its side. */
    private static void plainLoom(Sculpt s) {
        s.set(LOOM.getX(), Y, LOOM.getZ(), facing(Blocks.LOOM, Direction.EAST));
        for (int z : new int[] {LOOM.getZ() - 1, SOUTH}) for (int y = Y; y <= Y + 1; y++) s.set(X0 + 1, y, z, Blocks.SPRUCE_FENCE);
        for (int z = LOOM.getZ() - 1; z <= SOUTH; z++) s.set(X0 + 1, Y + 2, z, slab(Blocks.SPRUCE_SLAB, false));
        s.set(X0 + 1, Y + 1, LOOM.getZ(), Blocks.CHAIN);
        s.set(X0 + 2, Y, SOUTH, Blocks.WHITE_WOOL);
        s.set(X0 + 2, Y + 1, SOUTH, Blocks.BROWN_CARPET);
    }

    // ---- Level 2: a real workshop -----------------------------------------------------------------

    private static void workshop(Sculpt s) {
        rug(s, X0 + 3, RIDGE - 1, X0 + 6, RIDGE + 2, Blocks.BROWN_CARPET, Blocks.ORANGE_CARPET, Blocks.WHITE_CARPET);
        sewingTable(s);
        spools(s);
        bolts(s);
        dyeCorner(s);
        dryingLine(s);
        framedMirror(s);
    }

    /** A long table with drawers under it, the cloth running off the machine. */
    private static void sewingTable(Sculpt s) {
        for (int z = RIDGE - 1; z <= RIDGE + 1; z++) s.set(X0 + 1, Y, z, facing(Blocks.BARREL, Direction.UP));
        s.set(X0 + 1, Y + 1, RIDGE - 1, candles(Blocks.CANDLE, 3, true));
        s.set(X0 + 1, Y + 1, RIDGE + 1, Blocks.LIGHT_BLUE_CARPET);
        // The cutting table along the south wall.
        s.set(X0 + 2, Y, SOUTH, slab(Blocks.SPRUCE_SLAB, true));
        s.set(X0 + 3, Y, SOUTH, slab(Blocks.SPRUCE_SLAB, true));
        s.set(X0 + 2, Y + 1, SOUTH, Blocks.GREEN_CARPET);
        s.set(X0 + 3, Y + 1, SOUTH, Blocks.LANTERN);
    }

    /** A shelf of thread over the machine. */
    private static void spools(Sculpt s) {
        Block[] thread = {Blocks.RED_CANDLE, Blocks.YELLOW_CANDLE, Blocks.BLUE_CANDLE};
        for (int i = 0; i < 3; i++) {
            int z = RIDGE - 1 + i;
            s.set(X0 + 1, Y + 2, z, slab(Blocks.SPRUCE_SLAB, true));
            s.set(X0 + 1, Y + 3, z, candles(thread[i], 4 - i % 2, false));
        }
    }

    /** Bolts of cloth, stacked in the two solid corners of the west wall. */
    private static void bolts(Sculpt s) {
        Block[] cloth = {Blocks.GREEN_WOOL, Blocks.YELLOW_WOOL, Blocks.RED_WOOL};
        for (int i = 0; i < 3; i++) s.set(X0 + 1, Y + i, SOUTH, cloth[i]);
        s.set(X0 + 1, Y, NORTH, Blocks.BROWN_WOOL);
        s.set(X0 + 1, Y + 1, NORTH, Blocks.LIGHT_BLUE_WOOL);
        s.set(X0 + 1, Y + 2, NORTH, Blocks.WHITE_WOOL);
        s.set(X0 + 1, Y + 3, SOUTH, slab(Blocks.SPRUCE_SLAB, false));
    }

    /** Two more pots either side of the first, each with its colour in it, and a tap. */
    private static void dyeCorner(Sculpt s) {
        s.set(X0 + 1, Y, RIDGE - 2, Blocks.CAULDRON);
        s.set(X0 + 1, Y + 1, RIDGE - 2, Blocks.RED_CARPET);
        s.set(X0 + 2, Y, NORTH, Blocks.CAULDRON);
        s.set(X0 + 2, Y + 1, NORTH, Blocks.YELLOW_CARPET);
        s.set(X0 + 1, Y + 1, POT.getZ(), Blocks.LIGHTNING_ROD.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
    }

    /** Dyed cloths on a line under the north slope, over one's head. */
    private static void dryingLine(Sculpt s) {
        Block[] cloth = {Blocks.RED_STAINED_GLASS_PANE, Blocks.YELLOW_STAINED_GLASS_PANE, Blocks.BLUE_STAINED_GLASS_PANE};
        for (int x = X0 + 1; x <= X0 + 4; x++) s.set(x, Y + 3, RIDGE - 3, Blocks.SPRUCE_FENCE);
        // A gap after the first, so they hang as cloths and not as one sheet.
        int[] at = {X0 + 1, X0 + 3, X0 + 4};
        for (int i = 0; i < at.length; i++) s.set(at[i], Y + 2, RIDGE - 3, cloth[i]);
    }

    /** The mirror between two posts with a head on top, and a mat to stand on. */
    private static void framedMirror(Sculpt s) {
        for (int y = Y; y <= Y + 1; y++) for (int x : new int[] {X0 + 4, X0 + 6}) s.set(x, y, SOUTH, Blocks.STRIPPED_OAK_LOG);
        s.set(X0 + 4, Y + 2, SOUTH, stairs(Blocks.OAK_STAIRS, Direction.EAST, false));
        s.set(X0 + 5, Y + 2, SOUTH, Blocks.STRIPPED_OAK_WOOD);
        s.set(X0 + 6, Y + 2, SOUTH, stairs(Blocks.OAK_STAIRS, Direction.WEST, false));
        s.set(X0 + 5, Y, SOUTH - 1, Blocks.RED_CARPET);
    }

    // ---- Level 3: the atelier ---------------------------------------------------------------------

    private static void atelier(Sculpt s) {
        rug(s, X0 + 3, RIDGE - 2, X0 + 6, RIDGE + 2, Blocks.YELLOW_CARPET, Blocks.RED_CARPET, Blocks.BROWN_CARPET);
        grandLoom(s);
        grandMachine(s);
        vats(s);
        gildedMirror(s);
        mannequin(s, X0 + 3, Blocks.GREEN_WOOL);
        mannequin(s, X0 + 7, Blocks.LIGHT_BLUE_WOOL);
        canopy(s);
    }

    /** A tall frame round the loom: white warp strung from its beam, and the cloth woven half way up in stripes. The window shows between. */
    private static void grandLoom(Sculpt s) {
        for (int z : new int[] {RIDGE + 1, SOUTH}) for (int y = Y; y <= Y + 2; y++) s.set(X0 + 1, y, z, Blocks.DARK_OAK_FENCE);
        for (int z = RIDGE + 1; z <= SOUTH; z++) s.set(X0 + 1, Y + 3, z, Blocks.STRIPPED_OAK_WOOD);
        s.set(X0 + 1, Y, RIDGE + 2, Blocks.STRIPPED_OAK_WOOD);
        s.set(X0 + 1, Y + 1, RIDGE + 2, Blocks.RED_STAINED_GLASS_PANE);
        s.set(X0 + 1, Y + 1, LOOM.getZ(), Blocks.YELLOW_STAINED_GLASS_PANE);
        for (int z = RIDGE + 2; z < SOUTH; z++) s.set(X0 + 1, Y + 2, z, Blocks.END_ROD.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
    }

    /** A black and brass machine as long as the table: its pillar, the arm over, and the needle down. */
    private static void grandMachine(Sculpt s) {
        for (int z = RIDGE - 1; z <= RIDGE; z++) s.set(X0 + 1, Y, z, Blocks.STRIPPED_OAK_WOOD);
        s.set(X0 + 1, Y + 1, RIDGE - 1, Blocks.POLISHED_BLACKSTONE_WALL);
        s.set(X0 + 1, Y + 1, RIDGE, Blocks.END_ROD.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.DOWN));
        s.set(X0 + 1, Y + 2, RIDGE - 1, Blocks.POLISHED_BLACKSTONE);
        s.set(X0 + 1, Y + 2, RIDGE, stairs(Blocks.POLISHED_BLACKSTONE_STAIRS, Direction.NORTH, true));
        s.set(X0 + 1, Y + 3, RIDGE - 1, Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE);
        s.set(X0 + 1, Y + 3, RIDGE, Blocks.LANTERN);
    }

    /** Copper vats round the pot, each full of another colour. */
    private static void vats(Sculpt s) {
        vat(s, X0 + 1, RIDGE - 2, Blocks.RED_CARPET);
        vat(s, X0 + 1, NORTH, Blocks.LIME_CARPET);
        vat(s, X0 + 2, NORTH, Blocks.YELLOW_CARPET);
        // The bolt that lay on top there is used up.
        s.set(X0 + 1, Y + 2, NORTH, Blocks.AIR);
    }

    private static void vat(Sculpt s, int x, int z, Block dye) {
        s.set(x, Y, z, Blocks.WAXED_CUT_COPPER);
        s.set(x, Y + 1, z, dye);
    }

    /** Three high in gold, with a little stage before it. */
    private static void gildedMirror(Sculpt s) {
        mirrorGlass(s, 3);
        for (int x : new int[] {X0 + 4, X0 + 6}) {
            s.set(x, Y, SOUTH, Blocks.GOLD_BLOCK);
            s.set(x, Y + 1, SOUTH, Blocks.WAXED_COPPER_BLOCK);
            s.set(x, Y + 2, SOUTH, Blocks.GOLD_BLOCK);
        }
        s.set(X0 + 4, Y + 3, SOUTH, Blocks.LANTERN);
        s.set(X0 + 5, Y + 3, SOUTH, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
        s.set(X0 + 6, Y + 3, SOUTH, Blocks.LANTERN);
        for (int x = X0 + 4; x <= X0 + 6; x++) s.set(x, Y, SOUTH - 1, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
    }

    /** A dress form: a stand, the body on it in one of the colours, and a brass knob. */
    private static void mannequin(Sculpt s, int x, Block cloth) {
        s.set(x, Y, SOUTH, Blocks.DARK_OAK_FENCE);
        s.set(x, Y + 1, SOUTH, cloth);
        s.set(x, Y + 2, SOUTH, candles(Blocks.CANDLE, 1, true));
    }

    /** A canopy stretched under the rafters from wall to wall over the ridge, striped in the colours of the five worlds. */
    private static void canopy(Sculpt s) {
        Block[] stripes = {Blocks.GREEN_WOOL, Blocks.GREEN_WOOL, Blocks.YELLOW_WOOL, Blocks.YELLOW_WOOL, Blocks.RED_WOOL,
                Blocks.LIGHT_BLUE_WOOL, Blocks.LIGHT_BLUE_WOOL, Blocks.WHITE_WOOL, Blocks.WHITE_WOOL};
        for (int z = NORTH; z <= SOUTH; z++) for (int x = X0 + 2; x <= X0 + 3; x++) s.set(x, RanchHouse.roofY(z) - 2, z, stripes[z - NORTH]);
    }

    // ---- Pieces -----------------------------------------------------------------------------------

    /** A rug with an edge, checked inside. */
    private static void rug(Sculpt s, int x0, int z0, int x1, int z1, Block edge, Block one, Block other) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean rim = x == x0 || x == x1 || z == z0 || z == z1;
            // Not into the stair's corner.
            if (x >= X0 + 5 && z <= RIDGE - 2) continue;
            s.set(x, Y, z, rim ? edge : Math.floorMod(x + z, 2) == 0 ? one : other);
        }
    }

    private static void mirrorGlass(Sculpt s, int high) {
        for (int y = Y; y < Y + high; y++) s.set(MIRROR.getX(), y, MIRROR.getZ(), Blocks.PACKED_ICE);
    }

    private static BlockState water() {
        return Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3);
    }

    /** The grindstone, standing: a handwheel on a stand. */
    private static BlockState wheel(Direction dir) {
        return facing(Blocks.GRINDSTONE, dir).setValue(GrindstoneBlock.FACE, AttachFace.FLOOR);
    }

    /** A trapdoor standing on its edge, against the side of its block away from {@code faces}. */
    private static BlockState shut(Block door, Direction faces) {
        return facing(door, faces).setValue(BlockStateProperties.OPEN, true);
    }

    private static BlockState candles(Block candle, int count, boolean lit) {
        return candle.defaultBlockState().setValue(BlockStateProperties.CANDLES, count).setValue(BlockStateProperties.LIT, lit);
    }
}
