package com.killclaude.rooms.content.frontier.built.few_shot;

import com.killclaude.rooms.content.frontier.Frontier;
import com.killclaude.rooms.content.frontier.FrontierWalk;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;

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

    /** Which set stands in the world, or 0 when nobody knows: after a load, or in a new land. */
    private static int shown;

    static void forget() {
        shown = 0;
    }

    static void build(Site site, Sculpt s) {
        // For pictures without a game (levelViews), which can't change a stage: -Dkillclaude.views.few_shot_set=2 builds that set in.
        paint(s, Integer.getInteger("killclaude.views.few_shot_set", 1));
        for (int set = 1; set <= 3; set++) {
            int which = set;
            site.stage("few_shot_set_" + set, o -> paint(o, which));
        }
    }

    /** The set for this round, if another stands there. With a puff across the stage, as a scene is changed. */
    static void show(ServerLevel level, int set) {
        if (shown == set) return;
        Site site = FrontierWalk.site();
        Site.Stage stage = site == null ? null : site.stages.get("few_shot_set_" + set);
        if (stage == null) return;
        boolean first = shown == 0;
        shown = set;
        // As they are written, with no word to the neighbours: a fence that is a post stays a post.
        stage.blocks().forEach((local, state) -> {
            BlockPos at = local.offset(Frontier.ORIGIN);
            if (level.getBlockState(at) != state) level.setBlock(at, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        });
        if (first) return;
        for (int z = Z0 + 1; z < Z1; z += 2) for (int y = F + 2; y < TOP - 2; y += 3) {
            Vec3 at = FrontierWalk.world(X0 + 0.5, y, z + 0.5);
            level.sendParticles(ParticleTypes.POOF, at.x, at.y, at.z, 3, 0.2, 0.6, 0.6, 0.02);
        }
        level.playSound(null, BlockPos.containing(FrontierWalk.world(X0, F + 4, 88)), SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 3, 0.6f);
        level.playSound(null, BlockPos.containing(FrontierWalk.world(X0, F + 4, 88)), SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 2, 0.7f);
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
        for (int x = X0; x <= BAR_WALL; x++) for (int z = Z0; z <= Z1; z++) s.set(x, F, z, (x + z) % 2 == 0 ? Blocks.SPRUCE_PLANKS : Blocks.DARK_OAK_PLANKS);
        // Red paper over dark boards, on the back wall and both sides.
        for (int y = F + 1; y <= TOP; y++) {
            for (int z = Z0; z <= Z1; z++) s.set(BAR_WALL, y, z, paper(y, z));
            for (int x = X0; x < BAR_WALL; x++) for (int z : new int[] {Z0, Z1}) s.set(x, y, z, paper(y, x));
        }
        // The mirror, in gold.
        s.box(BAR_WALL, F + 3, 82, BAR_WALL, F + 9, 94, Blocks.GOLD_BLOCK);
        s.box(BAR_WALL, F + 4, 83, BAR_WALL, F + 8, 93, Blocks.LIGHT_BLUE_STAINED_GLASS);
        s.box(BAR_WALL + 1, F + 4, 83, BAR_WALL + 1, F + 8, 93, Blocks.QUARTZ_BLOCK);
        // Three shelves across it, and their posts.
        for (int y : new int[] {F + 2, F + 4, F + 6}) s.box(SHELF, y, Z0 + 1, SHELF, y, Z1 - 1, Sculpt.slab(Blocks.DARK_OAK_SLAB, true));
        for (int z : new int[] {Z0 + 1, 82, 94, Z1 - 1}) s.box(SHELF, F + 1, z, SHELF, F + 8, z, Blocks.STRIPPED_DARK_OAK_WOOD);
        s.box(SHELF, F + 9, Z0 + 1, SHELF, F + 9, Z1 - 1, Sculpt.stairs(Blocks.DARK_OAK_STAIRS, Direction.EAST, true));
        for (int z = Z0 + 2; z < Z1 - 1; z++) if (z != 82 && z != 94 && z % 3 != 0) s.set(SHELF, F + 1, z, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        // The bar, with a brass rail and stools.
        s.box(BAR, F + 1, Z0 + 2, BAR, F + 1, Z1 - 2, Blocks.STRIPPED_MANGROVE_WOOD);
        s.box(BAR, F + 2, Z0 + 2, BAR, F + 2, Z1 - 2, Sculpt.slab(Blocks.POLISHED_BLACKSTONE_SLAB, false));
        for (int z = Z0 + 3; z < Z1 - 2; z += 4) {
            s.set(BAR - 2, F + 1, z, Blocks.DARK_OAK_FENCE);
            s.set(BAR - 2, F + 2, z, Blocks.RED_CARPET);
        }
        // Two wheels of lamps.
        for (int z : new int[] {83, 93}) {
            s.box(44, F + 11, z, 44, TOP, z, Blocks.CHAIN);
            s.box(43, F + 10, z, 45, F + 10, z, Blocks.DARK_OAK_FENCE);
            s.box(44, F + 10, z - 1, 44, F + 10, z + 1, Blocks.DARK_OAK_FENCE);
            for (int[] tip : new int[][] {{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) s.set(44 + tip[0], F + 9, z + tip[1], Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        }
    }

    private static Block paper(int y, int along) {
        if (y <= F + 2) return Blocks.DARK_OAK_PLANKS;
        if (y == F + 3 || y == TOP) return Blocks.STRIPPED_DARK_OAK_WOOD;
        return along % 3 == 0 ? Blocks.CRIMSON_PLANKS : Blocks.RED_TERRACOTTA;
    }

    // ---- 2: the rail line -----------------------------------------------------------------------------

    private static final int[] MESA = {8, 8, 9, 9, 9, 7, 6, 6, 7, 10, 10, 10, 10, 8, 6, 5, 5, 6, 8, 8, 9, 9, 7};
    private static final int[] DUNE = {3, 3, 4, 4, 3, 2, 1, 1, 1, 2, 2, 3, 3, 2, 1, 1, 1, 1, 2, 3, 3, 4, 4};
    private static final Block[] BANDS = {Blocks.TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.RED_TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.YELLOW_TERRACOTTA, Blocks.WHITE_TERRACOTTA,
            Blocks.ORANGE_TERRACOTTA, Blocks.RED_TERRACOTTA};

    private static void desert(Sculpt s) {
        s.box(X0, F, Z0, X1, F, Z1, Blocks.SMOOTH_SANDSTONE);
        sky(s, Blocks.LIGHT_BLUE_CONCRETE);
        // The sun, and three clouds.
        s.box(X1 - 1, F + 10, 92, X1 - 1, F + 12, 94, Blocks.YELLOW_CONCRETE);
        s.set(X1 - 1, F + 11, 93, Blocks.SHROOMLIGHT);
        s.box(X1 - 1, F + 11, 79, X1 - 1, F + 11, 84, Blocks.WHITE_WOOL);
        s.box(X1 - 1, F + 12, 80, X1 - 1, F + 12, 82, Blocks.WHITE_WOOL);
        s.box(X1 - 1, F + 12, 86, X1 - 1, F + 12, 89, Blocks.WHITE_WOOL);
        // Mesas far off, in their bands, and red dunes before them.
        for (int z = Z0; z <= Z1; z++) {
            for (int h = 1; h <= MESA[z - Z0]; h++) s.set(X1 - 1, F + h, z, BANDS[Math.max(0, h - 3)]);
            for (int h = 1; h <= DUNE[z - Z0]; h++) s.box(X1 - 4, F + h, z, X1 - 2 - (h > 2 ? 1 : 0), F + h, z, h == DUNE[z - Z0] ? Blocks.SMOOTH_RED_SANDSTONE : Blocks.RED_SANDSTONE);
        }
        // The trestle, wall to wall, and the wire beside it.
        for (int z = Z0; z <= Z1; z++) {
            s.set(TRESTLE, F + 3, z, Blocks.SPRUCE_PLANKS);
            s.set(TRESTLE, F + 4, z, Blocks.RAIL.defaultBlockState().setValue(BlockStateProperties.RAIL_SHAPE, RailShape.NORTH_SOUTH));
            if ((z - Z0) % 3 == 1) {
                s.box(TRESTLE, F + 1, z, TRESTLE, F + 2, z, Blocks.SPRUCE_FENCE);
                s.set(TRESTLE - 1, F + 1, z, Sculpt.stairs(Blocks.SPRUCE_STAIRS, Direction.EAST, false));
            }
        }
        for (int z : new int[] {82, 94}) {
            s.box(TRESTLE + 2, F + 1, z, TRESTLE + 2, F + 8, z, Blocks.SPRUCE_FENCE);
            s.box(TRESTLE + 2, F + 8, z - 1, TRESTLE + 2, F + 8, z + 1, Sculpt.slab(Blocks.SPRUCE_SLAB, true));
        }
        // Rocks to hide behind, each two high with a ledge on top.
        for (int z : ROCK_Z) {
            s.box(ROCKS, F + 1, z, ROCKS + 1, F + 2, z + 1, Blocks.SMOOTH_RED_SANDSTONE);
            s.box(ROCKS, F + 1, z - 1, ROCKS, F + 1, z + 2, Blocks.RED_SANDSTONE);
            s.set(ROCKS + 1, F + 1, z + 2, Blocks.TERRACOTTA);
        }
        // Cactus needs sand under it and nothing beside it.
        int[][] cacti = {{46, 83, 3}, {48, 93, 2}, {45, 88, 2}, {56, 80, 3}, {55, 91, 2}, {39, 78, 2}, {39, 98, 3}};
        for (int[] c : cacti) {
            s.set(c[0], F + 1, c[1], Blocks.SAND);
            s.box(c[0], F + 2, c[1], c[0], F + 1 + c[2], c[1], Blocks.CACTUS);
        }
    }

    /** The far wall and both sides, painted as sky. */
    private static void sky(Sculpt s, Block sky) {
        s.box(X1, F + 1, Z0, X1, TOP, Z1, sky);
        s.box(X0, F + 1, Z0, X1, TOP, Z0, sky);
        s.box(X0, F + 1, Z1, X1, TOP, Z1, sky);
    }

    // ---- 3: the camp at night -------------------------------------------------------------------------

    private static final int[] HILLS = {3, 4, 4, 5, 5, 4, 3, 3, 2, 2, 3, 4, 5, 6, 6, 5, 4, 3, 3, 4, 4, 3, 2};
    /** Stars: {z, above the floor}. */
    private static final int[][] STARS = {{78, 10}, {80, 7}, {85, 11}, {86, 8}, {88, 10}, {90, 12}, {91, 8}, {93, 10}, {95, 12}, {96, 8}, {98, 11}, {79, 12}};

    private static void camp(Sculpt s) {
        for (int x = X0; x <= X1; x++) for (int z = Z0; z <= Z1; z++) s.set(x, F, z, Math.floorMod(x * 7 + z * 13, 5) < 2 ? Blocks.ROOTED_DIRT : Blocks.COARSE_DIRT);
        // The Barker's rail.
        s.box((int) FewShot.BARKER_X, F, Z0 + 1, (int) FewShot.BARKER_X, F, Z1 - 1, Blocks.POLISHED_DEEPSLATE);
        sky(s, Blocks.BLUE_CONCRETE);
        for (int[] star : STARS) s.set(X1, F + star[1], star[0], Blocks.SEA_LANTERN);
        for (int x = X0 + 3; x < X1; x += 5) for (int z : new int[] {Z0, Z1}) s.set(x, F + 8 + x % 4, z, Blocks.SEA_LANTERN);
        // A new moon's sickle.
        for (int[] cell : new int[][] {{11, 82}, {11, 83}, {10, 81}, {9, 81}, {8, 81}, {7, 82}, {7, 83}}) s.set(X1 - 1, F + cell[0], cell[1], Blocks.SMOOTH_QUARTZ);
        for (int z = Z0; z <= Z1; z++) s.box(X1 - 1, F + 1, z, X1 - 1, F + HILLS[z - Z0], z, Blocks.BLACK_CONCRETE);
        // Two tents, their flaps open to the fire.
        for (int middle : new int[] {82, 94}) {
            for (int h = 0; h <= 3; h++) s.box(53, F + 1 + h, middle - (3 - h), 56, F + 1 + h, middle + (3 - h), Blocks.WHITE_WOOL);
            s.box(53, F + 1, middle, 53, F + 2, middle, Blocks.BLACK_WOOL);
            s.box(53, F + 1, middle - 1, 53, F + 1, middle + 1, Blocks.BLACK_WOOL);
        }
        // The fire, a pot over it, and logs to sit on.
        s.set(46, F + 1, 88, Blocks.CAMPFIRE);
        for (int z : new int[] {86, 90}) s.box(46, F + 1, z, 46, F + 3, z, Blocks.SPRUCE_FENCE);
        s.box(46, F + 4, 86, 46, F + 4, 90, Blocks.SPRUCE_FENCE);
        s.set(46, F + 3, 88, Blocks.CHAIN);
        s.set(46, F + 2, 88, Blocks.CAULDRON);
        s.box(44, F + 1, 84, 44, F + 1, 85, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        s.box(44, F + 1, 91, 44, F + 1, 92, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        // A wagon, hooped in canvas.
        s.box(50, F + 2, 87, 51, F + 2, 90, Blocks.SPRUCE_PLANKS);
        s.box(50, F + 3, 87, 51, F + 4, 90, Blocks.WHITE_WOOL);
        s.box(50, F + 5, 88, 51, F + 5, 89, Blocks.WHITE_WOOL);
        for (int z : new int[] {87, 90}) s.box(50, F + 1, z, 51, F + 1, z, Blocks.DARK_OAK_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.OPEN, true));
        // The rope of lanterns, from pole to pole. The lanterns themselves are targets.
        for (int z : new int[] {Z0 + 1, Z1 - 1}) s.box(ROPE, F + 1, z, ROPE, ROPE_Y, z, Blocks.SPRUCE_FENCE);
        s.box(ROPE, ROPE_Y, Z0 + 2, ROPE, ROPE_Y, Z1 - 2, Blocks.CHAIN.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
    }
}
