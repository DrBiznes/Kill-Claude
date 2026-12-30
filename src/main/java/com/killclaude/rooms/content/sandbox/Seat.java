package com.killclaude.rooms.content.sandbox;

import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Beach;
import com.killclaude.rooms.zip.ZipLine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;

/**
 * The seat: the board across the north-east corner of the frame, just over the height of the sand turtle's back where it stops beside it, so that
 * only its riders get up (docs/layers/sandbox/TURTLE.md §3). On it stands the Challenge of the Mountain, and a lifeguard's tower with a
 * zipline down towards the castle. It is part of the frame and not of a plot, so it is there in every map.
 */
public final class Seat {
    private Seat() {}

    /** A column is under the board when x - z is at least this: a long edge 4.4 to 5 from the turtle's line. */
    static final int EDGE = 257;
    /**
     * Top block of the board. Its lip is an upper slab of this block: 6 over the sand of the lane at its stop, a short step up from
     * the turtle's back (5.2 over it at rest), and clear of its head as it nods round the bend. Further in it is a whole block.
     */
    public static final int TOP = Sandbox.BEACH + 16;
    /** The thin lip over the turtle, as far in as this: further in the board is three thick. */
    private static final int LIP = EDGE + 6;
    /** Where the zipline leaves from, up on the tower, and where it puts people down: between the bed and the wide spot. */
    private static final int TOWER_X = 126, TOWER_Z = -142, TOWER_FEET = Sandbox.BEACH + 32, LAND_X = 22, LAND_Z = -45;

    public static boolean holds(int x, int z) {
        return x <= Sandbox.FRAME && z >= -Sandbox.FRAME && x - z >= EDGE;
    }

    /** How far into the board a column is, in blocks, square to its edge. Negative outside. */
    public static double depth(int x, int z) {
        return (x - z - EDGE) / Math.sqrt(2);
    }

    /**
     * The land under and round the board ({@code height} is what it would be): a drop below it, and nothing near its edge or by the
     * boards beyond its ends that anybody could jump or kick up from.
     */
    static double hollow(int x, int z, double height) {
        double d = depth(x, z), h = height;
        // The lane's sand (top block 70) is the highest ground anywhere near: nothing within a jump's reach, however long.
        if (x - z >= EDGE - 24) h = Math.min(h, Sandbox.BEACH + 10);
        if (x - z >= EDGE && z >= -Sandbox.FRAME && x <= Sandbox.FRAME) h = Math.min(h, Math.max(Sandbox.BEACH + 1, Sandbox.BEACH + 9.5 - 1.4 * d));
        // By the boards beyond either end a wall kick would do it from the lane: it is lower there.
        if (nearEnd(x, z)) h = Math.min(h, Sandbox.BEACH + 4);
        return h;
    }

    /** Whether this is beside the frame near one of the two ends of the board's edge. */
    static boolean nearEnd(int x, int z) {
        boolean east = x >= Sandbox.FRAME - 8 && z <= -Sandbox.FRAME + 49 && z >= -Sandbox.FRAME + 25;
        boolean north = z <= -Sandbox.FRAME + 8 && x >= Sandbox.FRAME - 49 && x <= Sandbox.FRAME - 25;
        return east || north;
    }

    /** Where someone steps onto it from the turtle, and where its bell stands. */
    static BlockPos step() {
        return new BlockPos(128, TOP + 1, -131);
    }

    static BlockPos bell() {
        return new BlockPos(136, TOP + 1, -129);
    }

    static void build(Site site, Sculpt s) {
        for (int x = Sandbox.FRAME - 60; x <= Sandbox.FRAME; x++) {
            for (int z = -Sandbox.FRAME; z <= -Sandbox.FRAME + 60; z++) {
                if (!holds(x, z)) continue;
                int in = x - z - EDGE;
                if (in < LIP - EDGE) {
                    // Half a block thick over the turtle: a darker rim and planks behind.
                    s.set(x, TOP, z, (in < 3 ? Blocks.SPRUCE_SLAB : Blocks.ACACIA_SLAB).defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
                } else {
                    for (int y = TOP - 2; y <= TOP; y++) s.box(x, y, z, x, y, z, Beach.BOARD);
                }
                // Over the board nothing but what is built on it.
                s.clear(x, TOP + 1, z, x, TOP + 8, z);
            }
        }
        tower(site, s);
        // The turtle is the way up: the lane beside it, to where one steps across.
        BlockPos up = step();
        site.route(121, Sandbox.BEACH + 11, -122, up.getX(), up.getY(), up.getZ());
        Vec3 eye = new Vec3(84, 108, -88);
        site.camera("seat", eye.x, eye.y, eye.z, 128, TOP, -127);
        site.camera("seat_from_lane", 108, Sandbox.BEACH + 13, -112, 132, TOP, -132);
    }

    /** A lifeguard's tower, to hang the line from high enough to pass over the turtle. */
    private static void tower(Site site, Sculpt s) {
        int x = TOWER_X, z = TOWER_Z, floor = TOWER_FEET - 1;
        for (int y = TOP + 1; y < floor; y++) {
            s.set(x, y, z, Blocks.STRIPPED_ACACIA_LOG);
            s.set(x, y, z + 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
        }
        s.box(x - 3, floor, z - 3, x + 3, floor, z + 3, Blocks.ACACIA_PLANKS.defaultBlockState());
        s.set(x, floor, z + 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
        s.set(x, floor, z, Blocks.STRIPPED_ACACIA_LOG.defaultBlockState());
        // Legs at its corners, a rail, and a flag that can be seen from the lane.
        for (int dx : new int[] {-3, 3}) for (int dz : new int[] {-3, 3}) {
            s.box(x + dx, TOP + 1, z + dz, x + dx, floor - 1, z + dz, Blocks.ACACIA_FENCE);
            s.box(x + dx, floor + 1, z + dz, x + dx, floor + 1, z + dz, Blocks.ACACIA_FENCE);
        }
        for (int k = -3; k <= 3; k++) {
            if (Math.abs(k) == 3) continue;
            s.set(x + k, floor + 1, z - 3, Blocks.ACACIA_FENCE);
            s.set(x + 3, floor + 1, z + k, Blocks.ACACIA_FENCE);
        }
        Massing.flag(s, x + 3, floor + 2, z - 3, 8, 6, Blocks.ORANGE_WOOL);
        // Down to the ground between the bed and the wide spot, past the south lane well over the turtle's back.
        BlockPos from = new BlockPos(x - 3, TOWER_FEET, z + 3);
        BlockPos to = new BlockPos(LAND_X, s.top(LAND_X, LAND_Z, 90, 40) + 1, LAND_Z);
        ZipLine.build(site, s, from, to, Blocks.STRIPPED_ACACIA_WOOD);
        site.route(from.getX() + 1, from.getY(), from.getZ(), to.getX() + 1, to.getY(), to.getZ());
        site.camera("seat_line", 5, 108, -30, 85, 74, -100);
    }
}
