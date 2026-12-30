package com.killclaude.rooms.content.frontier.built.few_shot;

import com.killclaude.rooms.content.frontier.Frontier;
import com.killclaude.rooms.content.frontier.FrontierWalk;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RailShape;

/**
 * What stands on Few-Shot's stage (GAMES_AND_FINALE, "Few-Shot"): a set for each round, built of blocks behind the proscenium.
 * The back bar of a saloon, a rail line through the desert at noon, and a camp at night. The first is what the hall is built
 * with; all three are stages of the site, and {@link #show} changes one for another while the game runs.
 */
public final class Sets {
    private Sets() {}

    private static final int F = Frontier.FLOOR;
    /** The stage, inside: from behind the proscenium to the far wall, the width of the hall, floor to ceiling. */
    public static final int X0 = 37, X1 = Gallery.X1 - 1, Z0 = Gallery.Z0 + 1, Z1 = Gallery.Z1 - 1, TOP = F + Gallery.HIGH - 1;

    /** The back bar: its wall, the shelf the bottles stand on, and the bar that mugs slide along. */
    public static final int BAR_WALL = 48, SHELF = 47, BAR = 41;
    /** The rail line: the trestle the train crosses, and the rocks somebody hides behind. */
    public static final int TRESTLE = 52, ROCKS = 42;
    public static final int[] ROCK_Z = {80, 85, 90, 95};
    /** The camp: the rope its lanterns hang from. */
    public static final int ROPE = 48, ROPE_Y = F + 9;

    /** The curtain that hides a change: across the arch, between the valance's two ends. */
    public static final int CURTAIN_Z0 = Gallery.Z0 + 4, CURTAIN_Z1 = Gallery.Z1 - 4, CURTAIN_HIGH = 8;
    /** Ticks a row of the curtain takes, how long it stays down, and both together one way. */
    private static final int ROW_TICKS = 2, DOWN = CURTAIN_HIGH * ROW_TICKS, HELD = 14;

    /** Which set stands in the world, or 0 when nobody knows: after a load, or in a new land. And which is wanted. */
    private static int shown, wanted;
    /** How far the change has got, or -1 when the curtain is up. */
    private static int change = -1;

    static void forget() {
        shown = wanted = 0;
        change = -1;
    }

    /** For a test: which set stands, and whether the curtain is on the move. */
    public static int standing() {
        return shown;
    }

    public static boolean changing() {
        return change >= 0;
    }

    static void build(Site site, Sculpt s) {
        // For pictures without a game (levelViews), which can't change a stage: -Dkillclaude.views.few_shot_set=2 builds that set in.
        paint(s, Integer.getInteger("killclaude.views.few_shot_set", 1));
        for (int set = 1; set <= 3; set++) {
            int which = set;
            site.stage("few_shot_set_" + set, o -> paint(o, which));
        }
    }

    /**
     * The set for this round, if another stands there. The curtain comes down, the set is changed behind it and it goes up
     * again ({@link #tick}), so the change is something you see. The first time in a land there is nothing to hide.
     */
    static void show(ServerLevel level, int set) {
        if (wanted == set) return;
        if (shown == 0) {
            if (!paintNow(level, set)) return;
            wanted = set;
            // A curtain left down by a game that stopped under it goes up.
            curtain(level, 0);
            return;
        }
        wanted = set;
        if (change < 0) change = 0;
        // Already going up again: back down from where it is.
        else if (change > DOWN) change = Math.max(0, DOWN + HELD + DOWN - change);
        sound(level, SoundEvents.WOOL_PLACE, 0.6f);
    }

    static void tick(ServerLevel level) {
        if (change < 0) return;
        change++;
        if (change <= DOWN) {
            if (change % ROW_TICKS == 0) {
                curtain(level, change / ROW_TICKS);
                sound(level, SoundEvents.WOOL_PLACE, 0.5f + change * 0.02f);
            }
            return;
        }
        if (change == DOWN + HELD / 2 && shown != wanted && paintNow(level, wanted)) sound(level, SoundEvents.CHEST_CLOSE, 0.7f);
        int up = change - DOWN - HELD;
        if (up <= 0) return;
        if (up % ROW_TICKS == 0) curtain(level, CURTAIN_HIGH - up / ROW_TICKS);
        if (up >= DOWN) {
            change = -1;
            sound(level, SoundEvents.NOTE_BLOCK_BELL.value(), 1.6f);
        }
    }

    private static void sound(ServerLevel level, SoundEvent sound, float pitch) {
        level.playSound(null, BlockPos.containing(FrontierWalk.world(Gallery.ARCH, F + 5, 88.5)), sound, SoundSource.BLOCKS, 2, pitch);
    }

    /** So many rows down from the top, with a gold hem. The valance's ends stay where the curtain has not reached. */
    private static void curtain(ServerLevel level, int rows) {
        int hem = F + CURTAIN_HIGH - rows + 1;
        for (int z = CURTAIN_Z0; z <= CURTAIN_Z1; z++) for (int y = F + 1; y <= F + CURTAIN_HIGH; y++) {
            boolean valance = (z == CURTAIN_Z0 || z == CURTAIN_Z1) && y >= F + CURTAIN_HIGH - 1;
            Block block = y > hem ? Math.floorMod(z, 3) == 0 ? Blocks.RED_CONCRETE : Blocks.RED_WOOL
                    : y == hem ? Blocks.GOLD_BLOCK : valance ? Blocks.RED_WOOL : Blocks.AIR;
            put(level, new BlockPos(Gallery.ARCH, y, z).offset(Frontier.ORIGIN), block.defaultBlockState());
        }
    }

    /** As it is written, with no word to the neighbours: a fence that is a post stays a post. */
    private static void put(ServerLevel level, BlockPos at, BlockState state) {
        if (level.getBlockState(at) != state) level.setBlock(at, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private static boolean paintNow(ServerLevel level, int set) {
        Site site = FrontierWalk.site();
        Site.Stage stage = site == null ? null : site.stages.get("few_shot_set_" + set);
        if (stage == null) return false;
        shown = set;
        stage.blocks().forEach((local, state) -> put(level, local.offset(Frontier.ORIGIN), state));
        return true;
    }

    private static void paint(Sculpt s, int set) {
        s.box(X0, F + 1, Z0, X1, TOP, Z1, Blocks.AIR);
        switch (set) {
            case 1 -> saloon(s);
            case 2 -> desert(s);
            default -> camp(s);
        }
        // Light that nobody sees, evenly: a target in the dark is nobody's fault but ours. Less of it at night.
        if (!Gallery.LIGHTS) return;
        BlockState light = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, set == 3 ? 12 : 15);
        int back = set == 1 ? BAR_WALL - 1 : X1 - 2;
        for (int x = X0 + 1; x <= back; x += 4) for (int z = Z0 + 2; z < Z1; z += 4) for (int y : new int[] {F + 4, F + 9}) {
            if (s.v.isAir(x, y, z)) s.set(x, y, z, light);
        }
    }

    // ---- 1: the back bar ------------------------------------------------------------------------------

    private static void saloon(Sculpt s) {
        for (int x = X0; x <= X1; x++) for (int z = Z0; z <= Z1; z++) s.set(x, F, z, (x + z) % 2 == 0 ? Blocks.SPRUCE_PLANKS : Blocks.DARK_OAK_PLANKS);
        // Red paper over dark panelling, on the back wall and both sides, under a ceiling with beams.
        for (int y = F + 1; y < TOP; y++) {
            for (int z = Z0; z <= Z1; z++) s.set(BAR_WALL, y, z, paper(y, z));
            for (int x = X0; x < BAR_WALL; x++) for (int z : new int[] {Z0, Z1}) s.set(x, y, z, paper(y, x));
        }
        s.box(X0, TOP, Z0, BAR_WALL, TOP, Z1, Blocks.SPRUCE_PLANKS);
        for (int x = X0 + 2; x < BAR_WALL; x += 4) s.box(x, TOP, Z0, x, TOP, Z1, log(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.Z));
        // Windows in the side walls with the evening in them.
        for (int z : new int[] {Z0, Z1}) for (int x : new int[] {X0 + 2, X0 + 7}) {
            s.box(x - 1, F + 4, z, x + 2, F + 8, z, Blocks.STRIPPED_DARK_OAK_WOOD);
            s.box(x, F + 5, z, x + 1, F + 7, z, Blocks.OCHRE_FROGLIGHT);
            s.box(x, F + 6, z, x + 1, F + 6, z, Blocks.ORANGE_STAINED_GLASS);
        }
        // The mirror behind the shelves: dark, so that a bottle stands out against it, with two streaks of shine, in gold.
        s.box(BAR_WALL, F + 2, 82, BAR_WALL, F + 8, 94, Blocks.GOLD_BLOCK);
        s.box(BAR_WALL, F + 2, 83, BAR_WALL, F + 7, 93, Blocks.GRAY_CONCRETE);
        for (int k = 0; k < 6; k++) s.box(BAR_WALL, F + 2 + k, 84 + k, BAR_WALL, F + 2 + k, 85 + k, Blocks.LIGHT_GRAY_CONCRETE);
        // Three shelves across it, their posts, and a carved crown.
        for (int y : new int[] {F + 2, F + 4, F + 6}) s.box(SHELF, y, Z0 + 1, SHELF, y, Z1 - 1, Sculpt.slab(Blocks.SPRUCE_SLAB, true));
        for (int z : new int[] {Z0 + 1, 82, 94, Z1 - 1}) s.box(SHELF, F + 1, z, SHELF, F + 8, z, log(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Y));
        s.box(SHELF, F + 8, Z0 + 1, SHELF, F + 8, Z1 - 1, Blocks.STRIPPED_SPRUCE_WOOD);
        s.box(SHELF, F + 9, Z0 + 1, SHELF, F + 9, Z1 - 1, Sculpt.stairs(Blocks.SPRUCE_STAIRS, Direction.EAST, true));
        for (int z = Z0 + 2; z < Z1 - 1; z++) if (z != 82 && z != 94 && z % 3 != 0) s.set(SHELF, F + 1, z, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        // Over the crown, a longhorn's skull: horns out and up, two holes for eyes.
        for (int k = 1; k <= 5; k++) for (int side : new int[] {-1, 1}) s.set(SHELF, F + 10 + (k > 3 ? 1 : 0), 88 + side * k, log(Blocks.BONE_BLOCK, Direction.Axis.Z));
        for (int side : new int[] {-1, 1}) s.set(SHELF, F + 11, 88 + side * 6, Blocks.BONE_BLOCK);
        s.box(SHELF, F + 10, 87, SHELF, F + 11, 89, Blocks.SMOOTH_QUARTZ);
        s.box(SHELF, F + 8, 88, SHELF, F + 9, 88, Blocks.SMOOTH_QUARTZ);
        for (int z : new int[] {87, 89}) s.set(SHELF, F + 10, z, Blocks.COAL_BLOCK);
        // Posters of somebody wanted, either side.
        for (int z : new int[] {Z0 + 2, Z1 - 3}) {
            s.box(BAR_WALL - 1, F + 9, z, BAR_WALL - 1, F + 11, z + 1, Blocks.STRIPPED_BIRCH_WOOD);
            s.set(BAR_WALL - 1, F + 10, z + (z > 88 ? 0 : 1), Blocks.BROWN_WOOL);
        }
        // The bar: panelled, a pale top that the mugs slide on, stools before it.
        for (int z = Z0 + 2; z <= Z1 - 2; z++) {
            s.set(BAR, F + 1, z, z % 4 == 0 ? log(Blocks.STRIPPED_OAK_LOG, Direction.Axis.Y) : log(Blocks.STRIPPED_MANGROVE_LOG, Direction.Axis.Y));
            s.set(BAR, F + 2, z, Sculpt.slab(Blocks.OAK_SLAB, false));
        }
        for (int z = Z0 + 3; z < Z1 - 2; z += 4) {
            s.set(BAR - 2, F + 1, z, Blocks.DARK_OAK_FENCE);
            s.set(BAR - 2, F + 2, z, Blocks.RED_CARPET);
        }
        // A piano at one end of the room, low, with a candle; casks stacked at the other.
        s.box(X0 + 1, F + 1, Z0 + 1, X0 + 1, F + 2, Z0 + 2, Blocks.DARK_OAK_PLANKS);
        for (int k = 0; k < 2; k++) s.set(X0, F + 1, Z0 + 1 + k, Sculpt.slab(k == 1 ? Blocks.BLACKSTONE_SLAB : Blocks.QUARTZ_SLAB, false));
        s.set(X0 + 1, F + 3, Z0 + 1, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3).setValue(BlockStateProperties.LIT, true));
        for (int z = Z1 - 3; z <= Z1 - 1; z++) {
            s.set(X0 + 2, F + 1, z, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
            if (z > Z1 - 3) s.set(X0 + 2, F + 2, z, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        }
        // Two wheels of lamps.
        for (int z : new int[] {80, 96}) {
            s.set(44, TOP - 1, z, Blocks.CHAIN);
            s.box(43, F + 10, z, 45, F + 10, z, Blocks.DARK_OAK_FENCE);
            s.box(44, F + 10, z - 1, 44, F + 10, z + 1, Blocks.DARK_OAK_FENCE);
            for (int[] tip : new int[][] {{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) s.set(44 + tip[0], F + 9, z + tip[1], Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        }
    }

    private static BlockState log(Block block, Direction.Axis axis) {
        return block.defaultBlockState().setValue(BlockStateProperties.AXIS, axis);
    }

    private static Block paper(int y, int along) {
        if (y <= F + 2) return Blocks.DARK_OAK_PLANKS;
        if (y == F + 3 || y >= TOP - 1) return Blocks.STRIPPED_DARK_OAK_WOOD;
        return along % 4 == 0 ? Blocks.MANGROVE_PLANKS : Blocks.RED_TERRACOTTA;
    }

    // ---- 2: the rail line -----------------------------------------------------------------------------

    /** The far range, a height for each block across. */
    private static final int[] RANGE = {4, 5, 6, 6, 6, 4, 3, 2, 2, 3, 5, 5, 5, 4, 2, 2, 3, 3, 5, 6, 6, 6, 5};
    private static final Block[] BANDS = {Blocks.TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.RED_TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.YELLOW_TERRACOTTA, Blocks.WHITE_TERRACOTTA,
            Blocks.ORANGE_TERRACOTTA, Blocks.RED_TERRACOTTA, Blocks.BROWN_TERRACOTTA, Blocks.ORANGE_TERRACOTTA};

    private static void desert(Sculpt s) {
        for (int x = X0; x <= X1; x++) for (int z = Z0; z <= Z1; z++) {
            int speck = Math.floorMod(x * 31 + z * 17 + x * z, 11);
            s.set(x, F, z, speck < 2 ? Blocks.SANDSTONE : speck == 2 ? Blocks.TERRACOTTA : Blocks.SMOOTH_SANDSTONE);
        }
        sky(s, Blocks.LIGHT_BLUE_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, F + 5);
        // The sun, round, and two clouds with flat bottoms.
        s.box(X1 - 1, F + 8, 93, X1 - 1, F + 10, 97, Blocks.YELLOW_CONCRETE);
        s.box(X1 - 1, F + 7, 94, X1 - 1, F + 11, 96, Blocks.YELLOW_CONCRETE);
        s.box(X1 - 1, F + 8, 94, X1 - 1, F + 10, 96, Blocks.OCHRE_FROGLIGHT);
        for (int z : new int[] {79, 87}) {
            s.box(X1 - 1, F + 10, z, X1 - 1, F + 10, z + 4, Blocks.WHITE_WOOL);
            s.box(X1 - 1, F + 11, z + 1, X1 - 1, F + 11, z + 3, Blocks.WHITE_WOOL);
        }
        // A far range, and buttes in bands standing out of the plain before it.
        for (int z = Z0; z <= Z1; z++) for (int h = 1; h <= RANGE[z - Z0]; h++) s.set(X1 - 1, F + h, z, h <= 2 ? Blocks.BROWN_TERRACOTTA : Blocks.PINK_TERRACOTTA);
        butte(s, 57, 80, 85, 9);
        butte(s, 56, 91, 93, 10);
        butte(s, 58, 87, 89, 5);
        // Cactus as they stand in pictures, with arms: behind the line, and one at each end in front.
        saguaro(s, 54, 85, 8);
        saguaro(s, 55, 89, 5);
        // In front, small ones against the walls, out of the way of every shot.
        for (int z : new int[] {Z0 + 1, Z1 - 1}) s.box(39, F + 1, z, 39, F + 2, z, Blocks.GREEN_CONCRETE);
        // A water tower at one end, and a wind pump at the other.
        for (int x : new int[] {53, 55}) for (int z : new int[] {95, 97}) s.box(x, F + 1, z, x, F + 4, z, Blocks.SPRUCE_FENCE);
        s.box(53, F + 5, 95, 55, F + 7, 97, Blocks.STRIPPED_SPRUCE_WOOD);
        s.box(53, F + 6, 95, 55, F + 6, 97, Blocks.DARK_OAK_PLANKS);
        s.box(53, F + 8, 95, 55, F + 8, 97, Sculpt.slab(Blocks.MANGROVE_SLAB, false));
        s.set(54, F + 8, 96, Blocks.MANGROVE_PLANKS);
        s.box(54, F + 1, 80, 54, F + 8, 80, Blocks.SPRUCE_FENCE);
        s.box(53, F + 6, 80, 53, F + 10, 80, Blocks.STRIPPED_BIRCH_WOOD);
        s.box(53, F + 8, 78, 53, F + 8, 82, Blocks.STRIPPED_BIRCH_WOOD);
        s.set(53, F + 8, 80, Blocks.DARK_OAK_PLANKS);
        // The trestle, wall to wall, on crossed legs, and the wire beside it.
        for (int z = Z0; z <= Z1; z++) {
            s.set(TRESTLE, F + 3, z, Blocks.DARK_OAK_PLANKS);
            s.set(TRESTLE, F + 4, z, Blocks.RAIL.defaultBlockState().setValue(BlockStateProperties.RAIL_SHAPE, RailShape.NORTH_SOUTH));
            if ((z - Z0) % 3 == 1) {
                s.box(TRESTLE, F + 1, z, TRESTLE, F + 2, z, Blocks.DARK_OAK_FENCE);
                s.set(TRESTLE - 1, F + 1, z, Sculpt.stairs(Blocks.DARK_OAK_STAIRS, Direction.EAST, false));
            }
        }
        for (int z : new int[] {83, 94}) {
            s.box(TRESTLE + 1, F + 1, z, TRESTLE + 1, F + 8, z, Blocks.SPRUCE_FENCE);
            s.box(TRESTLE + 1, F + 8, z - 1, TRESTLE + 1, F + 8, z + 1, Sculpt.slab(Blocks.SPRUCE_SLAB, true));
        }
        // Boulders to hide behind, no two alike, never over two high where somebody stands up.
        for (int i = 0; i < ROCK_Z.length; i++) boulder(s, ROCK_Z[i], i);
        // Dry brush.
        for (int[] at : new int[][] {{39, 83}, {45, 82}, {46, 88}, {39, 93}, {49, 98}, {48, 78}}) {
            s.set(at[0], F, at[1], Blocks.TERRACOTTA);
            s.set(at[0], F + 1, at[1], Blocks.DEAD_BUSH);
        }
    }

    private static void butte(Sculpt s, int x, int z0, int z1, int high) {
        for (int h = 1; h <= high; h++) {
            // Wider at the foot.
            int out = h <= 2 ? 1 : 0;
            s.box(x - out, F + h, z0 - out, x + 2, F + h, z1 + out, BANDS[h - 1]);
        }
    }

    private static void saguaro(Sculpt s, int x, int z, int high) {
        s.box(x, F + 1, z, x, F + high, z, Blocks.GREEN_CONCRETE);
        s.box(x, F + high - 3, z - 2, x, F + high - 3, z - 1, Blocks.GREEN_CONCRETE);
        s.box(x, F + high - 2, z - 2, x, F + high - 1, z - 2, Blocks.GREEN_CONCRETE);
        s.box(x, F + high - 2, z + 1, x, F + high - 2, z + 2, Blocks.GREEN_CONCRETE);
        s.set(x, F + high - 1, z + 2, Blocks.GREEN_CONCRETE);
    }

    private static void boulder(Sculpt s, int z, int which) {
        Block[] stone = {Blocks.RED_SANDSTONE, Blocks.TERRACOTTA, Blocks.BROWN_TERRACOTTA, Blocks.RED_SANDSTONE};
        s.box(ROCKS, F + 1, z, ROCKS + 1, F + 2, z + 1, stone[which]);
        s.set(ROCKS, F + 2, z + which % 2, Blocks.GRANITE);
        s.set(ROCKS, F + 1, z - 1, Sculpt.stairs(Blocks.RED_SANDSTONE_STAIRS, Direction.SOUTH, false));
        s.set(ROCKS, F + 1, z + 2, Sculpt.stairs(Blocks.RED_SANDSTONE_STAIRS, Direction.NORTH, false));
        s.set(ROCKS - 1, F + 1, z + (which + 1) % 2, Sculpt.slab(Blocks.RED_SANDSTONE_SLAB, false));
    }

    /** The far wall, both sides and overhead, painted as sky: paler up to a given height. */
    private static void sky(Sculpt s, Block low, Block high, int split) {
        for (int y = F + 1; y <= TOP; y++) {
            Block paint = y <= split ? low : high;
            s.box(X1, y, Z0, X1, y, Z1, paint);
            s.box(X0, y, Z0, X1, y, Z0, paint);
            s.box(X0, y, Z1, X1, y, Z1, paint);
        }
        s.box(X0, TOP, Z0, X1, TOP, Z1, high);
    }

    // ---- 3: the camp at night -------------------------------------------------------------------------

    private static final int[] HILLS = {3, 4, 5, 6, 6, 5, 4, 3, 3, 3, 4, 5, 7, 8, 7, 6, 4, 3, 4, 5, 5, 4, 3};
    /** Stars on the far wall: {z, above the floor}. */
    private static final int[][] STARS = {{78, 10}, {80, 8}, {82, 11}, {85, 9}, {86, 11}, {88, 10}, {91, 9}, {93, 11}, {95, 8}, {96, 11}, {98, 10}, {79, 6}, {90, 7}, {97, 7}};

    private static void camp(Sculpt s) {
        for (int x = X0; x <= X1; x++) for (int z = Z0; z <= Z1; z++) {
            int speck = Math.floorMod(x * 7 + z * 13 + x * z, 9);
            s.set(x, F, z, speck < 3 ? Blocks.ROOTED_DIRT : speck == 3 ? Blocks.PODZOL : Blocks.COARSE_DIRT);
        }
        // The Barker's rail.
        s.box((int) FewShot.BARKER_X, F, Z0 + 1, (int) FewShot.BARKER_X, F, Z1 - 1, Blocks.POLISHED_DEEPSLATE);
        sky(s, Blocks.BLUE_CONCRETE, Blocks.BLUE_CONCRETE, F + 4);
        // Stars: the tips of end rods, which are small as stars are.
        for (int[] star : STARS) s.set(X1 - 1, F + star[1], star[0], rod(Direction.WEST));
        for (int x = X0 + 3; x < X1 - 1; x += 3) {
            s.set(x, F + 7 + Math.floorMod(x * 5, 4), Z0 + 1, rod(Direction.SOUTH));
            s.set(x, F + 7 + Math.floorMod(x * 3, 4), Z1 - 1, rod(Direction.NORTH));
            s.set(x, TOP - 1, Z0 + 3 + Math.floorMod(x * 7, 17), rod(Direction.DOWN));
        }
        // A thick sickle of a moon, warm and bright.
        for (int[] cell : new int[][] {{11, 82}, {11, 83}, {10, 81}, {10, 82}, {9, 80}, {9, 81}, {8, 80}, {8, 81}, {7, 81}, {7, 82}, {6, 82}, {6, 83}}) {
            s.set(X1 - 1, F + cell[0], cell[1], Blocks.OCHRE_FROGLIGHT);
        }
        // Black hills, and pines standing before them.
        for (int z = Z0; z <= Z1; z++) s.box(X1 - 2, F + 1, z, X1 - 2, F + HILLS[z - Z0], z, Blocks.BLACK_CONCRETE);
        pine(s, 56, 79, 7);
        pine(s, 55, 83, 5);
        pine(s, 57, 93, 6);
        pine(s, 55, 97, 8);
        // Two tents of tan canvas, their fronts open and a lamp inside each.
        for (int middle : new int[] {82, 94}) {
            for (int h = 0; h < 3; h++) {
                s.box(49, F + 1 + h, middle - 3 + h, 52, F + 1 + h, middle - 3 + h, Sculpt.stairs(Blocks.SANDSTONE_STAIRS, Direction.SOUTH, false));
                s.box(49, F + 1 + h, middle + 3 - h, 52, F + 1 + h, middle + 3 - h, Sculpt.stairs(Blocks.SANDSTONE_STAIRS, Direction.NORTH, false));
                // The back wall.
                s.box(52, F + 1 + h, middle - 2 + h, 52, F + 1 + h, middle + 2 - h, Blocks.CUT_SANDSTONE);
            }
            s.box(49, F + 4, middle, 52, F + 4, middle, Sculpt.slab(Blocks.SANDSTONE_SLAB, false));
            s.set(51, F + 1, middle, Blocks.LANTERN);
        }
        // A covered wagon side on behind the fire: a bed on two wheels, a round back of canvas with its hoops.
        s.box(54, F + 2, 85, 55, F + 2, 91, Blocks.SPRUCE_PLANKS);
        s.box(54, F + 3, 85, 55, F + 4, 91, Blocks.WHITE_WOOL);
        s.box(54, F + 5, 86, 55, F + 5, 90, Blocks.WHITE_WOOL);
        for (int z : new int[] {85, 90}) {
            // Four stairs, their notches out: as near round as a wheel of two blocks gets.
            s.set(53, F + 1, z, Sculpt.stairs(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, true));
            s.set(53, F + 1, z + 1, Sculpt.stairs(Blocks.DARK_OAK_STAIRS, Direction.NORTH, true));
            s.set(53, F + 2, z, Sculpt.stairs(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false));
            s.set(53, F + 2, z + 1, Sculpt.stairs(Blocks.DARK_OAK_STAIRS, Direction.NORTH, false));
        }
        // The fire, a pot over it, logs to sit on, crates and hay.
        for (int z : new int[] {86, 88, 90}) s.set(46, F + 1, z, Blocks.CAMPFIRE);
        for (int z : new int[] {87, 89}) s.box(46, F + 1, z, 46, F + 2, z, Blocks.SPRUCE_FENCE);
        s.box(46, F + 3, 87, 46, F + 3, 89, Blocks.SPRUCE_FENCE);
        s.set(46, F + 2, 88, Blocks.CAULDRON);
        for (int z : new int[] {84, 91}) s.box(44, F + 1, z, 44, F + 1, z + 1, log(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Z));
        s.box(39, F + 1, Z0 + 3, 39, F + 2, Z0 + 3, Blocks.BARREL);
        s.set(39, F + 1, Z0 + 4, Blocks.BARREL);
        s.box(39, F + 1, Z1 - 4, 39, F + 1, Z1 - 3, Blocks.HAY_BLOCK);
        // The rope of lanterns, from pole to pole. The lanterns themselves are targets.
        for (int z : new int[] {Z0 + 1, Z1 - 1}) s.box(ROPE, F + 1, z, ROPE, ROPE_Y, z, Blocks.SPRUCE_FENCE);
        s.box(ROPE, ROPE_Y, Z0 + 2, ROPE, ROPE_Y, Z1 - 2, Blocks.CHAIN.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
    }

    private static BlockState rod(Direction facing) {
        return Blocks.END_ROD.defaultBlockState().setValue(BlockStateProperties.FACING, facing);
    }

    private static void pine(Sculpt s, int x, int z, int high) {
        s.box(x, F + 1, z, x, F + 2, z, Blocks.SPRUCE_LOG);
        BlockState needles = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
        for (int h = 2; h <= high; h++) {
            int out = Math.max(0, (high - h + (h % 2 == 0 ? 1 : 0)) / 2);
            s.box(x, F + h, Math.max(Z0 + 1, z - Math.min(2, out)), x, F + h, Math.min(Z1 - 1, z + Math.min(2, out)), needles);
            if (out > 0) s.set(x - 1, F + h, z, needles);
        }
    }
}
