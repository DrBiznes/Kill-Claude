package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.ranch.play.RailLine;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.block.state.properties.WallSide;
import net.minecraft.world.phys.AABB;

/**
 * The little railway (docs/RANCH.md §4): a cart on the southern oval, a train round the belt, and at last tunnels and a station. The line is
 * {@link RailLine}'s. It lies flush, so it stops nobody, and where people cross there is nothing but planks and rails.
 */
public final class RanchRailway {
    private RanchRailway() {}

    private static final int CX = RanchLand.CX, CZ = RanchLand.CZ, G = RanchLand.G, F = G + 1;

    /** Level 1 in boxes: the oval, the hill and the water tower. */
    public static final List<AABB> OUTLINE = List.of(
            new AABB(CX - 9, F, CZ + 15, CX + 10, F + 0.3, CZ + 16), new AABB(CX - 9, F, CZ + 19, CX + 10, F + 0.3, CZ + 20),
            new AABB(CX - 9, F, CZ + 16, CX - 8, F + 0.3, CZ + 19), new AABB(CX + 9, F, CZ + 16, CX + 10, F + 0.3, CZ + 19),
            new AABB(CX - 8, F, CZ + 17, CX - 6, F + 5, CZ + 19), new AABB(CX + 4, F, CZ + 16, CX + 8, F + 2, CZ + 19));

    private static final BlockState CLAY = Blocks.RED_TERRACOTTA.defaultBlockState(), CREAM = Blocks.SMOOTH_SANDSTONE.defaultBlockState();
    private static final Block ROOF = Blocks.WAXED_OXIDIZED_CUT_COPPER_STAIRS, ROOF_SLAB = Blocks.WAXED_OXIDIZED_CUT_COPPER_SLAB;

    /** What is painted on: only its own blocks, whatever is asked for. */
    private record Brush(Sculpt s, RanchSites.Spot spot, RailLine line) {
        void set(int dx, int y, int dz, BlockState state) {
            if (spot.has(CX + dx, y, CZ + dz)) s.set(CX + dx, y, CZ + dz, state);
        }

        void set(int dx, int y, int dz, Block block) {
            set(dx, y, dz, block.defaultBlockState());
        }

        boolean mine(int dx, int dz) {
            return spot.has(CX + dx, F, CZ + dz);
        }

        boolean rail(int dx, int dz) {
            return line.cells().contains(new BlockPos(CX + dx, F, CZ + dz));
        }

        double roll(int dx, int y, int dz, int salt) {
            return s.roll(CX + dx, y, CZ + dz, salt);
        }
    }

    public static void paint(Sculpt s, RanchSites.Spot spot, int level) {
        Brush b = new Brush(s, spot, RailLine.of(level));
        clear(b);
        if (level == 1) garden(b);
        else meadowSide(b);
        bed(b);
        crossings(b, level);
        if (level >= 2) lineside(b, level);
        if (level == 2) halt(b);
        if (level >= 3) {
            station(b);
            tunnel(b, -1);
            tunnel(b, 1);
        }
        rails(b);
    }

    /** The rail on the cell of that number, joined to the one before it and the one after. */
    public static BlockState rail(List<BlockPos> cells, int i) {
        BlockPos at = cells.get(i);
        Direction from = toward(at, cells.get((i + cells.size() - 1) % cells.size())), to = toward(at, cells.get((i + 1) % cells.size()));
        boolean north = from == Direction.NORTH || to == Direction.NORTH, south = from == Direction.SOUTH || to == Direction.SOUTH;
        boolean east = from == Direction.EAST || to == Direction.EAST, west = from == Direction.WEST || to == Direction.WEST;
        RailShape shape = north && south ? RailShape.NORTH_SOUTH : east && west ? RailShape.EAST_WEST : south && east ? RailShape.SOUTH_EAST
                : south && west ? RailShape.SOUTH_WEST : north && west ? RailShape.NORTH_WEST : RailShape.NORTH_EAST;
        return Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, shape);
    }

    private static Direction toward(BlockPos from, BlockPos to) {
        return Direction.getNearest(to.getX() - from.getX(), 0, to.getZ() - from.getZ());
    }

    private static void rails(Brush b) {
        List<BlockPos> cells = b.line.cells();
        for (int i = 0; i < cells.size(); i++) b.set(cells.get(i).getX() - CX, F, cells.get(i).getZ() - CZ, rail(cells, i));
    }

    /** Grass and flowers go, up to as high as a tall tuft. */
    private static void clear(Brush b) {
        for (int x = -21; x <= 21; x++) for (int z = -21; z <= 21; z++) for (int y = F; y <= F + 1; y++) b.set(x, y, z, Sculpt.AIR);
    }

    /** Gravel and coarse dirt under the line with a timber tie on every second cell, and its edge lost in the grass. */
    private static void bed(Brush b) {
        List<BlockPos> cells = b.line.cells();
        for (int i = 0; i < cells.size(); i++) {
            int x = cells.get(i).getX() - CX, z = cells.get(i).getZ() - CZ;
            boolean tie = i % 2 == 0;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int nx = x + d.getStepX(), nz = z + d.getStepZ();
                if (!b.mine(nx, nz) || b.rail(nx, nz)) continue;
                double r = b.roll(nx, G, nz, 4101);
                // The ties stick out a little on one side or the other.
                if (tie && r < 0.35) b.set(nx, G, nz, Blocks.STRIPPED_DARK_OAK_WOOD);
                else if (r < 0.7) b.set(nx, G, nz, gravel(b.roll(nx, G, nz, 4102)));
            }
            b.set(x, G, z, tie ? Blocks.SPRUCE_PLANKS : gravel(b.roll(x, G, z, 4103)));
        }
    }

    private static Block gravel(double r) {
        return r < 0.45 ? Blocks.GRAVEL : r < 0.65 ? Blocks.ANDESITE : r < 0.85 ? Blocks.COARSE_DIRT : Blocks.STONE;
    }

    // ---- Where people cross -------------------------------------------------------------------------

    /** Whether people walk over the line here: the gate's path, the barn's door, the way to the house and the one down to the pond. */
    public static boolean crossing(int dx, int dz) {
        return dx <= -19 && Math.abs(dz) <= 3 || dx >= 15 && dx <= 17 && Math.abs(dz) <= 2 || dx >= 13 && dz >= -15 && dz <= -12 || dx >= 12 && dz >= 14 && dz <= 17;
    }

    private static void crossings(Brush b, int level) {
        // The oval of level 1 comes nowhere near a way.
        if (level < 2) return;
        for (int x = -21; x <= 21; x++) for (int z = -21; z <= 21; z++) {
            if (!b.mine(x, z) || !crossing(x, z)) continue;
            boolean edge = !crossing(x, z - 1) || !crossing(x, z + 1);
            b.set(x, G, z, edge ? Blocks.STRIPPED_SPRUCE_WOOD : b.roll(x, G, z, 4111) < 0.8 ? Blocks.SPRUCE_PLANKS : Blocks.STRIPPED_OAK_WOOD);
            for (int y = F; y <= F + 6; y++) b.set(x, y, z, Sculpt.AIR);
        }
        for (int[] at : new int[][] {{-19, -4}, {-19, 4}, {15, -3}, {15, 3}, {13, -16}, {17, -11}, {17, 12}, {11, 18}}) striped(b, at[0], at[1]);
    }

    /** A thin post in red and cream with a lantern on it. */
    private static void striped(Brush b, int x, int z) {
        b.set(x, F, z, Blocks.DIORITE_WALL);
        b.set(x, F + 1, z, Blocks.RED_NETHER_BRICK_WALL);
        b.set(x, F + 2, z, Blocks.DIORITE_WALL);
        b.set(x, F + 3, z, Blocks.LANTERN);
    }

    // ---- Level 1 --------------------------------------------------------------------------------

    /** Inside the oval: a hill, a pond, a water tower, a signal, and a bench and a board where the cart halts. */
    private static void garden(Brush b) {
        for (int x = -8; x <= 8; x++) for (int z = 16; z <= 18; z++) {
            double r = b.roll(x, G, z, 4121);
            b.set(x, G, z, r < 0.1 ? Blocks.COARSE_DIRT : r < 0.2 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK);
        }
        hill(b);
        pond(b, 1, 17);
        waterTower(b, -8, 17);
        signal(b, 0, 16, Direction.WEST);
        // Where one waits for the cart.
        b.set(-7, F, 16, stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH, false));
        b.set(-6, F, 16, stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH, false));
        stopBoard(b, -5, 16);
        b.set(-2, G, 18, Blocks.HAY_BLOCK);
        b.set(-2, F, 18, Blocks.BARREL);
        for (int[] at : new int[][] {{-1, 16, 0}, {2, 16, 1}, {-3, 18, 2}, {3, 18, 0}, {-6, 18, 1}}) flower(b, at[0], at[1], at[2]);
    }

    private static void hill(Brush b) {
        for (int x = 4; x <= 7; x++) for (int z = 16; z <= 18; z++) {
            int high = z == 16 ? x == 5 || x == 6 ? 1 : 0 : x == 5 || x == 6 ? 2 : 1;
            for (int y = 0; y < high; y++) b.set(x, F + y, z, y == high - 1 ? Blocks.GRASS_BLOCK : Blocks.DIRT);
            if (high == 0) b.set(x, F, z, x == 4 ? Blocks.ANDESITE : Blocks.MOSSY_COBBLESTONE);
        }
        bush(b, 5, F + 2, 18, Blocks.FLOWERING_AZALEA_LEAVES);
        bush(b, 6, F + 2, 17, Blocks.AZALEA_LEAVES);
        b.set(5, F + 2, 17, Blocks.OXEYE_DAISY);
        b.set(6, F + 2, 18, Blocks.POPPY);
        b.set(4, F + 1, 17, Blocks.DANDELION);
        b.set(7, F + 1, 17, Blocks.AZURE_BLUET);
        b.set(5, F + 1, 16, Blocks.POPPY);
        // A little tunnel mouth painted into its side, for the look of the thing.
        b.set(4, F, 17, Blocks.DARK_OAK_PLANKS);
        b.set(4, F, 18, Blocks.DARK_OAK_PLANKS);
    }

    /** One block of water, held by the ground all round, with a rim of stones and a lily on it. */
    private static void pond(Brush b, int x, int z) {
        b.set(x, G, z, Blocks.WATER);
        for (Direction d : Direction.Plane.HORIZONTAL) b.set(x + d.getStepX(), G, z + d.getStepZ(), d == Direction.WEST ? Blocks.SAND : Blocks.MOSSY_COBBLESTONE);
        b.set(x, F, z, Blocks.LILY_PAD);
    }

    /** A tank on stilts under a copper hat, with its spout folded up. */
    private static void waterTower(Brush b, int x, int z) {
        for (int dx = 0; dx <= 1; dx++) {
            b.set(x + dx, G, z, Blocks.STONE_BRICKS);
            b.set(x + dx, F, z, Blocks.SPRUCE_FENCE);
            b.set(x + dx, F + 1, z, Blocks.SPRUCE_FENCE);
            b.set(x + dx, F + 2, z, Blocks.STRIPPED_MANGROVE_WOOD);
            b.set(x + dx, F + 3, z, stairs(ROOF, dx == 0 ? Direction.EAST : Direction.WEST, false));
        }
        b.set(x, F + 2, z - 1, trapdoor(Blocks.MANGROVE_TRAPDOOR, Direction.NORTH));
        b.set(x, F + 2, z + 1, trapdoor(Blocks.MANGROVE_TRAPDOOR, Direction.SOUTH));
        b.set(x + 1, F + 4, z, Blocks.LIGHTNING_ROD);
    }

    /** A post with a red blade out to one side and a lantern on top. */
    private static void signal(Brush b, int x, int z, Direction side) {
        for (int y = F; y <= F + 2; y++) b.set(x, y, z, Blocks.NETHER_BRICK_FENCE);
        b.set(x + side.getStepX(), F + 2, z + side.getStepZ(), trapdoor(Blocks.MANGROVE_TRAPDOOR, side));
        b.set(x, F + 3, z, Blocks.LANTERN);
    }

    private static void stopBoard(Brush b, int x, int z) {
        striped(b, x, z);
    }

    // ---- Level 2 and up ----------------------------------------------------------------------------

    /** The oval's ground is a lawn again, with a bed of flowers along it. */
    private static void meadowSide(Brush b) {
        for (int x = -9; x <= 9; x++) for (int z = 15; z <= 18; z++) {
            double r = b.roll(x, G, z, 4131);
            b.set(x, G, z, r < 0.07 ? Blocks.COARSE_DIRT : r < 0.15 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK);
        }
    }

    /** What stands along the line: telegraph poles with their wire, signals, rocks and flowers, and hay. */
    private static void lineside(Brush b, int level) {
        // Along the north, outside of the rails.
        for (int x = -7; x <= 7; x++) {
            if (x % 7 == 0) pole(b, x, -21, Direction.Axis.X);
            else b.set(x, F + 3, -21, wire(Direction.Axis.X));
        }
        for (int side : new int[] {-1, 1}) {
            for (int z = 6; z <= 9; z++) {
                if (z == 6 || z == 9) pole(b, 17, side * z, Direction.Axis.Z);
                else b.set(17, F + 3, side * z, wire(Direction.Axis.Z));
            }
        }
        signal(b, -19, -6, Direction.EAST);
        signal(b, 17, -4, Direction.EAST);
        // A buffer of hay, where the line comes by the barn.
        b.set(17, F, 4, Blocks.HAY_BLOCK);
        b.set(17, F, 5, hay(Direction.Axis.Z));
        b.set(17, F + 1, 4, hay(Direction.Axis.X));
        b.set(-21, F, -7, Blocks.BARREL);
        b.set(-21, F, -8, Blocks.HAY_BLOCK);
        b.set(-21, F + 1, -8, Blocks.LANTERN);
        for (int x = -21; x <= 21; x++) for (int z = -21; z <= 21; z++) {
            // Beside the line, and not where the oval was: that has its own.
            if (!b.mine(x, z) || b.rail(x, z) || crossing(x, z) || Math.abs(x) <= 9 && z >= 15 && z <= 19 || !b.s.v.isAir(CX + x, F, CZ + z)) continue;
            double r = b.roll(x, F, z, 4132);
            if (r < 0.05) flower(b, x, z, (x + z & 7) % 3);
            else if (r < 0.08) b.set(x, F, z, Blocks.SHORT_GRASS);
            else if (r < 0.1) b.set(x, G, z, Blocks.MOSSY_COBBLESTONE);
        }
    }

    private static void pole(Brush b, int x, int z, Direction.Axis along) {
        for (int y = F; y <= F + 2; y++) b.set(x, y, z, Blocks.SPRUCE_FENCE);
        b.set(x, F + 3, z, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, along));
        BlockState insulator = Blocks.WHITE_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 2);
        b.set(x, F + 4, z, insulator);
    }

    private static BlockState wire(Direction.Axis along) {
        return Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, along);
    }

    private static BlockState hay(Direction.Axis along) {
        return Blocks.HAY_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, along);
    }

    private static void flower(Brush b, int x, int z, int which) {
        b.set(x, G, z, Blocks.GRASS_BLOCK);
        b.set(x, F, z, new Block[] {Blocks.POPPY, Blocks.OXEYE_DAISY, Blocks.DANDELION}[Math.floorMod(which, 3)]);
    }

    private static void bush(Brush b, int x, int y, int z, Block leaves) {
        b.set(x, y, z, leaves.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
    }

    private static BlockState trapdoor(Block block, Direction facing) {
        return block.defaultBlockState().setValue(TrapDoorBlock.FACING, facing).setValue(TrapDoorBlock.OPEN, true);
    }

    private static BlockState hanging() {
        return Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
    }

    // ---- The halt of level 2 ------------------------------------------------------------------------

    /** A plank platform flush with the ground and behind it a shelter with a bench, a clock and lanterns. */
    private static void halt(Brush b) {
        for (int x = -7; x <= 7; x++) b.set(x, G, 19, Math.abs(x) == 7 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.SPRUCE_PLANKS);
        for (int x = -6; x <= 6; x++) {
            b.set(x, G, 18, Blocks.STRIPPED_SPRUCE_WOOD);
            for (int z = 16; z <= 17; z++) b.set(x, G, z, (x + z & 1) == 0 ? Blocks.SPRUCE_PLANKS : Blocks.DARK_OAK_PLANKS);
        }
        // Six posts and a back wall of clay with cream over it.
        for (int x : new int[] {-5, 0, 5}) for (int z : new int[] {16, 18}) for (int y = F; y <= F + 2; y++) b.set(x, y, z, Blocks.STRIPPED_SPRUCE_LOG);
        for (int x = -4; x <= 4; x++) {
            if (x == 0) continue;
            b.set(x, F, 16, CLAY);
            b.set(x, F + 1, 16, Math.abs(x) == 2 ? Blocks.GLASS_PANE.defaultBlockState() : CREAM);
            b.set(x, F, 17, stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH, false));
        }
        // The roof: copper, low to the back and to the front, a ridge between.
        for (int x = -6; x <= 6; x++) {
            boolean trim = Math.abs(x) == 6;
            Block stair = trim ? Blocks.SMOOTH_QUARTZ_STAIRS : ROOF;
            b.set(x, F + 3, 16, stairs(stair, Direction.SOUTH, false));
            b.set(x, F + 3, 17, Blocks.SPRUCE_PLANKS);
            b.set(x, F + 4, 17, slab(trim ? Blocks.SMOOTH_QUARTZ_SLAB : ROOF_SLAB, false));
            b.set(x, F + 3, 18, stairs(stair, Direction.NORTH, false));
        }
        for (int x : new int[] {-3, 3}) b.set(x, F + 2, 17, hanging());
        clock(b, 0, F + 4, 18);
        // Churns, a barrel and a flower box at its ends.
        b.set(-7, F, 17, Blocks.CAULDRON);
        b.set(-7, F, 18, Blocks.CAULDRON);
        b.set(-8, F, 17, Blocks.BARREL);
        b.set(7, F, 18, Blocks.HAY_BLOCK);
        b.set(7, F, 17, Blocks.COMPOSTER);
        for (int x : new int[] {-9, 9}) lampPost(b, x, 18);
        for (int x = -9; x <= 9; x++) {
            if (Math.abs(x) < 7) continue;
            flower(b, x, 15, x);
        }
        for (int x = -6; x <= 6; x += 2) flower(b, x, 15, x / 2);
    }

    /** A clock in a cream box, its face to the platform. */
    private static void clock(Brush b, int x, int y, int z) {
        b.set(x, y, z, Blocks.TARGET);
        b.set(x, y, z + 1, Blocks.POLISHED_BLACKSTONE_BUTTON.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, net.minecraft.world.level.block.state.properties.AttachFace.WALL)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
    }

    private static void lampPost(Brush b, int x, int z) {
        b.set(x, F, z, Blocks.COBBLESTONE_WALL);
        b.set(x, F + 1, z, Blocks.SPRUCE_FENCE);
        b.set(x, F + 2, z, Blocks.SPRUCE_FENCE);
        b.set(x, F + 3, z, Blocks.LANTERN);
    }

    // ---- The station of level 3 ----------------------------------------------------------------------

    /** A clay and cream house with a green copper roof, open to the platform, and one can walk through it. */
    private static void station(Brush b) {
        for (int x = -8; x <= 8; x++) {
            for (int z = 15; z <= 17; z++) b.set(x, G, z, (x + z & 1) == 0 ? Blocks.SMOOTH_STONE : Blocks.POLISHED_ANDESITE);
            b.set(x, G, 18, Blocks.STONE_BRICKS);
            b.set(x, G, 19, Blocks.STONE_BRICKS);
            // Half a block up, where one gets on.
            if (Math.abs(x) <= 7) for (int z = 18; z <= 19; z++) b.set(x, F, z, slab(z == 19 ? Blocks.SMOOTH_SANDSTONE_SLAB : Blocks.BRICK_SLAB, false));
        }
        frontWall(b);
        sideWalls(b);
        // Columns and the beam over the platform's back.
        for (int x : new int[] {-8, -4, 4, 8}) {
            b.set(x, F, 18, Blocks.STRIPPED_SPRUCE_LOG);
            for (int y = F + 1; y <= F + 2; y++) b.set(x, y, 18, Blocks.STRIPPED_SPRUCE_LOG);
        }
        for (int x = -8; x <= 8; x++) b.set(x, F + 3, 18, Blocks.STRIPPED_MANGROVE_WOOD);
        roof(b);
        hall(b);
        frontGable(b);
    }

    private static void frontWall(Brush b) {
        for (int x = -8; x <= 8; x++) {
            boolean door = Math.abs(x) <= 1, post = Math.abs(x) == 8 || Math.abs(x) == 2 || Math.abs(x) == 5;
            for (int y = F; y <= F + 2; y++) {
                if (door) continue;
                BlockState wall = post ? Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState() : y == F ? CLAY : y == F + 1 && (Math.abs(x) == 3 || Math.abs(x) == 4 || Math.abs(x) == 6 || Math.abs(x) == 7)
                        ? Blocks.GLASS_PANE.defaultBlockState() : CREAM;
                b.set(x, y, 15, wall);
            }
            b.set(x, F + 3, 15, Blocks.STRIPPED_MANGROVE_WOOD);
        }
        // The door's arch.
        for (int side : new int[] {-1, 1}) b.set(side, F + 2, 15, stairs(Blocks.SMOOTH_QUARTZ_STAIRS, side < 0 ? Direction.WEST : Direction.EAST, true));
    }

    private static void sideWalls(Brush b) {
        for (int side : new int[] {-1, 1}) {
            int x = side * 8;
            for (int y = F; y <= F + 2; y++) {
                b.set(x, y, 15, Blocks.STRIPPED_SPRUCE_LOG);
                // The way through, two wide.
                for (int z = 16; z <= 17; z++) b.set(x, y, z, y < F + 2 ? Sculpt.AIR : Blocks.STRIPPED_MANGROVE_WOOD.defaultBlockState());
            }
            for (int z = 16; z <= 17; z++) b.set(x, F + 3, z, Blocks.STRIPPED_MANGROVE_WOOD);
            b.set(x, F + 3, 15, Blocks.STRIPPED_MANGROVE_WOOD);
            // Boxes of flowers outside, at the corners.
            for (int z = 15; z <= 18; z += 3) {
                b.set(side * 9, F, z, Blocks.COMPOSTER);
                b.set(side * 9, F + 1, z, z == 15 ? Blocks.POTTED_POPPY : Blocks.POTTED_OXEYE_DAISY);
            }
        }
    }

    /** A gable along the whole length, its ends filled in cream with a round window of glass. */
    private static void roof(Brush b) {
        for (int x = -9; x <= 9; x++) {
            boolean trim = Math.abs(x) == 9;
            // A rib of older copper every few tiles, so it isn't one green sheet.
            Block stair = trim ? Blocks.SMOOTH_QUARTZ_STAIRS : Math.floorMod(x, 4) == 2 ? Blocks.WAXED_WEATHERED_CUT_COPPER_STAIRS : ROOF;
            b.set(x, F + 4, 15, stairs(stair, Direction.SOUTH, false));
            b.set(x, F + 4, 19, stairs(stair, Direction.NORTH, false));
            b.set(x, F + 5, 16, stairs(stair, Direction.SOUTH, false));
            b.set(x, F + 5, 18, stairs(stair, Direction.NORTH, false));
            b.set(x, F + 5, 17, trim ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState());
            b.set(x, F + 6, 17, slab(trim ? Blocks.SMOOTH_QUARTZ_SLAB : ROOF_SLAB, false));
            // Over the hall a tie beam, from which the lanterns hang.
            if (Math.abs(x) < 8) b.set(x, F + 4, 17, Blocks.STRIPPED_SPRUCE_WOOD);
        }
        for (int x : new int[] {-6, 6}) b.set(x, F + 6, 16, Blocks.BRICK_WALL);
        b.set(-3, F + 6, 17, Blocks.LIGHTNING_ROD);
        for (int side : new int[] {-1, 1}) {
            for (int z = 16; z <= 18; z++) b.set(side * 8, F + 4, z, z == 17 ? Blocks.GLASS_PANE.defaultBlockState() : CREAM);
            // Under the eaves, a brace at each corner.
            b.set(side * 9, F + 3, 15, stairs(Blocks.SPRUCE_STAIRS, side < 0 ? Direction.EAST : Direction.WEST, true));
            b.set(side * 9, F + 3, 18, stairs(Blocks.SPRUCE_STAIRS, side < 0 ? Direction.EAST : Direction.WEST, true));
        }
    }

    /** Ticket window, benches and lanterns, and nothing in the way from end to end. */
    private static void hall(Brush b) {
        for (int x = 4; x <= 5; x++) {
            b.set(x, F, 17, Blocks.STRIPPED_SPRUCE_WOOD);
            b.set(x, F + 2, 17, trapdoor(Blocks.MANGROVE_TRAPDOOR, Direction.NORTH));
        }
        b.set(4, F + 1, 17, Blocks.IRON_BARS);
        b.set(5, F + 1, 17, Blocks.LANTERN);
        for (int x : new int[] {-6, -5, -4, 2, 3}) b.set(x, F, 16, stairs(Blocks.MANGROVE_STAIRS, Direction.NORTH, false));
        for (int x : new int[] {-5, 0, 5}) b.set(x, F + 3, 17, hanging());
        for (int x : new int[] {-6, -2, 2, 6}) b.set(x, F + 3, 19, hanging());
        clock(b, 0, F + 3, 19);
    }

    /** Over the door, to the meadow: a gable of its own with a carved stone in it. */
    private static void frontGable(Brush b) {
        for (int x = -2; x <= 2; x++) b.set(x, F + 4, 15, Math.abs(x) == 2 ? stairs(Blocks.SMOOTH_QUARTZ_STAIRS, x < 0 ? Direction.EAST : Direction.WEST, false) : CREAM);
        for (int x = -1; x <= 1; x++) b.set(x, F + 5, 15, Math.abs(x) == 1 ? stairs(Blocks.SMOOTH_QUARTZ_STAIRS, x < 0 ? Direction.EAST : Direction.WEST, false) : Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
        b.set(0, F + 6, 15, slab(ROOF_SLAB, false));
        b.set(0, F + 4, 15, Blocks.TARGET);
    }

    // ---- The tunnels --------------------------------------------------------------------------------

    /**
     * A grassy hump over one of the slanted sides, with a stone portal at each end. The belt is three wide there and the cars take all of
     * it up to their heads, so the roof sits on a wall on the outer side only, and the inner side is open like a mountain gallery.
     *
     * @param south 1 for the tunnel in the south-west, -1 for the one in the north-west
     */
    private static void tunnel(Brush b, int south) {
        for (Column c : columns(south)) {
            if (!b.mine(c.x, c.z)) continue;
            if (c.out == 29) b.set(c.x, G, c.z, Blocks.MOSSY_COBBLESTONE);
            roof(b, c);
        }
        walls(south).forEach((at, state) -> b.set(at.getX() - CX, at.getY(), at.getZ() - CZ, state));
    }

    /** One column of a tunnel: {@code out} is how far out from the middle, 27 to 29, both offsets added. */
    private record Column(int x, int z, int out, boolean mouth) {}

    private static List<Column> columns(int south) {
        // The mouths, measured along the diagonal, as PlaySpots has them.
        double from = south > 0 ? -7.1 : -5.1, to = south > 0 ? 5.8 : 7.9;
        List<Column> out = new ArrayList<>();
        for (int x = -21; x <= -5; x++) for (int depth = 3; depth <= 21; depth++) {
            int z = depth * south, far = depth - x;
            double along = south > 0 ? x + z + 1 : x - z;
            if (far < 27 || far > 29 || along < from - 0.5 || along > to + 0.5) continue;
            out.add(new Column(x, z, far, along < from + 1 || along > to - 1));
        }
        return out;
    }

    /**
     * The outer wall of a tunnel, in level coordinates. Its arms reach outwards only, so it closes the side without standing in the cars' way.
     * The game unjoins walls when a rail beside them is put down, so {@code Rail.lay} asks for them again.
     */
    private static Map<BlockPos, BlockState> walls(int south) {
        Map<BlockPos, BlockState> out = new LinkedHashMap<>();
        for (Column c : columns(south)) {
            if (c.out != 29) continue;
            Block stone = c.mouth ? Blocks.STONE_BRICK_WALL : Math.floorMod(c.x, 3) == 0 ? Blocks.COBBLESTONE_WALL : Blocks.MOSSY_STONE_BRICK_WALL;
            BlockState wall = stone.defaultBlockState().setValue(WallBlock.WEST_WALL, WallSide.TALL)
                    .setValue(south > 0 ? WallBlock.SOUTH_WALL : WallBlock.NORTH_WALL, WallSide.TALL);
            // A lantern now and then in place of the top course.
            boolean lamp = !c.mouth && Math.floorMod(c.x, 3) == 1;
            for (int y = F; y <= F + 2; y++) out.put(new BlockPos(CX + c.x, y, CZ + c.z), lamp && y == F + 2 ? hanging() : wall);
        }
        return out;
    }

    /** The walls of both tunnels at level 3, for whoever puts the rails down. */
    public static Map<BlockPos, BlockState> tunnelWalls() {
        Map<BlockPos, BlockState> out = walls(1);
        out.putAll(walls(-1));
        return out;
    }

    private static void roof(Brush b, Column c) {
        int x = c.x, z = c.z, out = c.out;
        double r = b.roll(x, F + 4, z, 4141);
        if (c.mouth) {
            b.set(x, F + 3, z, out == 28 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : stairs(Blocks.STONE_BRICK_STAIRS, out == 27 ? Direction.SOUTH : Direction.NORTH, true));
            b.set(x, F + 4, z, Blocks.STONE_BRICKS.defaultBlockState());
            b.set(x, F + 5, z, out == 28 ? Blocks.STONE_BRICKS.defaultBlockState() : slab(Blocks.STONE_BRICK_SLAB, false));
            if (out == 28) b.set(x, F + 6, z, Blocks.LANTERN);
            return;
        }
        // The lining, ribbed with dark timber, and at the edges logs that hold the earth.
        boolean rib = Math.floorMod(x + z, 3) == 0;
        b.set(x, F + 3, z, out == 28 ? (rib ? Blocks.STRIPPED_DARK_OAK_WOOD : Blocks.SPRUCE_PLANKS).defaultBlockState()
                : Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, out == 27 ? Direction.Axis.X : Direction.Axis.Z));
        if (out == 28) {
            b.set(x, F + 4, z, r < 0.25 ? Blocks.MOSSY_COBBLESTONE : Blocks.DIRT);
            b.set(x, F + 5, z, r < 0.2 ? Blocks.ANDESITE : Blocks.GRASS_BLOCK);
            if (r > 0.75) bush(b, x, F + 6, z, r > 0.88 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES);
            else if (r > 0.45 && r < 0.65) b.set(x, F + 6, z, r < 0.55 ? Blocks.POPPY : Blocks.OXEYE_DAISY);
        } else {
            b.set(x, F + 4, z, r < 0.2 ? Blocks.ANDESITE : r < 0.35 ? Blocks.MOSSY_COBBLESTONE : Blocks.GRASS_BLOCK);
            if (r > 0.82) bush(b, x, F + 5, z, Blocks.SPRUCE_LEAVES);
            else if (r > 0.6 && r < 0.7) b.set(x, F + 5, z, Blocks.DANDELION);
            else if (r > 0.7 && r < 0.78) b.set(x, F + 5, z, Blocks.MOSS_CARPET);
        }
    }
}
