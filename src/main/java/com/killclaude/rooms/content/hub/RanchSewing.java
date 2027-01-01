package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;

import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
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

    // ---- What one clicks ----------------------------------------------------------------------------

    /** The four things are models, drawn by {@code ranch/sewing/client/RoomThings}. Here is only what keeps one from walking through them. */
    private static void things(Sculpt s) {
        for (BlockPos at : new BlockPos[] {LOOM, MACHINE, MIRROR}) s.set(at.getX(), Y + 1, at.getZ(), Blocks.BARRIER);
        for (BlockPos at : new BlockPos[] {LOOM, MACHINE, POT, MIRROR}) s.set(at.getX(), Y, at.getZ(), Blocks.BARRIER);
    }

    // ---- Level 1: a beginner's corner -------------------------------------------------------------

    static void build(Sculpt s) {
        things(s);
        rug(s, X0 + 3, RIDGE - 1, X0 + 4, RIDGE + 1, Blocks.BROWN_CARPET, Blocks.BROWN_CARPET, Blocks.WHITE_CARPET);
        // A lamp by the machine, a length of linen rolled by the loom, a few flowers for the pot.
        s.set(X0 + 1, Y, RIDGE - 1, Blocks.SPRUCE_FENCE);
        s.set(X0 + 1, Y + 1, RIDGE - 1, Blocks.LANTERN);
        s.set(X0 + 2, Y, SOUTH, Blocks.WHITE_WOOL);
        s.set(X0 + 2, Y + 1, SOUTH, Blocks.BROWN_CARPET);
        s.set(X0 + 1, Y, NORTH, facing(Blocks.BARREL, Direction.UP));
        s.set(X0 + 1, Y + 1, NORTH, Blocks.POTTED_DANDELION);
    }

    // ---- Level 2: a real workshop -----------------------------------------------------------------

    private static void workshop(Sculpt s) {
        rug(s, X0 + 3, RIDGE - 1, X0 + 6, RIDGE + 2, Blocks.BROWN_CARPET, Blocks.ORANGE_CARPET, Blocks.WHITE_CARPET);
        spools(s);
        // The cutting table along the south wall, with a bolt of cloth on it.
        s.set(X0 + 2, Y, SOUTH, slab(Blocks.SPRUCE_SLAB, true));
        s.set(X0 + 3, Y, SOUTH, slab(Blocks.SPRUCE_SLAB, true));
        s.set(X0 + 2, Y + 1, SOUTH, Blocks.YELLOW_WOOL);
        s.set(X0 + 3, Y + 1, SOUTH, Blocks.LANTERN);
        // More bolts in the north corner.
        s.set(X0 + 1, Y, NORTH, Blocks.BROWN_WOOL);
        s.set(X0 + 1, Y + 1, NORTH, Blocks.LIGHT_BLUE_WOOL);
        s.set(X0 + 1, Y + 2, NORTH, Blocks.WHITE_WOOL);
        // Two kettles of dye that is ready.
        kettle(s, X0 + 2, Blocks.CAULDRON, Blocks.YELLOW_CARPET);
        kettle(s, X0 + 3, Blocks.CAULDRON, Blocks.RED_CARPET);
        dryingLine(s);
        s.set(X0 + 4, Y, SOUTH, Blocks.POTTED_AZURE_BLUET);
        s.set(X0 + 6, Y, SOUTH, Blocks.POTTED_RED_TULIP);
        s.set(X0 + 5, Y, SOUTH - 1, Blocks.RED_CARPET);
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

    private static void kettle(Sculpt s, int x, Block pot, Block dye) {
        s.set(x, Y, NORTH, pot);
        s.set(x, Y + 1, NORTH, dye);
    }

    /** Dyed cloths on a line under the north slope, over one's head. */
    private static void dryingLine(Sculpt s) {
        Block[] cloth = {Blocks.RED_STAINED_GLASS_PANE, Blocks.YELLOW_STAINED_GLASS_PANE, Blocks.BLUE_STAINED_GLASS_PANE};
        for (int x = X0 + 1; x <= X0 + 4; x++) s.set(x, Y + 3, RIDGE - 3, Blocks.SPRUCE_FENCE);
        // A gap after the first, so they hang as cloths and not as one sheet.
        int[] at = {X0 + 1, X0 + 3, X0 + 4};
        for (int i = 0; i < at.length; i++) s.set(at[i], Y + 2, RIDGE - 3, cloth[i]);
    }

    // ---- Level 3: the atelier ---------------------------------------------------------------------

    private static void atelier(Sculpt s) {
        rug(s, X0 + 3, RIDGE - 2, X0 + 6, RIDGE + 2, Blocks.YELLOW_CARPET, Blocks.RED_CARPET, Blocks.BROWN_CARPET);
        kettle(s, X0 + 2, Blocks.WAXED_CUT_COPPER, Blocks.YELLOW_CARPET);
        kettle(s, X0 + 3, Blocks.WAXED_CUT_COPPER, Blocks.LIME_CARPET);
        // The shelf is of better wood and holds twice the thread.
        Block[] thread = {Blocks.PURPLE_CANDLE, Blocks.LIME_CANDLE, Blocks.LIGHT_BLUE_CANDLE};
        for (int i = 0; i < 3; i++) {
            s.set(X0 + 1, Y + 2, RIDGE - 1 + i, Blocks.STRIPPED_OAK_WOOD);
            s.set(X0 + 1, Y + 3, RIDGE - 1 + i, candles(thread[i], 4, true));
        }
        // A little stage before the mirror, between two lamps, and a dress form to either side.
        for (int x : new int[] {X0 + 4, X0 + 6}) {
            s.set(x, Y, SOUTH, Blocks.DARK_OAK_FENCE);
            s.set(x, Y + 1, SOUTH, Blocks.DARK_OAK_FENCE);
            s.set(x, Y + 2, SOUTH, Blocks.LANTERN);
        }
        for (int x = X0 + 4; x <= X0 + 6; x++) s.set(x, Y, SOUTH - 1, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
        dressForm(s, X0 + 3, Blocks.GREEN_WOOL);
        dressForm(s, X0 + 7, Blocks.LIGHT_BLUE_WOOL);
    }

    /** A stand, the body on it in one of the colours, and a knob. */
    private static void dressForm(Sculpt s, int x, Block cloth) {
        s.set(x, Y, SOUTH, Blocks.DARK_OAK_FENCE);
        s.set(x, Y + 1, SOUTH, cloth);
        s.set(x, Y + 2, SOUTH, candles(Blocks.CANDLE, 1, true));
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

    private static BlockState candles(Block candle, int count, boolean lit) {
        return candle.defaultBlockState().setValue(BlockStateProperties.CANDLES, count).setValue(BlockStateProperties.LIT, lit);
    }
}
