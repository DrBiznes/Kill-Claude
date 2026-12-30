package com.killclaude.physics.turtle;

import com.killclaude.physics.yacht.Rut;
import com.killclaude.rooms.chest.ChestBlock;
import com.killclaude.rooms.chest.ChestKind;
import com.killclaude.rooms.chest.ChestModule;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.Vec3;

/**
 * What the turtle is built of. Its own coordinates: 0 0 0 is the middle of its belly's lowest layer, z+ its head, y up. The shell is
 * 17 wide, 23 long and 5 high, in steps of one, with stairs up both sides and the back.
 */
public final class TurtleShape {
    private TurtleShape() {}

    /** Half the width and length of each layer of the shell, and how square it is. */
    private static final double[] WIDE = {8.5, 7.5, 6.5, 5.4, 3.6}, LONG = {11.5, 10.5, 8.8, 7.0, 4.6}, SQUARE = {2.5, 2.5, 2.5, 3, 12};
    /** Where the flat top is, 7 by 9: people stand there. */
    public static final int TOP = 5;
    /** Where the chest stands: towards the head, looking back at whoever is up there. */
    public static final BlockPos CHEST = new BlockPos(0, TOP, 2);
    public static final Direction CHEST_LOOKS = Direction.NORTH;
    /** In the free part of the top. */
    public static final Vec3 STAND = new Vec3(0, TOP, -2);

    /** The middles of its scutes: a row down its back, and one on either side between them. */
    private static final double[][] SCUTES = {{0, -9.5}, {0, -4.8}, {0, 0}, {0, 4.8}, {0, 9.5}, {5.6, -7}, {5.6, -2.4}, {5.6, 2.4}, {5.6, 7}, {-5.6, -7}, {-5.6, -2.4}, {-5.6, 2.4}, {-5.6, 7}};

    private static final BlockState SKIN = Blocks.SMOOTH_RED_SANDSTONE.defaultBlockState(), PALE = Blocks.WHITE_TERRACOTTA.defaultBlockState();

    /** A flipper is a body of its own that turns round its shoulder. */
    record Flipper(boolean front, int side, Vec3 shoulder, Map<BlockPos, BlockState> blocks) {}

    private static final Map<Long, Integer> SHELL = shell();
    /** Shell, neck, head and tail, and the chest. */
    static final Map<BlockPos, BlockState> BODY = new LinkedHashMap<>();
    static final List<Flipper> FLIPPERS = new ArrayList<>();
    /** Top of the highest block in each column of the body, without the chest. */
    private static final Map<Long, Integer> TOPS = new HashMap<>();

    static {
        SHELL.forEach((column, high) -> {
            int x = (int) (column >> 32), z = (int) (long) column;
            for (int y = 0; y < high; y++) if (y > 0 || !shoulder(x, z)) BODY.put(new BlockPos(x, y, z), y == high - 1 ? top(x, z, high) : colour(x, z, high));
        });
        head();
        for (int x = -1; x <= 1; x++) BODY.put(new BlockPos(x, 0, -12), SKIN);
        BODY.put(new BlockPos(0, 0, -13), SKIN);
        BODY.put(new BlockPos(0, 0, -14), Blocks.SMOOTH_RED_SANDSTONE_SLAB.defaultBlockState());
        BODY.forEach((pos, state) -> TOPS.merge(Rut.column(pos.getX(), pos.getZ()), pos.getY() + 1, Math::max));
        BODY.put(CHEST, ChestModule.block(ChestKind.BIG).defaultBlockState().setValue(ChestBlock.FACING, CHEST_LOOKS));
        ChestModule.PART.get().around(ChestKind.BIG, CHEST_LOOKS).forEach((by, part) -> BODY.put(CHEST.offset(by), part));
        for (int side : new int[] {1, -1}) {
            FLIPPERS.add(flipper(true, side, 6, 6, new int[][] {{5, 5, 7}, {6, 5, 7}, {7, 5, 7}, {8, 5, 7}, {9, 5, 7}, {10, 5, 7}, {11, 4, 7}, {12, 4, 6}, {13, 3, 5}, {14, 3, 4}}));
            FLIPPERS.add(flipper(false, side, 5, -8, new int[][] {{4, -9, -7}, {5, -9, -7}, {6, -9, -7}, {7, -9, -7}, {8, -10, -7}, {9, -10, -8}, {10, -10, -9}}));
        }
    }

    /** How high the shell is in each column, never more than one over the next. */
    private static Map<Long, Integer> shell() {
        Map<Long, Integer> out = new HashMap<>();
        for (int x = -9; x <= 9; x++) for (int z = -12; z <= 12; z++) {
            int high = 0;
            while (high < TOP && Math.pow(Math.abs(x) / WIDE[high], SQUARE[high]) + Math.pow(Math.abs(z) / LONG[high], SQUARE[high]) <= 1) high++;
            if (high > 0) out.put(Rut.column(x, z), high);
        }
        for (boolean again = true; again;) {
            again = false;
            for (Map.Entry<Long, Integer> e : out.entrySet()) {
                int x = (int) (e.getKey() >> 32), z = (int) (long) e.getKey(), most = TOP;
                for (Direction way : Direction.Plane.HORIZONTAL) most = Math.min(most, 1 + out.getOrDefault(Rut.column(x + way.getStepX(), z + way.getStepZ()), 0));
                if (e.getValue() <= most) continue;
                e.setValue(most);
                again = true;
            }
        }
        return out;
    }

    /** Where the lowest layer is open, so that the flippers can turn under the edge of the shell. */
    private static boolean shoulder(int x, int z) {
        return Math.abs(x) >= 4 && z >= 2 && z <= 9 || Math.abs(x) >= 3 && z >= -11 && z <= -5;
    }

    private static int shellAt(int x, int z) {
        return SHELL.getOrDefault(Rut.column(x, z), 0);
    }

    private static BlockState top(int x, int z, int high) {
        // Up the middle of either side, and of the back.
        if (Math.abs(z) <= 1 && x != 0 && shellAt(x + Integer.signum(x), z) < high) return stair(Blocks.SMOOTH_SANDSTONE_STAIRS, x > 0 ? Direction.WEST : Direction.EAST, Half.BOTTOM);
        if (Math.abs(x) <= 1 && z < 0 && shellAt(x, z - 1) < high) return stair(Blocks.SMOOTH_SANDSTONE_STAIRS, Direction.SOUTH, Half.BOTTOM);
        return colour(x, z, high);
    }

    private static BlockState stair(Block block, Direction up, Half half) {
        return block.defaultBlockState().setValue(StairBlock.FACING, up).setValue(StairBlock.HALF, half);
    }

    private static BlockState colour(int x, int z, int high) {
        // The rim: a plate each few blocks.
        if (high == 1) return (Math.floorMod(Mth.floor(Math.toDegrees(Math.atan2(z / 11.5, x / 8.5)) / 15), 2) == 0 ? Blocks.CUT_SANDSTONE : Blocks.SMOOTH_SANDSTONE).defaultBlockState();
        double near = 1e9, next = 1e9;
        for (double[] scute : SCUTES) {
            double far = Math.hypot(x - scute[0], z - scute[1]);
            if (far < near) {
                next = near;
                near = far;
            } else {
                next = Math.min(next, far);
            }
        }
        if (next - near < 1.0) return Blocks.SMOOTH_SANDSTONE.defaultBlockState();
        return (near < 1.3 ? Blocks.BROWN_TERRACOTTA : Blocks.ORANGE_TERRACOTTA).defaultBlockState();
    }

    private static void head() {
        for (int z = 11; z <= 12; z++) for (int x = -1; x <= 1; x++) for (int y = 1; y <= 2; y++) BODY.put(new BlockPos(x, y, z), y == 1 ? PALE : SKIN);
        for (int z = 13; z <= 18; z++) {
            for (int x = -2; x <= 2; x++) {
                boolean cheek = Math.abs(x) == 2;
                if (z >= 17 && cheek) continue;
                BODY.put(new BlockPos(x, 1, z), z == 18 ? stair(Blocks.SMOOTH_RED_SANDSTONE_STAIRS, Direction.NORTH, Half.TOP) : PALE);
                BODY.put(new BlockPos(x, 2, z), z == 18 ? stair(Blocks.SMOOTH_RED_SANDSTONE_STAIRS, Direction.NORTH, Half.BOTTOM) : cheek && z == 16 ? Blocks.BLACK_CONCRETE.defaultBlockState() : SKIN);
                if (z >= 17) continue;
                // The skull slopes down to its sides and to its nose, with a brow over either eye.
                BlockPos up = new BlockPos(x, 3, z);
                if (cheek) BODY.put(up, z == 16 ? Blocks.SMOOTH_RED_SANDSTONE_SLAB.defaultBlockState() : stair(Blocks.SMOOTH_RED_SANDSTONE_STAIRS, x > 0 ? Direction.WEST : Direction.EAST, Half.BOTTOM));
                else BODY.put(up, z == 16 || z == 13 ? stair(Blocks.SMOOTH_RED_SANDSTONE_STAIRS, z == 16 ? Direction.NORTH : Direction.SOUTH, Half.BOTTOM) : x == 0 ? Blocks.BROWN_TERRACOTTA.defaultBlockState() : SKIN);
            }
        }
    }

    /** @param rows for each step outwards: x, and from which z to which */
    private static Flipper flipper(boolean front, int side, int x, int z, int[][] rows) {
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        for (int[] row : rows) for (int at = row[1]; at <= row[2]; at++) {
            blocks.put(new BlockPos(row[0] * side, 0, at), (Math.floorMod(row[0] + 2 * at, 5) == 0 ? Blocks.CUT_RED_SANDSTONE_SLAB : Blocks.SMOOTH_RED_SANDSTONE_SLAB).defaultBlockState());
        }
        return new Flipper(front, side, new Vec3(x * side, 0, z), blocks);
    }

    /** How high it is over this point, from the lowest layer of its belly. 0 where there is only air; flippers and the chest don't count. */
    public static int high(double x, double z) {
        return TOPS.getOrDefault(Rut.column(Mth.floor(x + 0.5), Mth.floor(z + 0.5)), 0);
    }
}
