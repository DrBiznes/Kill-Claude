package com.killclaude.playground;

import com.killclaude.combat.loot.ShrinePlate;
import com.killclaude.combat.loot.WeaponLootModule;
import com.killclaude.physics.PlatformProps;
import com.killclaude.rooms.shrine.ShrineBlock;
import com.killclaude.rooms.shrine.ShrineModule;
import com.killclaude.world.ArenaBuilder;
import com.killclaude.world.ArenaLayout;
import com.killclaude.world.Playground;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

/**
 * The fixed ground of the playground: floors, roads, yards, courses and the shooting range. Nothing a new
 * feature needs is built here: that goes on a {@link Plot}.
 */
public final class Yards {
    private Yards() {}

    static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int Y = Playground.GROUND_Y;

    /** Everything built here is inside this. */
    static final BoundingBox EXTENT = new BoundingBox(-64, Y - 1, -61, 118, Y + 40, 76);

    // Physics yard, west of the plaza.
    static final int YARD_MIN_X = -62, YARD_MAX_X = -33, YARD_MIN_Z = -60, YARD_MAX_Z = -31;
    private static final int GATE_Z = -46;
    /** Loose props appear here and fall. */
    public static final BlockPos PROP_DROP = new BlockPos(-47, Y + 4, -45);
    /** Ground-level spots for props that are built in place. */
    public static final BlockPos WALL_SPOT = new BlockPos(-52, Y + 1, -37);
    public static final BlockPos SEESAW_SPOT = new BlockPos(-49, Y + 1, -54);
    public static final BlockPos JENGA_SPOT = new BlockPos(-57, Y + 1, -50);

    // Platform yard, south of the arena.
    static final int PLAT_MIN_X = -20, PLAT_MAX_X = 20, PLAT_MIN_Z = 30, PLAT_MAX_Z = 66;
    private static final int PLAT_GATE_Z = 48;
    /** Lowest north-west deck block of each platform; the docks below are built around these. */
    public static final BlockPos SHUTTLE_MIN = new BlockPos(-16, Y + 2, 36);
    public static final BlockPos LIFT_MIN = new BlockPos(-6, Y + 2, 36);
    public static final BlockPos TURNTABLE_MIN = new BlockPos(4, Y + 1, 38);
    /** Inside of the glass water tank (5x5, 3 deep), lowest north-west block. */
    public static final BlockPos TANK_MIN = new BlockPos(4, Y + 1, 54);
    public static final int TANK_SIZE = 5, TANK_DEPTH = 3;

    /** The weapon shrine's box and its machines, in the middle of the loot market. You stand north of it. */
    public static final BlockPos SHRINE_SPOT = new BlockPos(30, Y + 1, -40), SHRINE_UPDATE = SHRINE_SPOT.east(ShrinePlate.ASIDE), SHRINE_GAMBLE = SHRINE_SPOT.west(ShrinePlate.ASIDE);

    // The shooting range: you stand west of the line and shoot east.
    public static final int LINE_X = 70, LANE_MIN_Z = -58, LANE_MAX_Z = -31, BACKSTOP_X = 113;
    /** Between the lanes' two sides. */
    public static final double LANE_Z = (LANE_MIN_Z + LANE_MAX_Z + 1) / 2.0;
    private static final int[] DISTANCES = {5, 10, 20, 30, 40};

    /** Where the range has its lines and its targets. */
    public static int[] distances() {
        return DISTANCES.clone();
    }

    private static final BlockState FLOOR = Blocks.SMOOTH_STONE.defaultBlockState();
    private static final BlockState PATH = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
    private static final BlockState YARD_FLOOR = Blocks.POLISHED_ANDESITE.defaultBlockState();
    private static final BlockState YARD_EDGE = Blocks.YELLOW_CONCRETE.defaultBlockState();
    private static final BlockState MARK = Blocks.SEA_LANTERN.defaultBlockState();
    private static final BlockState PLAT_FLOOR = Blocks.POLISHED_DIORITE.defaultBlockState();
    private static final BlockState PLAT_EDGE = Blocks.ORANGE_CONCRETE.defaultBlockState();
    /** Floor under a platform's sweep: stay off it, or expect to be run over. */
    private static final BlockState SWEEP = Blocks.ORANGE_TERRACOTTA.defaultBlockState();
    private static final BlockState DOCK = Blocks.STONE_BRICKS.defaultBlockState();
    private static final BlockState GLASS = Blocks.GLASS.defaultBlockState();

    static void build(ServerLevel level) {
        floors(level);
        ArenaBuilder.stampOpen(level);
        yard(level);
        platformYard(level);
        movesCourse(level);
        jumpCourse(level);
        hookRange(level);
        range(level);
        plaza(level);
        // As in a run: the box, and a machine on either side.
        shrine(level, SHRINE_SPOT, WeaponLootModule.SHRINE_BOX.get());
        shrine(level, SHRINE_UPDATE, WeaponLootModule.UPDATE_PLATE.get());
        shrine(level, SHRINE_GAMBLE, WeaponLootModule.GAMBLE_PLATE.get());
    }

    /** One of the big shrines, facing north, with the cells round it. */
    public static void shrine(ServerLevel level, BlockPos at, Block block) {
        level.setBlock(at, block.defaultBlockState(), FLAGS);
        ShrineModule.PART.get().around(((ShrineBlock) block).shrine(), Direction.NORTH, at, p -> level.getBlockState(p).isAir(), (p, part) -> level.setBlock(p, part, FLAGS));
    }

    /** The roads south of the platforms, one for each row of plots, the avenue that joins them, and a gate and a hedge for each plot. */
    static void rows(ServerLevel level, BoardLayout layout) {
        if (layout.rows().isEmpty()) return;
        fillGround(level, BoardLayout.AVENUE_X0, layout.rows().getFirst().road().minZ(), BoardLayout.AVENUE_X1, layout.rows().getLast().road().maxZ(), PATH);
        for (BoardLayout.Row row : layout.rows()) {
            BoundingBox road = row.road();
            fillGround(level, road.minX(), road.minZ(), road.maxX(), road.maxZ(), PATH);
            for (int x = road.minX() + 2; x <= road.maxX(); x += 18) lamp(level, x, road.minZ() - 1);
        }
        for (BoardLayout.Board board : layout.boards()) if (board.plot() != null) gate(level, board);
    }

    /** Two posts in the station's colour with its name between them, and the way in from the road. */
    private static void gate(ServerLevel level, BoardLayout.Board board) {
        BlockPos front = board.front();
        BoundingBox plot = board.plot().box();
        BlockState post = board.station().colour().defaultBlockState();
        fillGround(level, front.getX() - 2, front.getZ() - BoardLayout.GATE, front.getX() + 2, plot.minZ() - 1, PATH);
        for (int side : new int[] {-3, 3}) {
            fill(level, front.getX() + side, Y + 1, front.getZ(), front.getX() + side, Y + 4, front.getZ(), post);
            level.setBlock(front.offset(side, 5, 0), Blocks.LANTERN.defaultBlockState(), FLAGS);
        }
        String title = board.station().title();
        // A letter is about 0.15 blocks at scale 1.
        double scale = Math.min(3, 13 / (0.17 * title.length()));
        PlaygroundEntities.text(level, new Vec3(front.getX() + 0.5, Y + 5.5, front.getZ() + 0.5), Direction.NORTH, title, scale);
        // Open towards the ground itself, so that nothing stands in the way of what goes on there.
        for (int x = plot.minX() - 2; x <= plot.maxX() + 2; x++) if (Math.abs(x - front.getX()) > 3) level.setBlock(new BlockPos(x, Y + 1, front.getZ()), HEDGE, FLAGS);
        tree(level, plot.maxX() + BoardLayout.GAP / 2 + 1, front.getZ() + 3);
    }

    private static final BlockState HEDGE = Blocks.AZALEA_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);

    private static void lamp(ServerLevel level, int x, int z) {
        fill(level, x, Y + 1, z, x, Y + 3, z, Blocks.SPRUCE_FENCE.defaultBlockState());
        level.setBlock(new BlockPos(x, Y + 4, z), Blocks.LANTERN.defaultBlockState(), FLAGS);
    }

    /** A small round one. */
    private static void tree(ServerLevel level, int x, int z) {
        BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
        for (BlockPos pos : BlockPos.betweenClosed(x - 2, Y + 4, z - 2, x + 2, Y + 8, z + 2)) {
            double dx = pos.getX() - x, dy = pos.getY() - (Y + 6), dz = pos.getZ() - z;
            if (dx * dx + dy * dy + dz * dz <= 6.5) level.setBlock(pos, leaves, FLAGS);
        }
        fill(level, x, Y + 1, z, x, Y + 6, z, Blocks.OAK_LOG.defaultBlockState());
    }

    /** A bed with a tree and flowers in it, five by five, with a rim to sit on. */
    private static void bed(ServerLevel level, int x, int z) {
        fill(level, x - 2, Y + 1, z - 2, x + 2, Y + 1, z + 2, Blocks.STONE_BRICKS.defaultBlockState());
        fill(level, x - 1, Y + 1, z - 1, x + 1, Y + 1, z + 1, Blocks.GRASS_BLOCK.defaultBlockState());
        for (int[] at : new int[][] {{-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) {
            level.setBlock(new BlockPos(x + at[0], Y + 2, z + at[1]), (at[0] == at[1] ? Blocks.ORANGE_TULIP : Blocks.WHITE_TULIP).defaultBlockState(), FLAGS);
        }
        tree(level, x, z);
    }

    /** What makes the plaza a place to arrive in: beds in its corners, lamps along its ways, the names of what is around it. */
    private static void plaza(ServerLevel level) {
        for (int x : new int[] {-13, 12}) for (int z : new int[] {-54, -35}) bed(level, x, z);
        for (int x : new int[] {-5, 4}) for (int z : new int[] {-52, -36}) lamp(level, x, z);
        name(level, 0, -31.5, Direction.NORTH, District.ENEMIES);
        name(level, 0, -61.5, Direction.SOUTH, District.ROOMS);
        name(level, -32.5, -44, Direction.EAST, District.PHYSICS);
        name(level, 18, -44, Direction.WEST, District.LOOT);
        name(level, 46, -44, Direction.WEST, District.WEAPONS);
        name(level, 59.5, -18, Direction.NORTH, District.MOVES);
        name(level, -41, -20.5, Direction.NORTH, District.HOOKSHOT);
        name(level, PLAT_MIN_X, 49.5, Direction.WEST, District.PLATFORMS);
    }

    private static void name(ServerLevel level, double x, double z, Direction facing, District district) {
        PlaygroundEntities.text(level, new Vec3(x, Y + 7, z), facing, district.title.toUpperCase(java.util.Locale.ROOT), 3);
    }

    private static void floors(ServerLevel level) {
        // Plaza, with a lantern where you arrive, and roads out of it on three sides.
        fillGround(level, -16, -57, 15, -32, FLOOR);
        fillGround(level, -1, -47, 0, -46, MARK);
        fillGround(level, -3, -44, 2, ArenaLayout.MIN - 1, PATH);
        fillGround(level, -33, -46, -3, -43, PATH);
        fillGround(level, 2, -46, 45, -43, PATH);
        // Where you stand to look into the arena.
        fillGround(level, -24, -31, 23, -28, FLOOR);
        fillGround(level, -3, -31, 2, ArenaLayout.MIN - 1, PATH);
        // Loot market.
        fillGround(level, 19, -55, 41, -34, FLOOR);
        fillGround(level, SHRINE_SPOT.getX() - 3, SHRINE_SPOT.getZ() - 1, SHRINE_SPOT.getX() + 3, SHRINE_SPOT.getZ() + 1, MARK);
        // Moves strip, from the arena's north-east corner.
        fillGround(level, 24, -22, 88, -19, PATH);
        // Hookshot strip, from its north-west corner.
        fillGround(level, -48, -23, -25, -22, PATH);
        // Round the arena's south side to the platforms, and on to the street of plots.
        fillGround(level, -3, 24, 2, 28, PATH);
        fillGround(level, -42, 25, -3, 28, PATH);
        fillGround(level, -42, 29, -39, 75, PATH);
        fillGround(level, -38, 45, PLAT_MIN_X - 1, 51, PATH);
    }

    /** The shooting range: a gallery to stand in, then lanes with a line at each distance. */
    private static void range(ServerLevel level) {
        fillGround(level, 47, -60, LINE_X, -29, FLOOR);
        fillGround(level, 47, -46, LINE_X, -43, PATH);
        fillGround(level, LINE_X, LANE_MIN_Z, LINE_X, LANE_MAX_Z, YARD_EDGE);
        fillGround(level, LINE_X + 1, LANE_MIN_Z, BACKSTOP_X - 1, LANE_MAX_Z, Blocks.WHITE_CONCRETE.defaultBlockState());
        for (int d : DISTANCES) {
            fillGround(level, LINE_X + d, LANE_MIN_Z, LINE_X + d, LANE_MAX_Z, MARK);
            PlaygroundEntities.text(level, new Vec3(LINE_X + d + 0.5, Y + 2 + d * 0.05, LANE_MIN_Z - 1.5), Direction.WEST, "" + d, 5 + d * 0.1);
        }
        fill(level, BACKSTOP_X, Y + 1, LANE_MIN_Z, BACKSTOP_X, Y + 10, LANE_MAX_Z, Blocks.GRAY_CONCRETE.defaultBlockState());
    }

    private static void yard(ServerLevel level) {
        fillGround(level, YARD_MIN_X, YARD_MIN_Z, YARD_MAX_X, YARD_MAX_Z, YARD_EDGE);
        fillGround(level, YARD_MIN_X + 1, YARD_MIN_Z + 1, YARD_MAX_X - 1, YARD_MAX_Z - 1, YARD_FLOOR);
        // A one-block curb keeps loose props in the yard; the gap is the way in from the hub.
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = YARD_MIN_X; x <= YARD_MAX_X; x++) {
            for (int z = YARD_MIN_Z; z <= YARD_MAX_Z; z++) {
                boolean edge = x == YARD_MIN_X || x == YARD_MAX_X || z == YARD_MIN_Z || z == YARD_MAX_Z;
                boolean gate = x == YARD_MAX_X && z >= GATE_Z && z <= GATE_Z + 3;
                if (edge && !gate) level.setBlock(pos.set(x, Y + 1, z), YARD_EDGE, FLAGS);
            }
        }
        // Where loose props land.
        fillGround(level, PROP_DROP.getX() - 1, PROP_DROP.getZ() - 1, PROP_DROP.getX() + 1, PROP_DROP.getZ() + 1, MARK);
    }

    private static void platformYard(ServerLevel level) {
        fillGround(level, PLAT_MIN_X, PLAT_MIN_Z, PLAT_MAX_X, PLAT_MAX_Z, PLAT_EDGE);
        fillGround(level, PLAT_MIN_X + 1, PLAT_MIN_Z + 1, PLAT_MAX_X - 1, PLAT_MAX_Z - 1, PLAT_FLOOR);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = PLAT_MIN_X; x <= PLAT_MAX_X; x++) {
            for (int z = PLAT_MIN_Z; z <= PLAT_MAX_Z; z++) {
                boolean edge = x == PLAT_MIN_X || x == PLAT_MAX_X || z == PLAT_MIN_Z || z == PLAT_MAX_Z;
                boolean gate = x == PLAT_MIN_X && z >= PLAT_GATE_Z && z <= PLAT_GATE_Z + 3;
                if (edge && !gate) level.setBlock(pos.set(x, Y + 1, z), PLAT_EDGE, FLAGS);
            }
        }

        // Shuttle: a dock at each end of the lane, level with the deck's top, and a step beside each.
        int sx0 = SHUTTLE_MIN.getX(), sx1 = sx0 + PlatformProps.SHUTTLE_SIZE - 1;
        int laneNorth = SHUTTLE_MIN.getZ(), laneSouth = laneNorth + PlatformProps.SHUTTLE_LANE - 1;
        fillGround(level, sx0, laneNorth, sx1, laneSouth, SWEEP);
        fill(level, sx0, Y + 1, laneNorth - 3, sx1, SHUTTLE_MIN.getY(), laneNorth - 1, DOCK);
        fill(level, sx0, Y + 1, laneSouth + 1, sx1, SHUTTLE_MIN.getY(), laneSouth + 3, DOCK);
        fill(level, sx0 - 1, Y + 1, laneNorth - 3, sx0 - 1, Y + 1, laneNorth - 1, DOCK);
        fill(level, sx0 - 1, Y + 1, laneSouth + 1, sx0 - 1, Y + 1, laneSouth + 3, DOCK);

        // Lift: a low dock to its west, and a tower to its north whose top is level with the deck at the top of its run.
        int lx0 = LIFT_MIN.getX(), lx1 = lx0 + PlatformProps.LIFT_SIZE - 1;
        int lz0 = LIFT_MIN.getZ(), lz1 = lz0 + PlatformProps.LIFT_SIZE - 1;
        fillGround(level, lx0, lz0, lx1 + 1, lz1 + 1, SWEEP);
        fill(level, lx0 - 2, Y + 1, lz0, lx0 - 1, LIFT_MIN.getY(), lz1, DOCK);
        fill(level, lx0 - 3, Y + 1, lz0, lx0 - 3, Y + 1, lz1, DOCK);
        int towerTop = LIFT_MIN.getY() + PlatformProps.LIFT_RISE;
        fill(level, lx0, Y + 1, lz0 - 3, lx1, towerTop, lz0 - 1, DOCK);
        // A ladder up the tower's west face: the way down that is not a jump.
        fill(level, lx0 - 1, Y + 1, lz0 - 2, lx0 - 1, towerTop, lz0 - 2,
                Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));

        // Turntable: only its footprint is marked; it turns just above the floor and you jump on.
        int tx0 = TURNTABLE_MIN.getX(), tz0 = TURNTABLE_MIN.getZ(), box = PlatformProps.TURNTABLE_BOX;
        fillGround(level, tx0, tz0, tx0 + box - 1, tz0 + box - 1, SWEEP);

        // Water tank for the float test: glass sides, so what sinks and what floats shows from outside.
        int wx0 = TANK_MIN.getX(), wz0 = TANK_MIN.getZ(), wy1 = TANK_MIN.getY() + TANK_DEPTH - 1;
        fill(level, wx0 - 1, TANK_MIN.getY(), wz0 - 1, wx0 + TANK_SIZE, wy1, wz0 + TANK_SIZE, GLASS);
        fill(level, wx0, TANK_MIN.getY(), wz0, wx0 + TANK_SIZE - 1, wy1, wz0 + TANK_SIZE - 1, Blocks.WATER.defaultBlockState());
    }

    /**
     * The moves course, east of the jump course: a wall-kick shaft (left), a
     * slam tower with a ladder (middle) and a leap gap between two raised pads (right).
     */
    private static void movesCourse(ServerLevel level) {
        BlockState wall = Blocks.QUARTZ_BRICKS.defaultBlockState();
        BlockState stone = Blocks.STONE_BRICKS.defaultBlockState();
        // Wall-kick shaft: two walls 2 apart, 12 high, joined by a ledge at the top of the north end.
        fill(level, 62, Y + 1, -15, 62, Y + 12, -6, wall);
        fill(level, 65, Y + 1, -15, 65, Y + 12, -6, wall);
        fill(level, 62, Y + 12, -17, 65, Y + 12, -16, wall);
        fillGround(level, 63, -15, 64, -5, MARK);
        // Slam tower: 3x3, 10 high, ladder on its south face.
        fill(level, 73, Y + 1, -13, 75, Y + 10, -11, stone);
        fill(level, 74, Y + 1, -10, 74, Y + 10, -10,
                Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        // Leap gap: two pads 2 high with a 6-block gap that a plain jump does not clear.
        fill(level, 81, Y + 1, -7, 84, Y + 2, -5, stone);
        fill(level, 81, Y + 1, -17, 84, Y + 2, -14, stone);
        fill(level, 80, Y + 1, -5, 80, Y + 1, -5, stone);
        fillGround(level, 81, -13, 84, -8, SWEEP);
    }

    /** Where the jump course starts, facing south. */
    public static final BlockPos JUMP_START = new BlockPos(33, Y + 3, -17);
    /** The jump course's pads in order: x0, z0, x1, z1. */
    public static final List<int[]> JUMP_PADS = List.of(new int[] {32, -18, 36, -10}, new int[] {32, -1, 36, 3}, new int[] {32, 12, 38, 19},
            new int[] {47, 12, 56, 19}, new int[] {47, -1, 56, 3}, new int[] {47, -18, 56, -10});

    /**
     * The jump course, east of the arena: a loop of pads for the double jump's momentum. The gaps are
     * 8 wide, which a running double jump clears, and spaced so that with a Tail Call, jumping again the moment you
     * land carries you round without a stop.
     * Beside it a flat lane, for building speed.
     */
    private static void jumpCourse(ServerLevel level) {
        BlockState stone = Blocks.STONE_BRICKS.defaultBlockState();
        fillGround(level, 27, -18, 29, 28, MARK);
        fillGround(level, 31, -19, 58, 28, SWEEP);
        for (int[] p : JUMP_PADS) fill(level, p[0], Y + 1, p[1], p[2], Y + 2, p[3], stone);
        for (int[] p : JUMP_PADS) fill(level, p[0] - 1, Y + 1, p[1] + 1, p[0] - 1, Y + 1, p[1] + 2, stone);
    }

    /** Middle of the start pad of {@link #hookRange}, facing south along the line of anchors. */
    public static final BlockPos HOOK_START = new BlockPos(-34, Y + 4, -18);
    /** The hanging anchors, in the order you swing them. */
    public static final List<BlockPos> HOOK_ANCHORS = List.of(new BlockPos(-34, Y + 9, -8), new BlockPos(-34, Y + 9, 3), new BlockPos(-34, Y + 9, 14));

    /**
     * The Hookshot range, west of the arena: a 33-block gap with three hanging anchors between two
     * pads, and a 12-high tower with an anchor on an arm above its lip.
     */
    private static void hookRange(ServerLevel level) {
        BlockState stone = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState beam = Blocks.QUARTZ_BRICKS.defaultBlockState();
        BlockState anchor = com.killclaude.rooms.block.RoomBlocks.GRAPPLE_ANCHOR.get().defaultBlockState();
        fillGround(level, -48, -21, -29, 21, YARD_FLOOR);
        fillGround(level, -36, -16, -32, 17, SWEEP);
        // Start and end pads, 3 high, each with steps up its west side.
        for (int z : new int[] {-20, 18}) {
            fill(level, -36, Y + 1, z, -32, Y + 3, z + 3, stone);
            fill(level, -37, Y + 1, z, -37, Y + 2, z + 3, stone);
            fill(level, -38, Y + 1, z, -38, Y + 1, z + 3, stone);
        }
        // One beam on two posts carries the anchors.
        fill(level, -30, Y + 1, -8, -30, Y + 11, -8, beam);
        fill(level, -30, Y + 1, 14, -30, Y + 11, 14, beam);
        fill(level, -30, Y + 11, -8, -30, Y + 11, 14, beam);
        for (BlockPos at : HOOK_ANCHORS) {
            fill(level, -34, Y + 11, at.getZ(), -31, Y + 11, at.getZ(), beam);
            level.setBlock(at.above(), beam, FLAGS);
            level.setBlock(at, anchor, FLAGS);
        }
        // Tower, climbed from its south side.
        fill(level, -47, Y + 1, -4, -43, Y + 12, 0, stone);
        fill(level, -45, Y + 13, -4, -45, Y + 16, -4, beam);
        fill(level, -45, Y + 16, -4, -45, Y + 16, 2, beam);
        level.setBlock(new BlockPos(-45, Y + 15, 2), anchor, FLAGS);
        // The way down that is not a jump.
        fill(level, -42, Y + 1, -2, -42, Y + 12, -2,
                Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
    }

    private static void fill(ServerLevel level, int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        for (BlockPos pos : BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1)) level.setBlock(pos, state, FLAGS);
    }

    private static void fillGround(ServerLevel level, int x0, int z0, int x1, int z1, BlockState state) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) level.setBlock(pos.set(x, Y, z), state, FLAGS);
        }
    }
}
