package com.killclaude.world;

import com.killclaude.KillClaude;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.PlatformProps;
import com.killclaude.physics.SableBridge;
import java.lang.ref.WeakReference;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RotationSegment;

/**
 * Stamps the playground: hub pad, the open arena, the physics yard, the platform yard and the button consoles.
 * Idempotent; rebuilds when {@link #BUILD_VERSION} changes. Everything a button does is a plain
 * command in a command block, so a console can be read and edited in game.
 */
public final class PlaygroundBuilder {
    private PlaygroundBuilder() {}

    /** Bump to make existing playground worlds rebuild the next time someone arrives. */
    public static final int BUILD_VERSION = 28;

    private static final String DATA_NAME = "killclaude_playground";
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int Y = Playground.GROUND_Y;

    /** Everything we ever place is inside this box (x, z); rebuild resets it to flat grass. */
    private static final int MIN_X = -50, MAX_X = 60, MIN_Z = -58, MAX_Z = 30, CLEAR_TOP_Y = Y + 40;

    // Physics yard, west of the hub. The physics console stands on its east edge, looking in.
    static final int YARD_MIN_X = -46, YARD_MAX_X = -17, YARD_MIN_Z = -52, YARD_MAX_Z = -23;
    /** Loose props appear here and fall. */
    public static final BlockPos PROP_DROP = new BlockPos(-31, Y + 4, -37);
    /** Ground-level spots for props that are built in place. */
    public static final BlockPos WALL_SPOT = new BlockPos(-36, Y + 1, -29);
    public static final BlockPos SEESAW_SPOT = new BlockPos(-33, Y + 1, -46);
    private static final BlockPos JENGA_SPOT = new BlockPos(-41, Y + 1, -42);

    /** Owners in {@link PhysicsRegistry}: everything the playground makes sits under {@link #OWNER}. */
    public static final String OWNER = "playground";
    public static final String OWNER_PROPS = OWNER + "/props";
    public static final String OWNER_PLATFORMS = OWNER + "/platforms";

    // Platform yard, east of the hub. Its console stands on the hub's east edge, looking in.
    static final int PLAT_MIN_X = 16, PLAT_MAX_X = 56, PLAT_MIN_Z = -56, PLAT_MAX_Z = -20;
    /** Lowest north-west deck block of each platform; the docks below are built around these. */
    public static final BlockPos SHUTTLE_MIN = new BlockPos(20, Y + 2, -50);
    public static final BlockPos LIFT_MIN = new BlockPos(30, Y + 2, -50);
    public static final BlockPos TURNTABLE_MIN = new BlockPos(40, Y + 1, -48);
    /** Inside of the glass water tank (5x5, 3 deep), lowest north-west block. */
    public static final BlockPos TANK_MIN = new BlockPos(40, Y + 1, -32);
    /** The Reroll Shrine, at the end of the weapon loot console. */
    public static final BlockPos SHRINE_SPOT = new BlockPos(-13, Y + 1, -26);
    public static final int TANK_SIZE = 5, TANK_DEPTH = 3;

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState GRASS = Blocks.GRASS_BLOCK.defaultBlockState();
    private static final BlockState HUB_FLOOR = Blocks.SMOOTH_STONE.defaultBlockState();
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

    /** The server whose leftover bodies we already swept; see {@link #ensureBuilt}. */
    private static WeakReference<net.minecraft.server.MinecraftServer> swept = new WeakReference<>(null);

    /** One button: sign text comes from {@code killclaude.playground.btn.<id>} (and {@code .sub} if set). */
    private record Button(String id, boolean sub, String command) {}

    private static Button button(String id, String command) {
        return new Button(id, false, command);
    }

    private static Button buttonSub(String id, String command) {
        return new Button(id, true, command);
    }

    public static void ensureBuilt(ServerLevel level) {
        if (state(level).version != BUILD_VERSION) {
            rebuild(level);
        } else if (swept.get() != level.getServer()) {
            // Sable saves bodies with the world, but who owned them and which were platforms is
            // memory only: after a restart they are strays, and a platform would be a loose deck.
            int strays = SableBridge.removeAll(level);
            if (strays > 0) KillClaude.LOGGER.info("Removed {} physics bodies left in the playground by an earlier session", strays);
        }
        swept = new WeakReference<>(level.getServer());
    }

    public static void rebuild(ServerLevel level) {
        long start = System.nanoTime();
        ArenaSpawner.clear(level);
        PhysicsRegistry.remove(level, OWNER);
        // Then whatever we never tracked: Sable's own jenga, bodies left by an earlier session.
        SableBridge.removeAll(level);
        flatten(level);
        ArenaBuilder.stampOpen(level);
        hub(level);
        yard(level);
        platformYard(level);
        movesCourse(level);
        jumpCourse(level);
        hookRange(level);
        PlaygroundMarkers.clear(level);
        consoles(level);
        level.setBlock(SHRINE_SPOT, com.killclaude.combat.loot.WeaponLootModule.REROLL_SHRINE.get().defaultBlockState(), FLAGS);
        ArenaBuilder.BuildState state = state(level);
        state.version = BUILD_VERSION;
        state.setDirty();
        KillClaude.LOGGER.info("Built playground v{} in {} ms", BUILD_VERSION, (System.nanoTime() - start) / 1_000_000);
    }

    private static ArenaBuilder.BuildState state(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(ArenaBuilder.BuildState.FACTORY, DATA_NAME);
    }

    private static void flatten(ServerLevel level) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = MIN_X; x <= MAX_X; x++) {
            for (int z = MIN_Z; z <= MAX_Z; z++) {
                // The layer under the surface holds the consoles' command blocks.
                if (!level.getBlockState(pos.set(x, Y - 1, z)).is(Blocks.DIRT)) level.setBlock(pos, Blocks.DIRT.defaultBlockState(), FLAGS);
                if (!level.getBlockState(pos.set(x, Y, z)).is(Blocks.GRASS_BLOCK)) level.setBlock(pos, GRASS, FLAGS);
                for (int y = Y + 1; y <= CLEAR_TOP_Y; y++) {
                    if (!level.getBlockState(pos.set(x, y, z)).isAir()) level.setBlock(pos, AIR, FLAGS);
                }
            }
        }
    }

    private static void hub(ServerLevel level) {
        fillGround(level, -13, -41, 12, -29, HUB_FLOOR);
        // The items console's strip, in front of the first row.
        fillGround(level, 3, -28, 13, -25, HUB_FLOOR);
        fillGround(level, -6, -28, 2, -25, HUB_FLOOR);
        // Path to the arena, and a lantern under the spawn point.
        fillGround(level, -2, -28, 1, ArenaLayout.MIN - 1, PATH);
        fillGround(level, -1, -37, 0, -36, MARK);
    }

    private static void yard(ServerLevel level) {
        fillGround(level, YARD_MIN_X, YARD_MIN_Z, YARD_MAX_X, YARD_MAX_Z, YARD_EDGE);
        fillGround(level, YARD_MIN_X + 1, YARD_MIN_Z + 1, YARD_MAX_X - 1, YARD_MAX_Z - 1, YARD_FLOOR);
        // A one-block curb keeps loose props in the yard; the gap is the way in from the hub.
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = YARD_MIN_X; x <= YARD_MAX_X; x++) {
            for (int z = YARD_MIN_Z; z <= YARD_MAX_Z; z++) {
                boolean edge = x == YARD_MIN_X || x == YARD_MAX_X || z == YARD_MIN_Z || z == YARD_MAX_Z;
                boolean gate = x == YARD_MAX_X && z >= -38 && z <= -35;
                if (edge && !gate) level.setBlock(pos.set(x, Y + 1, z), YARD_EDGE, FLAGS);
            }
        }
        // Path from the hub.
        fillGround(level, YARD_MAX_X + 1, -38, -14, -35, PATH);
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
                boolean gate = x == PLAT_MIN_X && z >= -38 && z <= -35;
                if (edge && !gate) level.setBlock(pos.set(x, Y + 1, z), PLAT_EDGE, FLAGS);
            }
        }
        // Path from the hub; the console's own blocks sit on its first column.
        fillGround(level, 13, -38, PLAT_MIN_X, -35, PATH);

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
     * The moves course, north of the hub behind the moves console: a wall-kick shaft (left), a
     * slam tower with a ladder (middle) and a leap gap between two raised pads (right).
     */
    private static void movesCourse(ServerLevel level) {
        BlockState wall = Blocks.QUARTZ_BRICKS.defaultBlockState();
        BlockState stone = Blocks.STONE_BRICKS.defaultBlockState();
        // Wall-kick shaft: two walls 2 apart, 12 high, joined by a ledge at the top of the north end.
        fill(level, -13, Y + 1, -55, -13, Y + 12, -46, wall);
        fill(level, -10, Y + 1, -55, -10, Y + 12, -46, wall);
        fill(level, -13, Y + 12, -57, -10, Y + 12, -56, wall);
        fillGround(level, -12, -55, -11, -45, MARK);
        // Slam tower: 3x3, 10 high, ladder on its south face.
        fill(level, -2, Y + 1, -53, 0, Y + 10, -51, stone);
        fill(level, -1, Y + 1, -50, -1, Y + 10, -50,
                Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        // Leap gap: two pads 2 high with a 6-block gap that a plain jump does not clear.
        fill(level, 6, Y + 1, -47, 9, Y + 2, -45, stone);
        fill(level, 6, Y + 1, -57, 9, Y + 2, -54, stone);
        fill(level, 5, Y + 1, -45, 5, Y + 1, -45, stone);
        fillGround(level, 6, -53, 9, -48, SWEEP);
    }

    /** Where the jump course starts, facing south. */
    public static final BlockPos JUMP_START = new BlockPos(33, Y + 3, -17);
    /** The jump course's pads in order: x0, z0, x1, z1. */
    public static final List<int[]> JUMP_PADS = List.of(new int[] {32, -18, 36, -10}, new int[] {32, -1, 36, 3}, new int[] {32, 13, 38, 19},
            new int[] {47, 13, 56, 19}, new int[] {47, -1, 56, 3}, new int[] {47, -18, 56, -12});

    /**
     * The jump course, east of the arena: a loop of pads for the double jump's momentum. The gaps are
     * 8, 9, 8, 9 and 10 wide, spaced so that jumping again the moment you land carries you round without a stop.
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

    /**
     * @param first  ground position under the first button
     * @param along  direction the row runs in; chosen so the row reads left to right from where the player stands
     * @param facing direction the signs face, which is where the player stands
     * @param base   ground block under the buttons, one colour per console
     */
    private record Console(BlockPos first, Direction along, Direction facing, String category, BlockState base, ChatFormatting color,
            List<Button> buttons) {}

    /** A console button as placed in the world, for dev checks that press every button. */
    public record PlacedButton(String console, String id, String command, BlockPos commandBlock) {
        public BlockPos buttonPos() {
            return commandBlock.above(2);
        }
    }

    /** Every console and its buttons, in reading order. */
    private static List<Console> layout() {
        return List.of(
                // Straight ahead of the spawn, either side of the path to the arena.
                new Console(new BlockPos(10, Y, -31), Direction.WEST, Direction.NORTH, "enemies", Blocks.RED_CONCRETE.defaultBlockState(),
                        ChatFormatting.DARK_RED, List.of(
                        buttonSub("token", "killclaude arena spawn token"),
                        buttonSub("tokens", "killclaude arena spawn token 5"),
                        button("cursor", "killclaude arena spawn cursor"),
                        button("spinner", "killclaude arena spawn spinner"),
                        buttonSub("wave1", "killclaude arena wave 1"),
                        buttonSub("wave2", "killclaude arena wave 2"),
                        buttonSub("wave3", "killclaude arena wave 3"),
                        buttonSub("wave4", "killclaude arena wave 4"),
                        buttonSub("clear", "killclaude arena clear"))),
                new Console(new BlockPos(-3, Y, -31), Direction.WEST, Direction.NORTH, "kits", Blocks.BLUE_CONCRETE.defaultBlockState(),
                        ChatFormatting.DARK_BLUE, List.of(
                        // Starting sets (no classes, COMBAT §2.1). Each replaces the inventory.
                        buttonSub("set_blade", "execute as @p run killclaude arena blade"),
                        buttonSub("set_revolver", "execute as @p run killclaude arena revolver"),
                        buttonSub("set_wand", "execute as @p run killclaude arena wand"),
                        buttonSub("set_chakram", "execute as @p run killclaude arena chakram"))),
                // Right beside the spawn: the game itself (docs/FIRST_PLAYABLE.md).
                new Console(new BlockPos(-6, Y, -38), Direction.SOUTH, Direction.EAST, "run", Blocks.WHITE_CONCRETE.defaultBlockState(),
                        ChatFormatting.BLACK, List.of(
                        buttonSub("run_start", "killclaude run start"),
                        buttonSub("run_plateau", "killclaude run start plateau"),
                        buttonSub("run_campus", "killclaude run start campus"),
                        buttonSub("run_terraces", "killclaude run start terraces"),
                        buttonSub("run_again", "killclaude run again"),
                        buttonSub("run_wool", "killclaude run trial wool terraces"),
                        buttonSub("run_loot", "killclaude run trial loot terraces"),
                        buttonSub("run_finale", "killclaude run trial finale terraces"),
                        buttonSub("run_boss_stargazer", "killclaude run boss line_of_sight"),
                        buttonSub("run_boss_hall_monitor", "killclaude run boss containment"),
                        buttonSub("run_boss_stationmaster", "killclaude run boss moving_parts"),
                        buttonSub("run_boss_dockhand", "killclaude run boss load_test"),
                        buttonSub("run_boss_high_striker", "killclaude run boss drop_tower"),
                        buttonSub("run_boss_gardener", "killclaude run boss greenhouse"),
                        buttonSub("run_boss_finale_a", "killclaude run boss finale_a"),
                        buttonSub("run_boss_finale_b", "killclaude run boss finale_b"),
                        buttonSub("run_boss_finale_c", "killclaude run boss finale_c"))),
                // Loot you'd find in a run (docs/m1b/arsenal.md): added to the inventory, nothing replaced.
                new Console(new BlockPos(-7, Y, -31), Direction.WEST, Direction.NORTH, "arsenal", Blocks.YELLOW_CONCRETE.defaultBlockState(),
                        ChatFormatting.GOLD, List.of(
                        buttonSub("arsenal_builds", "execute as @p run killclaude arena give builds"),
                        buttonSub("arsenal_spells", "execute as @p run killclaude arena give spells"),
                        buttonSub("arsenal_weapons", "execute as @p run killclaude arena give weapons"),
                        buttonSub("arsenal_refill", "execute as @p run killclaude arena give refill"))),
                // One row past the enemies: everything the items module adds (docs/m2b/items.md).
                new Console(new BlockPos(12, Y, -27), Direction.WEST, Direction.NORTH, "items", Blocks.PINK_CONCRETE.defaultBlockState(),
                        ChatFormatting.DARK_PURPLE, List.of(
                        buttonSub("items_passives", "execute as @p run killclaude playground items passives"),
                        buttonSub("items_accessories", "execute as @p run killclaude playground items accessories"),
                        buttonSub("items_healing", "execute as @p run killclaude playground items healing"),
                        buttonSub("items_container", "execute as @p run killclaude playground items container"),
                        buttonSub("items_pieces", "execute as @p run killclaude playground items pieces"),
                        buttonSub("items_tokens", "execute as @p run killclaude playground items tokens"),
                        buttonSub("items_hookshot", "execute as @p run killclaude playground items hookshot"),
                        buttonSub("items_chest", "execute as @p run killclaude playground items chest"),
                        buttonSub("items_reset", "execute as @p run killclaude playground items reset"))),
                // Between the arsenal and the arena path, on the grass south of the hub: rolls and the shrine.
                new Console(new BlockPos(-7, Y, -26), Direction.WEST, Direction.NORTH, "weapon_loot", Blocks.MAGENTA_CONCRETE.defaultBlockState(),
                        ChatFormatting.DARK_PURPLE, List.of(
                        buttonSub("loot_tier1", "execute as @p run killclaude arena give loot 1"),
                        buttonSub("loot_tier2", "execute as @p run killclaude arena give loot 2"),
                        buttonSub("loot_tier3", "execute as @p run killclaude arena give loot 3"))),
                // Across the path to the arena, beside the items: the HUD with made-up numbers (docs/HUD_AND_UI.md §2).
                new Console(new BlockPos(2, Y, -26), Direction.WEST, Direction.NORTH, "hud", Blocks.BROWN_CONCRETE.defaultBlockState(),
                        ChatFormatting.DARK_RED, List.of(
                        buttonSub("hud_party", "execute as @p run killclaude playground hud party"),
                        buttonSub("hud_down", "execute as @p run killclaude playground hud down"),
                        buttonSub("hud_boss", "execute as @p run killclaude playground hud boss"),
                        buttonSub("hud_wave", "execute as @p run killclaude playground hud wave"),
                        buttonSub("hud_difficulty", "execute as @p run killclaude playground hud difficulty"),
                        buttonSub("hud_clock", "execute as @p run killclaude playground hud clock"),
                        buttonSub("hud_procs", "execute as @p run killclaude playground hud procs"),
                        buttonSub("hud_clear", "execute as @p run killclaude playground hud clear"))),
                // To the left of the spawn (east).
                new Console(new BlockPos(6, Y, -38), Direction.SOUTH, Direction.WEST, "player", Blocks.GREEN_CONCRETE.defaultBlockState(),
                        ChatFormatting.DARK_GREEN, List.of(
                        buttonSub("heal", "execute as @p run killclaude arena heal"),
                        buttonSub("fight", "gamemode adventure @p"),
                        buttonSub("build", "gamemode creative @p"),
                        buttonSub("clear_inv", "clear @p"),
                        buttonSub("rebuild", "killclaude playground rebuild"))),
                // To the right of the spawn (west), on the edge of the physics yard.
                new Console(new BlockPos(-14, Y, -32), Direction.NORTH, Direction.EAST, "physics", Blocks.PURPLE_CONCRETE.defaultBlockState(),
                        ChatFormatting.DARK_PURPLE, List.of(
                        buttonSub("tool_use", "execute as @p run killclaude playground tool"),
                        buttonSub("yard_targets", "killclaude playground targets"),
                        button("crate", "killclaude playground prop crate"),
                        buttonSub("weight", "killclaude playground prop weight"),
                        buttonSub("big_crate", "killclaude playground prop big_crate"),
                        buttonSub("stack", "killclaude playground prop stack"),
                        buttonSub("beam", "killclaude playground prop beam"),
                        buttonSub("wall", "killclaude playground prop wall"),
                        buttonSub("seesaw", "killclaude playground prop seesaw"),
                        buttonSub("jenga", "execute positioned " + JENGA_SPOT.getX() + " " + JENGA_SPOT.getY() + " " + JENGA_SPOT.getZ()
                                + " run sable spawn jenga 6"),
                        buttonSub("kick", "killclaude playground kick"),
                        buttonSub("clear_bodies", "killclaude playground clear"))),
                // Further left of the spawn (east), on the hub's edge, looking into the platform yard.
                new Console(new BlockPos(13, Y, -41), Direction.SOUTH, Direction.WEST, "platforms", Blocks.ORANGE_CONCRETE.defaultBlockState(),
                        ChatFormatting.GOLD, List.of(
                        buttonSub("plat_shuttle", "killclaude playground platform shuttle"),
                        buttonSub("plat_lift", "killclaude playground platform lift"),
                        buttonSub("plat_turntable", "killclaude playground platform turntable"),
                        buttonSub("plat_cargo", "killclaude playground platform cargo"),
                        buttonSub("plat_tokens", "killclaude playground platform tokens"),
                        buttonSub("plat_float", "killclaude playground platform float"),
                        buttonSub("plat_stop", "killclaude playground platform stop"))),
                // Behind the spawn (north edge of the hub), in front of the moves course.
                new Console(new BlockPos(-12, Y, -41), Direction.EAST, Direction.SOUTH, "moves", Blocks.CYAN_CONCRETE.defaultBlockState(),
                        ChatFormatting.DARK_AQUA, List.of(
                        buttonSub("moves_wall_kick", "execute as @p run killclaude playground moves wall_kick"),
                        buttonSub("moves_slam", "execute as @p run killclaude playground moves slam"),
                        buttonSub("moves_leap", "execute as @p run killclaude playground moves leap"),
                        buttonSub("moves_all", "execute as @p run killclaude playground moves all"),
                        buttonSub("moves_none", "execute as @p run killclaude playground moves none"),
                        buttonSub("moves_air_jump", "execute as @p run killclaude playground moves air_jump"),
                        buttonSub("moves_course", "execute as @p run killclaude playground moves course"))),
                // Behind the spawn, far right: baked rooms, stamped north of the moves course (ROOM_KIT §12).
                // A room button pressed again loads that room's next skin. The last three are the physics rooms.
                new Console(new BlockPos(4, Y, -41), Direction.EAST, Direction.SOUTH, "rooms", Blocks.LIME_CONCRETE.defaultBlockState(),
                        ChatFormatting.DARK_GREEN, List.of(
                        buttonSub("room_specimen", "execute as @p run killclaude room load dev/specimen"),
                        buttonSub("room_specimen_deep", "execute as @p run killclaude room load dev/specimen_deep"),
                        buttonSub("room_arena", "execute as @p run killclaude room load dev/arena"),
                        buttonSub("room_push", "execute as @p run killclaude room load dev/phys_push"),
                        buttonSub("room_tool", "execute as @p run killclaude room load dev/phys_tool"),
                        buttonSub("room_phys_arena", "execute as @p run killclaude room load dev/phys_arena"),
                        buttonSub("room_reset", "killclaude room reset"),
                        buttonSub("room_wave", "killclaude room wave"),
                        buttonSub("room_markers", "killclaude room markers"))),
                new Console(new BlockPos(-2, Y, -41), Direction.EAST, Direction.SOUTH, "locator", Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState(),
                        ChatFormatting.BLUE, List.of(
                        buttonSub("loc_teammates", "killclaude playground locator teammates"),
                        buttonSub("loc_downed", "killclaude playground locator downed"),
                        buttonSub("loc_guardian", "killclaude playground locator guardian"),
                        buttonSub("loc_chest", "killclaude playground locator chest"),
                        buttonSub("loc_exit", "killclaude playground locator exit"),
                        buttonSub("loc_clear", "killclaude playground locator clear"))));
    }

    public static List<PlacedButton> placedButtons() {
        List<PlacedButton> out = new java.util.ArrayList<>();
        for (Console console : layout()) {
            for (int i = 0; i < console.buttons().size(); i++) {
                Button button = console.buttons().get(i);
                out.add(new PlacedButton(console.category(), button.id(), button.command(), console.first().relative(console.along(), i).below()));
            }
        }
        return out;
    }

    private static void consoles(ServerLevel level) {
        for (Console console : layout()) console(level, console);
    }

    /**
     * A row of floor buttons with a labelled sign behind each. The command block sits one block under
     * the ground block the button is on: a button strongly powers the block it is attached to, and a
     * command block next to a strongly powered one would fire too, so the command blocks must not
     * be the blocks the buttons stand on.
     */
    private static void console(ServerLevel level, Console console) {
        Direction facing = console.facing();
        Component title = Component.translatable("killclaude.playground.cat." + console.category()).withStyle(console.color(), ChatFormatting.BOLD);
        BlockState buttonState = Blocks.STONE_BUTTON.defaultBlockState()
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        BlockState signState = Blocks.OAK_SIGN.defaultBlockState()
                .setValue(BlockStateProperties.ROTATION_16, RotationSegment.convertToSegment(facing));
        for (int i = 0; i < console.buttons().size(); i++) {
            Button button = console.buttons().get(i);
            BlockPos ground = console.first().relative(console.along(), i);
            level.setBlock(ground.below(), Blocks.COMMAND_BLOCK.defaultBlockState(), FLAGS);
            if (level.getBlockEntity(ground.below()) instanceof CommandBlockEntity commandBlock) {
                commandBlock.getCommandBlock().setCommand(button.command());
                commandBlock.setChanged();
            }
            level.setBlock(ground, console.base(), FLAGS);
            level.setBlock(ground.above(), buttonState, FLAGS);

            BlockPos signPos = ground.above().relative(facing.getOpposite());
            level.setBlock(signPos, signState, FLAGS);
            if (level.getBlockEntity(signPos) instanceof SignBlockEntity sign) {
                String key = "killclaude.playground.btn." + button.id();
                SignText text = new SignText()
                        .setMessage(0, title)
                        .setMessage(1, Component.translatable(key));
                if (button.sub()) text = text.setMessage(2, Component.translatable(key + ".sub"));
                sign.setText(text, true);
                // Waxed: right-clicking a label must not open the sign editor.
                sign.setWaxed(true);
                sign.setChanged();
            }
        }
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
