package com.killclaude.world.tube;

import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.IntBinaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.Vec3;

/**
 * The part of the tubes that is blocks: a small mail room round the cabin at every stop, and the posts under the pipes. The
 * cabin, the map on the back wall and the lamps on the racks are drawn by the client.
 *
 * <p>Places are counted as somebody sees them who looks at the map: so many to their right, so many towards them.
 */
public final class TubeStation {
    private TubeStation() {}

    /** From the middle to the walls: a station is seven blocks each way. */
    private static final int WALL = 3;
    /** How high the wall with the map is, and where the roof begins. */
    private static final int HIGH = 4;
    /** The map: how wide and high it is, and how high its middle hangs. */
    public static final double WIDE = 4.7, TALL = 2.7, MIDDLE = 2;
    /** The stop whose name has a letter too many on the map, where things are slightly off. No station's own map leaves it out but its own. */
    private static final int MISSPELLED = 4;
    /** Blocks of pipe between two posts, and the least from a post to a station's ball. */
    private static final double POSTS = 18, FREE = 7;

    /** The middle of the map, a finger's width before the wall. */
    public static Vec3 map(TubeNet.Stop stop) {
        return stop.at(0, 0.56 - WALL).add(0, MIDDLE, 0);
    }

    /** Where the mailman waits: beside the door, out of everybody's way. */
    static Vec3 beside(TubeNet.Stop stop) {
        return stop.at(-2, 2);
    }

    /** The boxes with lamps on them, on the right of the cabin. Each looks at it. A station in a house has none. */
    public static List<BlockPos> racks(TubeNet.Stop stop) {
        List<BlockPos> out = new ArrayList<>();
        if (!stop.roof()) return out;
        for (int front = -2; front <= -1; front++) for (int y = 0; y < 3; y++) out.add(BlockPos.containing(stop.at(WALL, front)).above(y));
        return out;
    }

    /** What a stop is called on the map: the key of its name, and with {@code .2} after it of the line below. */
    public static String name(TubeNet net, int stop) {
        return "killclaude.tube.to." + net.stops().get(stop).id() + (net.wrong() && stop == MISSPELLED ? "_off" : "");
    }

    /** Everything for one stop, within three blocks of its middle. The ground under it must stand already. */
    public static void build(Sculpt s, TubeNet net, int index) {
        TubeNet.Stop stop = net.stops().get(index);
        Direction front = stop.faces(), right = front.getCounterClockWise(), left = right.getOpposite();
        for (int r = -WALL; r <= WALL; r++) for (int f = -WALL; f <= WALL; f++) {
            int d = Math.max(Math.abs(r), Math.abs(f));
            // Inside a house its own floor runs up to the copper.
            if (d <= 1 || stop.roof()) set(s, stop, r, -1, f, d == 0 ? Blocks.WAXED_COPPER_GRATE : d == 1 ? Blocks.WAXED_CUT_COPPER : d == 2 ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS);
            if (d < WALL || stop.roof()) for (int y = 0; y < HIGH; y++) set(s, stop, r, y, f, Sculpt.AIR);
        }
        // The back wall, which the map covers.
        for (int r = 1 - WALL; r < WALL; r++) for (int y = 0; y < HIGH; y++) set(s, stop, r, y, -WALL, Blocks.WAXED_CUT_COPPER);
        for (int side : new int[] {-WALL, WALL}) {
            for (int y = 0; y < HIGH; y++) set(s, stop, side, y, -WALL, Blocks.STRIPPED_SPRUCE_LOG);
            if (!stop.roof()) continue;
            for (int f = -2; f <= -1; f++) for (int y = 0; y < 3; y++) set(s, stop, side, y, f, side > 0 ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : hole(f + y, right));
            // Slabs on top of the shelf and the racks, or they look sawn off.
            for (int f = -2; f <= -1; f++) set(s, stop, side, 3, f, Blocks.SPRUCE_SLAB);
        }
        // Beside the cabin: parcels, and nobody walks through its glass.
        for (int side : new int[] {-2, 2}) for (int f = -2; f <= 1; f++) for (int y = 0; y < 3; y++) set(s, stop, side, y, f, Blocks.BARRIER);
        for (int r = -1; r <= 1; r++) for (int y = 0; y < 3; y++) set(s, stop, r, y, -2, Blocks.BARRIER);
        set(s, stop, -2, 0, 1, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        set(s, stop, -2, 0, 0, Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, front));
        set(s, stop, 2, 0, 1, Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, front));
        if (stop.roof()) roof(s, stop, front, left);
    }

    /** Pigeonholes, every third one a drawer. */
    private static BlockState hole(int n, Direction faces) {
        return Math.floorMod(n, 3) == 0 ? Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, faces)
                : Blocks.CHISELED_BOOKSHELF.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, faces)
                        .setValue(BlockStateProperties.CHISELED_BOOKSHELF_SLOT_0_OCCUPIED, true).setValue(BlockStateProperties.CHISELED_BOOKSHELF_SLOT_2_OCCUPIED, n % 2 == 0)
                        .setValue(BlockStateProperties.CHISELED_BOOKSHELF_SLOT_4_OCCUPIED, true).setValue(BlockStateProperties.CHISELED_BOOKSHELF_SLOT_5_OCCUPIED, n % 2 != 0);
    }

    /** Copper on two posts and the back wall, with a hole that the pipe fills. */
    private static void roof(Sculpt s, TubeNet.Stop stop, Direction front, Direction left) {
        for (int side : new int[] {-WALL, WALL}) for (int y = 0; y < HIGH; y++) set(s, stop, side, y, WALL, Blocks.STRIPPED_SPRUCE_LOG);
        for (int r = -WALL; r <= WALL; r++) for (int f = -WALL; f <= WALL; f++) {
            int d = Math.max(Math.abs(r), Math.abs(f));
            if (d < 2) continue;
            if (d == 2) {
                set(s, stop, r, HIGH, f, Blocks.WAXED_CUT_COPPER);
                set(s, stop, r, HIGH + 1, f, Blocks.WAXED_CUT_COPPER_SLAB);
                continue;
            }
            boolean corner = Math.abs(r) == WALL && Math.abs(f) == WALL;
            // Stairs climb towards the pipe.
            Direction up = Math.abs(f) == WALL ? f > 0 ? front.getOpposite() : front : r > 0 ? left : left.getOpposite();
            set(s, stop, r, HIGH, f, corner ? Blocks.WAXED_CUT_COPPER_SLAB.defaultBlockState()
                    : Blocks.WAXED_CUT_COPPER_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, up).setValue(BlockStateProperties.HALF, Half.BOTTOM));
        }
        for (int side : new int[] {-2, 2}) set(s, stop, side, HIGH - 1, 2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    private static void set(Sculpt s, TubeNet.Stop stop, int right, int up, int front, Block block) {
        set(s, stop, right, up, front, block.defaultBlockState());
    }

    private static void set(Sculpt s, TubeNet.Stop stop, int right, int up, int front, BlockState state) {
        BlockPos at = BlockPos.containing(stop.at(right, front)).above(up);
        s.set(at.getX(), at.getY(), at.getZ(), state);
    }

    /**
     * Posts under every pipe, from the ground to just below the glass.
     *
     * @param ground the highest block of the ground in a column
     * @param free   whether a post may stand there
     */
    public static void posts(Sculpt s, TubeNet net, IntBinaryOperator ground, BiPredicate<Integer, Integer> free) {
        for (TubeNet.Line line : net.lines()) {
            TubePath pipe = TubePath.pipe(net, line);
            for (double at : posts(pipe)) {
                Vec3 p = pipe.at(at);
                int x = (int) Math.floor(p.x), z = (int) Math.floor(p.z), top = postTop(p);
                if (!free.test(x, z)) continue;
                for (int y = ground.applyAsInt(x, z) + 1; y <= top; y++) {
                    if (y == top) s.set(x, y, z, Blocks.WAXED_CUT_COPPER);
                    else s.set(x, y, z, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
                }
            }
        }
    }

    /** How far along a pipe its posts stand. Whether one is really there, the ground decides. */
    public static double[] posts(TubePath pipe) {
        double room = pipe.length - 2 * FREE;
        int n = Math.max(1, (int) Math.round(room / POSTS));
        double[] out = new double[n];
        // On the middle of a block column as nearly as the pipe allows, so that the clamp sits on the post.
        for (int i = 0; i < n; i++) {
            double about = FREE + room * (i + 0.5) / n, best = about, off = 9;
            for (double at = about - 3; at <= about + 3; at += 0.1) {
                Vec3 p = pipe.at(at);
                double d = Math.max(Math.abs(p.x - Math.floor(p.x) - 0.5), Math.abs(p.z - Math.floor(p.z) - 0.5));
                if (d < off - 1e-6) {
                    off = d;
                    best = at;
                }
            }
            out[i] = best;
        }
        return out;
    }

    /** The highest block of the post under this point of a pipe. */
    public static int postTop(Vec3 pipe) {
        return (int) Math.floor(pipe.y - TubeNet.RADIUS - 0.25) - 1;
    }
}
