package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * The PvP arena behind the practice range (docs/HUB.md §2b): a ring sunk two blocks into the meadow with a low fence on its
 * rim, an arch with steps down in the south, a scoreboard on the north side and a bench to watch from.
 *
 * <p>Who is in it, who may hit whom and what the board says is {@code world/hub/arena}'s.
 */
public final class HubArena {
    private static final Plot PLOT = Homestead.plot("spare_east");
    private static final int G = PLOT.y(), F = G + 1, CX = PLOT.x(), CZ = PLOT.z();
    /** Out to here the floor is two blocks down. */
    private static final double PIT = 6.5;
    /** The board's wall. */
    private static final int WALL_Z = CZ - 10;

    /** The middle of the ring's floor, where feet are. */
    public static final Vec3 MIDDLE = new Vec3(CX + 0.5, G - 1, CZ + 0.5);
    /** Nearer the middle than this and no higher than the meadow, you are in. */
    public static final double IN = PIT - 0.3;
    /** Further than this, you have stepped out. Past the fence. */
    public static final double OUT = PIT + 1.6;
    /** The meadow's height, where feet are. */
    public static final double RIM = F;
    /** A score stays while its player is this near. */
    public static final double GROUNDS = PLOT.radius() + 6;
    /** Where whoever was beaten stands again: before the arch, looking in. */
    public static final Vec3 ARCH = new Vec3(CX + 0.5, F, CZ + 10.5);
    public static final float ARCH_YAW = 180;
    /** On the arch's left post: kits only, or what you took at the range too. */
    public static final BlockPos LEVER = new BlockPos(CX - 2, F + 1, CZ + 10);
    /** The foot of the board's writing, in the middle. It faces south. */
    public static final Vec3 BOARD = new Vec3(CX + 0.5, F + 1.5, WALL_Z + 1.05);

    private HubArena() {}

    static void build(Site site, boolean before) {
        Sculpt s = site.sculpt;
        ring(s);
        steps(s);
        board(s);
        // To watch from. In the wrong version it looks at the meadow.
        Lodge.bench(s, CX + 10, F, CZ, before ? Direction.EAST : Direction.WEST);
        s.set(CX + 10, F, CZ + 3, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        s.set(CX + 10, F, CZ - 3, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
        s.set(CX + 10, F + 1, CZ + 3, Blocks.WHITE_CARPET);
        Lodge.path(s, CX + 0.5, CZ + 12.5, CX + 0.5, CZ + 9.5, G, 2.4);
        Lodge.lawn(s, PLOT, (x, z) -> Math.hypot(x - CX, z - CZ) <= PIT + 1.5 || Math.abs(x - CX) <= 2 && z > CZ);
        site.camera("arena_out", CX - 11, F + 10, CZ + 15, CX + 1, F - 1, CZ - 2).camera("arena_in", CX + 0.5, F + 0.7, CZ + 11.5, CX + 0.5, F + 1.5, CZ - 10)
                .camera("arena_bench", CX + 9.5, F + 1.7, CZ + 0.5, CX - 2, F - 1, CZ - 3);
    }

    private static boolean pit(int x, int z) {
        return Math.hypot(x - CX, z - CZ) <= PIT;
    }

    /** On the steps down, which cut through the rim. */
    private static boolean way(int x, int z) {
        return Math.abs(x - CX) <= 1 && z > CZ;
    }

    private static void ring(Sculpt s) {
        Mix earth = Mix.patches(Blocks.COARSE_DIRT, 4, Blocks.PACKED_MUD, 2, Blocks.ROOTED_DIRT, 1, Blocks.COARSE_DIRT, 2);
        for (int x = CX - 8; x <= CX + 8; x++) {
            for (int z = CZ - 8; z <= CZ + 8; z++) {
                if (pit(x, z)) {
                    s.box(x, G - 4, z, x, G - 3, z, Blocks.DIRT);
                    s.set(x, G - 2, z, earth);
                    s.box(x, G - 1, z, x, F + 3, z, Blocks.AIR);
                    continue;
                }
                boolean rim = false;
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) rim |= pit(x + dx, z + dz);
                if (!rim) continue;
                s.box(x, G - 2, z, x, G, z, Lodge.FOOT);
                if (way(x, z)) continue;
                boolean post = Math.floorMod(x * 7 + z * 3, 5) == 0;
                s.set(x, F, z, post ? Blocks.SPRUCE_LOG : Blocks.SPRUCE_FENCE);
                if (post && Math.floorMod(x + z, 2) == 0) s.set(x, F + 1, z, Blocks.LANTERN);
            }
        }
        // A line across the middle, and a mark to start from on either side.
        for (int x = CX - 5; x <= CX + 5; x++) if (x != CX) s.set(x, G - 2, CZ, Blocks.STONE_BRICKS);
        for (int side : new int[] {-1, 1}) s.set(CX, G - 2, CZ + side * 4, Blocks.WAXED_CUT_COPPER);
    }

    private static void steps(Sculpt s) {
        for (int x = CX - 1; x <= CX + 1; x++) {
            s.box(x, G - 2, CZ + 7, x, G - 2, CZ + 8, Lodge.FOOT);
            s.box(x, G - 1, CZ + 7, x, F + 3, CZ + 8, Blocks.AIR);
            s.set(x, G - 1, CZ + 7, stairs(Blocks.COBBLESTONE_STAIRS, Direction.SOUTH, false));
            s.set(x, G - 1, CZ + 8, Lodge.FOOT);
            s.set(x, G, CZ + 8, stairs(Blocks.COBBLESTONE_STAIRS, Direction.SOUTH, false));
        }
        for (int side : new int[] {-1, 1}) {
            // Walls beside the steps, so that the rim holds.
            s.box(CX + side * 2, G - 2, CZ + 7, CX + side * 2, G, CZ + 8, Lodge.FOOT);
            s.box(CX + side * 2, F, CZ + 9, CX + side * 2, F + 3, CZ + 9, Lodge.POST);
            s.set(CX + side * 2, F, CZ + 8, Blocks.SPRUCE_FENCE);
        }
        s.box(CX - 3, F + 4, CZ + 9, CX + 3, F + 4, CZ + 9, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        for (int side : new int[] {-1, 1}) s.set(CX + side, F + 5, CZ + 9, side < 0 ? Blocks.ORANGE_WOOL : Blocks.WHITE_WOOL);
        s.set(CX, F + 5, CZ + 9, Blocks.SPRUCE_SLAB);
        Lodge.hang(s, CX, F + 3, CZ + 9, 0);
        s.set(LEVER.getX(), LEVER.getY(), LEVER.getZ(), Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, net.minecraft.world.level.block.state.properties.AttachFace.WALL).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        s.wallSign(CX + 2, F + 1, CZ + 10, Direction.SOUTH, "killclaude.hub.sign.arena", 4);
    }

    /** Dark boards between two posts under a small roof, to write the score on. */
    private static void board(Sculpt s) {
        s.box(CX - 4, G, WALL_Z, CX + 4, G, WALL_Z, Lodge.FOOT);
        s.box(CX - 3, F, WALL_Z, CX + 3, F, WALL_Z, Lodge.FOOT);
        s.box(CX - 3, F + 1, WALL_Z, CX + 3, F + 4, WALL_Z, Blocks.DARK_OAK_PLANKS);
        for (int side : new int[] {-1, 1}) s.box(CX + side * 4, F, WALL_Z, CX + side * 4, F + 4, WALL_Z, Lodge.POST);
        for (int x = CX - 5; x <= CX + 5; x++) {
            s.set(x, F + 5, WALL_Z, Blocks.SPRUCE_SLAB);
            s.set(x, F + 5, WALL_Z + 1, stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH, false));
        }
        for (int side : new int[] {-1, 1}) s.set(CX + side * 4, F + 4, WALL_Z + 1, Lodge.HANGING);
    }
}
