package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The Harbour Gatehouse (docs/HUB.md §2), one building across the north side of the arrival square. In its middle a tall
 * passage frames the road up to the gate, under a gable with a clock. The west wing holds the three kit teachers
 * ({@link HubKits}), each in an open bay. The east wing is the post office, under the round copper mail tower where every tube
 * of the island meets. Also here: the paving of the square, its lamps, and the welcome sign.
 *
 * <p>The walls stand at z = {@link #NORTH} and {@link #SOUTH}, with piers one block further out. The tower's middle is the
 * post office's plot, which the tube station stands on, so its core is clear from the floor to the sky.
 *
 * <p>Before the win a dormer is out of line, a patch of the front is gray and one flag hangs wrong.
 */
public final class HubGatehouse {
    private static final int G = Homestead.LANDING, F = G + 1;
    /** The wall planes, north and south; piers and eaves stand one further out. */
    private static final int NORTH = 67, SOUTH = 77;
    /** The end walls of the wings, and the side walls of the middle block. */
    private static final int END = 25, MIDDLE = 7;
    /** The wings' eave and the middle block's: the first course of their roofs. */
    private static final int EAVE = G + 8, TALL_EAVE = G + 11;
    private static final int RIDGE_Z = 72;
    /** Half the width of the passage. */
    private static final int PASS = 3;

    private static final Plot POST = Homestead.plot("post_office");
    /** The mail tower: round, over the station. */
    private static final int TX = POST.x(), TZ = POST.z();
    private static final double TOWER = 4.5;

    /** The postmaster's counter runs along this x; he stands east of it, and the pigeonholes are on the end wall. */
    static final int COUNTER = 20, HOLES = END - 1;
    /** Where the postmaster stands. */
    public static final int POSTMASTER_X = COUNTER + 1;

    private static final Mix STONE = Lodge.BRICK;
    private static final Mix PLASTER = Mix.patches(Blocks.WHITE_TERRACOTTA, 10, Blocks.CALCITE, 1);
    private static final Block ROOF = Blocks.DEEPSLATE_TILE_STAIRS, ROOF_SLAB = Blocks.DEEPSLATE_TILE_SLAB;
    private static final BlockState BEAM_X = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
    private static final BlockState BEAM_Z = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
    private static final BlockState UPRIGHT = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();

    private final Site site;
    private final Sculpt s;
    private final boolean before;

    private HubGatehouse(Site site, boolean before) {
        this.site = site;
        this.s = site.sculpt;
        this.before = before;
    }

    static void build(Site site, boolean before) {
        new HubGatehouse(site, before).make();
    }

    private void make() {
        ground();
        walls();
        for (int side : new int[] {-1, 1}) {
            wingFace(side, SOUTH, 1);
            wingFace(side, NORTH, -1);
            endWall(side);
        }
        middle(SOUTH + 1, 1);
        middle(NORTH - 1, -1);
        passage();
        roofs();
        tower();
        dormers();
        envelope();
        clock(SOUTH + 1, 1);
        clock(NORTH - 1, -1);
        postOffice();
        HubKits.furnish(s, before);
        square();
        flags();
        signs();
        cameras();
    }

    // ---- The ground -----------------------------------------------------------------------------

    private void ground() {
        s.clear(-28, F, 63, 28, G + 30, 84);
        s.clear(-24, F, 85, 24, G + 30, 89);
        for (int x = -END - 1; x <= END + 1; x++) {
            for (int z = NORTH - 1; z <= SOUTH + 1; z++) {
                s.set(x, G, z, Lodge.FOOT);
                s.set(x, G - 1, z, Lodge.FOOT);
            }
        }
        // Boards in the wings; stone in the passage.
        for (int x = -END + 1; x <= END - 1; x++) {
            for (int z = NORTH + 1; z <= SOUTH - 1; z++) s.set(x, G, z, Lodge.BOARDS);
        }
        backYard();
    }

    /**
     * The back of the house, which greets whoever comes down the road: a paved walk the whole length of it, a forecourt where
     * the road leaves the passage, raised beds with flowers under the wings' windows and two lamps.
     */
    private void backYard() {
        s.clear(-END - 3, F, NORTH - 5, END + 3, F + 3, NORTH - 2);
        for (int x = -END - 3; x <= END + 3; x++) {
            for (int z = NORTH - 5; z <= NORTH - 2; z++) {
                if (Math.abs(x) == 2) s.set(x, G, z, Blocks.MUD_BRICKS);
                else s.set(x, G, z, Town.PAVING);
                s.set(x, G - 1, z, Lodge.FOOT);
            }
        }
        for (int side : new int[] {-1, 1}) {
            for (int far = 11; far <= 21; far++) {
                int x = side * far, z = NORTH - 3;
                boolean end = far == 11 || far == 21 || far == 16;
                s.set(x, F, z, end ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState());
                if (!end) Lodge.flower(s, x, F + 1, z);
                else s.set(x, F + 1, z, slab(Blocks.STONE_BRICK_SLAB, false));
            }
            Town.lamp(s, side * 8, F, NORTH - 5, side < 0 ? Direction.EAST : Direction.WEST);
            Town.lamp(s, side * 24, F, NORTH - 5, side < 0 ? Direction.EAST : Direction.WEST);
            Lodge.bench(s, side * 24, F, NORTH - 3, Direction.NORTH);
        }
    }

    // ---- The walls ------------------------------------------------------------------------------

    /** The four long walls of the wings and the two side walls of the middle block, plain; the faces dress them. */
    private void walls() {
        for (int y = F; y < EAVE; y++) {
            for (int x = -END; x <= END; x++) {
                if (Math.abs(x) <= MIDDLE) continue;
                s.set(x, y, NORTH, wingWall(y));
                s.set(x, y, SOUTH, wingWall(y));
            }
            for (int z = NORTH; z <= SOUTH; z++) {
                s.set(-END, y, z, wingWall(y));
                s.set(END, y, z, wingWall(y));
            }
        }
        for (int y = F; y < TALL_EAVE; y++) {
            for (int z = NORTH - 1; z <= SOUTH + 1; z++) {
                for (int side : new int[] {-1, 1}) s.set(side * MIDDLE, y, z, wall(y));
            }
        }
    }

    /** Stone up to the string course, then plaster. */
    private Mix wall(int y) {
        return y <= G + 5 ? STONE : y == G + 6 ? Mix.of(Blocks.POLISHED_ANDESITE) : PLASTER;
    }

    /** The wings are stone only to the sills: plaster between the stone piers above. */
    private Mix wingWall(int y) {
        return y <= G + 2 ? STONE : y == G + 6 ? Mix.of(Blocks.POLISHED_ANDESITE) : PLASTER;
    }

    /**
     * One long face of a wing: piers that stand out with their plinth and capitals, the string course, plaster with dark timber
     * above it and a cornice under the eave. Between the piers the west wing opens to its bays on the south; elsewhere windows.
     *
     * @param side -1 west, 1 east
     * @param z    the wall plane
     * @param out  one step outwards along z
     */
    private void wingFace(int side, int z, int out) {
        int[] piers = {MIDDLE, 13, 19, END};
        if (side > 0) piers = new int[] {MIDDLE, 11, 19, END};
        Direction face = out > 0 ? Direction.SOUTH : Direction.NORTH;
        for (int i = 0; i < piers.length; i++) {
            int x = side * piers[i];
            if (piers[i] != MIDDLE) pier(x, z + out, face, EAVE - 1);
        }
        for (int i = 0; i + 1 < piers.length; i++) {
            int a = side * piers[i], b = side * piers[i + 1];
            int lo = Math.min(a, b) + 1, hi = Math.max(a, b) - 1, mid = (lo + hi) / 2;
            boolean bay = side < 0 && out > 0;
            boolean door = side > 0 && out > 0 && i == 1;
            for (int x = lo; x <= hi; x++) {
                // The plinth, and the cornice under the eave.
                if (!bay && !door) s.set(x, F, z + out, stairs(Blocks.COBBLESTONE_STAIRS, face.getOpposite(), false));
                s.set(x, EAVE - 1, z + out, stairs(Blocks.DARK_OAK_STAIRS, face.getOpposite(), true));
                s.set(x, G + 6, z + out, slab(Blocks.POLISHED_ANDESITE_SLAB, true));
                s.set(x, EAVE - 1, z, BEAM_X);
            }
            // Timber over the string course.
            for (int x : new int[] {lo, hi}) s.set(x, G + 7, z, UPRIGHT);
            s.set(mid, G + 7, z, UPRIGHT);
            if (bay) opening(mid, z, 2, face);
            else if (door) opening(mid, z, 2, face);
            else window(mid, z, face, hi - lo >= 3 ? 1 : 0);
        }
    }

    /** A pier: a plinth that steps out, a shaft, and a capital under the eave. */
    private void pier(int x, int z, Direction face, int top) {
        s.set(x, G, z, Lodge.FOOT);
        s.set(x, F, z, Blocks.STONE_BRICKS);
        for (int y = F + 1; y < top; y++) s.set(x, y, z, Blocks.POLISHED_ANDESITE);
        s.set(x, top, z, Blocks.CHISELED_STONE_BRICKS);
        s.set(x, G + 6, z, Blocks.STONE_BRICKS);
    }

    /** A wide arched opening, with a lintel of dark timber over it. */
    private void opening(int mid, int z, int half, Direction face) {
        Direction right = face.getCounterClockWise();
        for (int x = mid - half; x <= mid + half; x++) {
            s.clear(x, F, z, x, G + 5, z);
            s.clear(x, F, z + face.getStepZ(), x, G + 5, z + face.getStepZ());
            s.set(x, G, z, Blocks.STONE_BRICKS);
            s.set(x, G, z + face.getStepZ(), Town.PAVING);
        }
        for (int side : new int[] {-1, 1}) {
            int x = mid + side * half;
            s.set(x, G + 5, z, stairs(Blocks.STONE_BRICK_STAIRS, side < 0 ? Direction.WEST : Direction.EAST, true));
            s.box(mid + side * (half + 1), F, z, mid + side * (half + 1), G + 5, z, Town.TRIM);
        }
        for (int x = mid - half - 1; x <= mid + half + 1; x++) s.set(x, G + 6, z, BEAM_X);
    }

    /** A window set back in the wall, with a sill, a lintel and shutters. */
    private void window(int mid, int z, Direction face, int half) {
        int out = face.getStepZ();
        for (int x = mid - half; x <= mid + half; x++) {
            s.box(x, F + 2, z, x, G + 5, z, Blocks.GLASS_PANE);
            s.set(x, F + 1, z + out, stairs(Blocks.STONE_BRICK_STAIRS, face.getOpposite(), true));
            s.set(x, G + 5, z + out, slab(Blocks.DARK_OAK_SLAB, true));
            s.set(x, F + 1, z, Blocks.STONE_BRICKS);
        }
        for (int side : new int[] {-1, 1}) {
            int x = mid + side * (half + 1);
            s.box(x, F + 1, z, x, G + 5, z, Town.TRIM);
        }
        // A box of flowers on the sill.
        if (out > 0 && half > 0) s.set(mid, F + 2, z, Blocks.POTTED_ORANGE_TULIP);
    }

    /** The end of a wing: a corner buttress, a window below and a little one up in the gable. */
    private void endWall(int side) {
        int x = side * END, ox = x + side;
        Direction face = side > 0 ? Direction.EAST : Direction.WEST;
        for (int z : new int[] {NORTH, RIDGE_Z, SOUTH}) {
            s.set(ox, G, z, Lodge.FOOT);
            s.set(ox, F, z, Blocks.STONE_BRICKS);
            for (int y = F + 1; y <= G + 5; y++) s.set(ox, y, z, Blocks.POLISHED_ANDESITE);
            s.set(ox, G + 6, z, stairs(Blocks.STONE_BRICK_STAIRS, face.getOpposite(), false));
        }
        for (int z = NORTH + 1; z < SOUTH; z++) {
            if (z == RIDGE_Z) continue;
            s.set(ox, F, z, stairs(Blocks.COBBLESTONE_STAIRS, face.getOpposite(), false));
            s.set(ox, G + 6, z, slab(Blocks.POLISHED_ANDESITE_SLAB, true));
            s.set(x, EAVE - 1, z, BEAM_Z);
        }
        for (int zc : new int[] {NORTH + 2, SOUTH - 2}) {
            for (int z = zc - 1; z <= zc + 1; z++) {
                s.box(x, F + 2, z, x, G + 5, z, Blocks.GLASS_PANE);
                s.set(ox, F + 1, z, stairs(Blocks.STONE_BRICK_STAIRS, face.getOpposite(), true));
                s.set(x, F + 1, z, Blocks.STONE_BRICKS);
                s.set(ox, G + 5, z, slab(Blocks.DARK_OAK_SLAB, true));
            }
        }
        // The gable above the eave, timbered, with a small window.
        for (int z = NORTH; z <= SOUTH; z++) {
            int top = wingRoof(z);
            for (int y = EAVE; y < top; y++) s.set(x, y, z, z == RIDGE_Z || y == EAVE ? Mix.of(UPRIGHT) : PLASTER);
        }
        for (int z = RIDGE_Z - 1; z <= RIDGE_Z + 1; z += 2) s.box(x, G + 9, z, x, G + 10, z, Blocks.GLASS_PANE);
        s.set(ox, G + 8, RIDGE_Z, slab(Blocks.DARK_OAK_SLAB, true));
        s.set(ox, G + 8, RIDGE_Z - 1, slab(Blocks.DARK_OAK_SLAB, true));
        s.set(ox, G + 8, RIDGE_Z + 1, slab(Blocks.DARK_OAK_SLAB, true));
    }

    /**
     * One face of the middle block: two tower-like piers on each side of the great arch, with windows and a little cap, and the
     * band of plaster under the gable.
     *
     * @param z   the plane of this face
     * @param out one step outwards
     */
    private void middle(int z, int out) {
        Direction face = out > 0 ? Direction.SOUTH : Direction.NORTH;
        for (int x = -MIDDLE; x <= MIDDLE; x++) {
            for (int y = F; y < TALL_EAVE; y++) s.set(x, y, z, wall(y));
        }
        for (int side : new int[] {-1, 1}) {
            // Corner buttresses, one further out, up to the eave, with a cap and a lamp.
            for (int k : new int[] {MIDDLE, PASS + 1}) pier(side * k, z + out, face, TALL_EAVE - 1);
            for (int k : new int[] {PASS + 2, PASS + 3}) {
                s.set(side * k, F, z + out, stairs(Blocks.COBBLESTONE_STAIRS, face.getOpposite(), false));
                s.set(side * k, G + 6, z + out, slab(Blocks.POLISHED_ANDESITE_SLAB, true));
            }
            // A niche with a lantern, and two windows above one another.
            int w = side * (PASS + 2);
            for (int x : new int[] {w, side * (PASS + 3)}) {
                s.set(x, G + 4, z, Blocks.GLASS_PANE);
                s.set(x, G + 5, z, Blocks.GLASS_PANE);
                s.set(x, G + 8, z, Blocks.GLASS_PANE);
                s.set(x, G + 9, z, Blocks.GLASS_PANE);
                s.set(x, G + 3, z + out, stairs(Blocks.STONE_BRICK_STAIRS, face.getOpposite(), true));
                s.set(x, G + 7, z + out, slab(Blocks.DARK_OAK_SLAB, true));
                s.set(x, G + 10, z + out, slab(Blocks.DARK_OAK_SLAB, false));
            }
            s.set(side * (PASS + 2), F + 1, z + out, Blocks.LANTERN);
        }
        // The great arch of dressed stone, one out, round the passage.
        for (int x = -PASS - 1; x <= PASS + 1; x++) {
            int ax = Math.abs(x);
            int low = ax > PASS ? F : ax == PASS ? G + 7 : ax == 2 ? G + 8 : G + 9;
            for (int y = low; y <= low + (ax > PASS ? 7 : 0); y++) s.set(x, y, z + out, Blocks.STONE_BRICKS);
            if (ax <= PASS) s.set(x, low + 1, z + out, Blocks.CHISELED_STONE_BRICKS);
        }
        for (int x = -MIDDLE; x <= MIDDLE; x++) {
            if (Math.abs(x) > PASS + 1) s.set(x, TALL_EAVE - 1, z + out, stairs(Blocks.DARK_OAK_STAIRS, face.getOpposite(), true));
            if (Math.abs(x) <= PASS) s.set(x, TALL_EAVE - 1, z + out, stairs(Blocks.DARK_OAK_STAIRS, face.getOpposite(), true));
            s.set(x, TALL_EAVE - 1, z, BEAM_X);
        }
    }

    /** Seven wide and nine high in the middle, arched, with side doors into both wings and lanterns on chains. */
    private void passage() {
        for (int side : new int[] {-1, 1}) {
            for (int[] p : new int[][] {{PASS + 1, SOUTH + 3}, {side < 0 ? 13 : 11, SOUTH + 2}, {19, SOUTH + 2}}) {
                s.set(side * p[0], G + 5, p[1], Blocks.DARK_OAK_FENCE);
                s.set(side * p[0], G + 4, p[1], Lodge.HANGING);
            }
        }
        for (int z = NORTH - 1; z <= SOUTH + 2; z++) {
            boolean face = z <= NORTH - 1 || z >= SOUTH + 1;
            for (int x = -PASS; x <= PASS; x++) {
                int ax = Math.abs(x), top = ax == PASS ? G + 6 : ax == 2 ? G + 7 : G + 8;
                s.clear(x, F, z, x, top, z);
                s.set(x, G, z, ax == 0 ? Blocks.POLISHED_ANDESITE : ax == 2 && Math.floorMod(z, 4) == 0 ? Blocks.CHISELED_STONE_BRICKS : Blocks.STONE_BRICKS);
                if (face) continue;
                s.set(x, top + 1, z, ax == PASS ? stairs(Blocks.STONE_BRICK_STAIRS, x < 0 ? Direction.WEST : Direction.EAST, true)
                        : ax == 2 ? stairs(Blocks.STONE_BRICK_STAIRS, x < 0 ? Direction.WEST : Direction.EAST, true) : Blocks.DARK_OAK_PLANKS.defaultBlockState());
                if (Math.floorMod(z, 3) == 0) s.set(x, top + 1, z, BEAM_X);
            }
            if (face) continue;
            // Behind the side walls of the passage: solid, so that the wings are closed to it but for their doors.
            for (int side : new int[] {-1, 1}) {
                for (int k = PASS + 1; k < MIDDLE; k++) s.box(side * k, F, z, side * k, G + 8, z, Blocks.STONE_BRICKS);
                for (int y = G + 3; y <= G + 5; y++) s.set(side * (PASS + 1), y, z, Math.floorMod(z, 3) == 0 ? Mix.of(UPRIGHT) : PLASTER);
                s.set(side * (PASS + 1), F, z, Blocks.POLISHED_ANDESITE);
                s.set(side * (PASS + 1), G + 6, z, Blocks.POLISHED_ANDESITE);
            }
        }
        for (int side : new int[] {-1, 1}) {
            // A doorway to each wing.
            for (int k = PASS + 1; k <= MIDDLE; k++) {
                for (int z = RIDGE_Z - 1; z <= RIDGE_Z + 1; z++) {
                    s.clear(side * k, F, z, side * k, G + 4, z);
                    s.set(side * k, G, z, Lodge.BOARDS);
                }
                s.set(side * k, G + 4, RIDGE_Z - 1, stairs(Blocks.STONE_BRICK_STAIRS, Direction.NORTH, true));
                s.set(side * k, G + 4, RIDGE_Z + 1, stairs(Blocks.STONE_BRICK_STAIRS, Direction.SOUTH, true));
            }
            s.box(side * (PASS + 1), F, RIDGE_Z - 2, side * (PASS + 1), G + 4, RIDGE_Z - 2, Town.TRIM);
            s.box(side * (PASS + 1), F, RIDGE_Z + 2, side * (PASS + 1), G + 4, RIDGE_Z + 2, Town.TRIM);
            // Niches with lamps along the walls.
            for (int z : new int[] {NORTH + 1, SOUTH - 1}) {
                s.clear(side * (PASS + 1), F + 1, z, side * (PASS + 1), G + 3, z);
                s.set(side * (PASS + 1), F + 1, z, Blocks.LANTERN);
            }
        }
        for (int z : new int[] {NORTH + 2, RIDGE_Z, SOUTH - 2}) Lodge.hang(s, 0, G + 8, z, 2);
    }

    // ---- Roofs ----------------------------------------------------------------------------------

    private int wingRoof(int z) {
        return EAVE + Math.min(z - (NORTH - 1), (SOUTH + 1) - z);
    }

    private static int tallRoof(int x) {
        return TALL_EAVE + (MIDDLE + 1 - Math.abs(x));
    }

    private void roofs() {
        for (int x = -END - 1; x <= END + 1; x++) {
            for (int z = NORTH - 2; z <= SOUTH + 2; z++) {
                boolean wing = z >= NORTH - 1 && z <= SOUTH + 1;
                boolean tall = Math.abs(x) <= MIDDLE + 1 && z >= NORTH - 2 && z <= SOUTH + 2;
                int w = wing ? wingRoof(z) : -1, t = tall ? tallRoof(x) : -1;
                if (w < 0 && t < 0) continue;
                if (Math.hypot(x - TX, z - TZ) <= TOWER) continue;
                if (t >= w) {
                    // Gable of the middle block, ridge running north and south.
                    if (x == 0) {
                        // No cap on this ridge: the pipe to the west passes just over it.
                        s.set(x, t, z, Blocks.DEEPSLATE_TILES);
                    } else {
                        boolean edge = z <= NORTH - 2 || z >= SOUTH + 2;
                        s.set(x, t, z, stairs(edge ? Blocks.DARK_OAK_STAIRS : ROOF, x < 0 ? Direction.EAST : Direction.WEST, false));
                        if (s.v.isAir(x, t - 1, z) && !edge) s.set(x, t - 1, z, Blocks.DARK_OAK_PLANKS);
                    }
                } else {
                    boolean edge = Math.abs(x) >= END + 1;
                    if (z == RIDGE_Z) {
                        s.set(x, w, z, Blocks.DEEPSLATE_TILES);
                        s.set(x, w + 1, z, slab(Blocks.DARK_OAK_SLAB, false));
                    } else {
                        Direction up = z < RIDGE_Z ? Direction.SOUTH : Direction.NORTH;
                        s.set(x, w, z, stairs(edge ? Blocks.DARK_OAK_STAIRS : z == NORTH - 1 || z == SOUTH + 1 ? Blocks.DARK_OAK_STAIRS : ROOF, up, false));
                    }
                }
            }
        }
        // The gables of the middle block, timbered, above the walls.
        for (int z : new int[] {NORTH - 1, SOUTH + 1}) {
            for (int x = -MIDDLE; x <= MIDDLE; x++) {
                for (int y = TALL_EAVE; y < tallRoof(x); y++) {
                    boolean frame = y == TALL_EAVE || x == 0 || Math.abs(x) == PASS + 1 || y == tallRoof(x) - 1;
                    s.set(x, y, z, frame ? Mix.of(UPRIGHT) : PLASTER);
                }
            }
        }
        // Gray where it did not load, in the gable that looks at the quay.
        if (before) for (int[] q : new int[][] {{4, 1}, {5, 1}, {4, 2}, {5, 2}, {3, 1}}) {
            if (s.v.at(q[0], TALL_EAVE + q[1], SOUTH + 1).isAir()) continue;
            s.set(q[0], TALL_EAVE + q[1], SOUTH + 1, Blocks.LIGHT_GRAY_CONCRETE);
        }
        // Ceilings in the wings, under the attic.
        for (int x = -END + 1; x <= END - 1; x++) {
            for (int z = NORTH + 1; z <= SOUTH - 1; z++) {
                if (Math.abs(x) <= MIDDLE || Math.hypot(x - TX, z - TZ) <= TOWER) continue;
                s.set(x, EAVE - 1, z, Math.floorMod(x, 3) == 0 ? BEAM_Z : Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
        }
        // A finial on each gable end of the wings.
        for (int side : new int[] {-1, 1}) {
            s.set(side * (END + 1), wingRoof(RIDGE_Z) + 1, RIDGE_Z, Blocks.DARK_OAK_FENCE);
        }
    }

    /** Windows in the roofs, one over each bay and office window, front and back. */
    private void dormers() {
        int[] xs = {-22, -16, -10, 9, 22};
        for (int x : xs) {
            for (int out : new int[] {-1, 1}) {
                int cx = x;
                // Before the win one of them slid a block to the side.
                if (before && x == -10 && out > 0) cx++;
                // Where the drum stands, or the gable of the middle block, there is none.
                if (Math.hypot(cx - TX, (out > 0 ? SOUTH : NORTH) - TZ) <= TOWER + 1.5) continue;
                dormer(cx, out);
            }
        }
    }

    private void dormer(int x, int out) {
        int front = out > 0 ? SOUTH : NORTH;
        Direction face = out > 0 ? Direction.SOUTH : Direction.NORTH;
        int base = wingRoof(front);
        for (int dx = -1; dx <= 1; dx++) {
            int z = front, top = dx == 0 ? base + 3 : base + 2;
            for (int y = base; y < top; y++) s.set(x + dx, y, z, dx == 0 && y > base - 1 && y < base + 2 ? Mix.of(Blocks.GLASS_PANE) : Mix.of(UPRIGHT));
            // Back to where the big roof has caught up.
            for (int k = 0; k <= 3; k++) {
                int zz = front - out * k, roof = dx == 0 ? base + 3 : base + 2;
                if (roof <= wingRoof(zz)) continue;
                s.set(x + dx, roof, zz, dx == 0 ? slab(ROOF_SLAB, false) : stairs(ROOF, dx < 0 ? Direction.EAST : Direction.WEST, false));
                if (dx != 0) for (int y = wingRoof(zz) + 1; y < roof; y++) s.set(x + dx, y, zz, Blocks.SPRUCE_PLANKS);
                else s.set(x, roof - 1, zz, k == 0 ? UPRIGHT : Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
            s.set(x + dx, base - 1, front + out, slab(Blocks.DARK_OAK_SLAB, true));
        }
        s.set(x, base, front + out, facing(Blocks.DARK_OAK_TRAPDOOR, face).setValue(BlockStateProperties.OPEN, false));
        s.set(x, base, front + out, Sculpt.AIR);
    }

    // ---- The mail tower -------------------------------------------------------------------------

    /**
     * Round copper over the station, with four ribs of dark timber, windows to the four winds, a cornice and a green cap that is
     * open in the middle, where the pipe goes up to the junction. Its top stays under y = {@link Homestead#LANDING} + 23, below
     * the junction.
     */
    private void tower() {
        int from = EAVE - 1, top = G + 18;
        Mix body = (x, y, z, seed, depth) -> (s.roll(x, y, z, 1610) < 0.08 ? Blocks.WAXED_EXPOSED_CUT_COPPER : Blocks.WAXED_CUT_COPPER).defaultBlockState();
        for (int x = TX - 7; x <= TX + 7; x++) {
            for (int z = TZ - 7; z <= TZ + 7; z++) {
                double d = Math.hypot(x - TX, z - TZ);
                boolean rib = Math.abs(x - TX) == Math.abs(z - TZ) && x != TX;
                if (d <= TOWER - 1) s.clear(x, from, z, x, top + 5, z);
                if (d > TOWER - 1 && d <= TOWER) {
                    for (int y = from; y <= top; y++) s.set(x, y, z, rib ? Mix.of(UPRIGHT) : body);
                    s.set(x, G + 14, z, Blocks.WAXED_OXIDIZED_CUT_COPPER);
                    if (Math.abs(x - TX) <= 1 || Math.abs(z - TZ) <= 1) for (int y = G + 15; y <= G + 16; y++) s.set(x, y, z, Blocks.GLASS_PANE);
                }
                // The cornice stands out from the drum.
                if (d > TOWER - 0.1 && d <= TOWER + 0.9) {
                    s.set(x, top, z, slab(Blocks.WAXED_OXIDIZED_CUT_COPPER_SLAB, true));
                    s.set(x, top + 1, z, slab(Blocks.WAXED_OXIDIZED_CUT_COPPER_SLAB, false));
                }
                // The cap: two steps up to the collar the pipe comes through.
                Direction in = Math.abs(x - TX) > Math.abs(z - TZ) ? x > TX ? Direction.WEST : Direction.EAST : z > TZ ? Direction.NORTH : Direction.SOUTH;
                if (d > 3.3 && d <= TOWER) {
                    s.set(x, top + 1, z, stairs(Blocks.WAXED_OXIDIZED_CUT_COPPER_STAIRS, in, false));
                    s.set(x, top, z, Blocks.WAXED_OXIDIZED_CUT_COPPER);
                }
                if (d > 2.4 && d <= 3.3) {
                    s.set(x, top + 1, z, Blocks.WAXED_OXIDIZED_CUT_COPPER);
                    s.set(x, top + 2, z, stairs(Blocks.WAXED_OXIDIZED_CUT_COPPER_STAIRS, in, false));
                }
                if (d > 2 && d <= 2.4) s.set(x, top + 2, z, Blocks.WAXED_COPPER_BLOCK);
            }
        }
        // Lanterns under the cornice, between the windows and the ribs.
        for (int[] p : new int[][] {{-5, -2}, {-5, 2}, {5, -2}, {5, 2}, {-2, 5}, {2, 5}, {-2, -5}, {2, -5}}) {
            int x = TX + p[0], z = TZ + p[1];
            if (s.v.isAir(x, top - 1, z) && !s.v.isAir(x, top, z)) s.set(x, top - 1, z, Lodge.HANGING);
        }
    }

    /** The great envelope over the post office's door, in a frame of timber under a copper hood. */
    private void envelope() {
        int z = SOUTH + 1, cx = TX, low = G + 8;
        // A flap folded down to a seal of orange.
        String[] face = {
                "l.....l",
                ".l...l.",
                "..l.l..",
                "...o...",
                "......."};
        for (int dx = -4; dx <= 4; dx++) for (int y = low - 1; y <= low + 5; y++) {
            boolean frame = Math.abs(dx) == 4 || y == low - 1 || y == low + 5;
            if (frame) {
                s.set(cx + dx, y, z, y == low - 1 || y == low + 5 ? BEAM_X : UPRIGHT);
                continue;
            }
            char c = face[low + 4 - y].charAt(dx + 3);
            s.set(cx + dx, y, z, c == 'o' ? Blocks.ORANGE_WOOL : c == 'l' ? Blocks.LIGHT_GRAY_WOOL : Blocks.WHITE_WOOL);
            s.set(cx + dx, y, z - 1, Blocks.SPRUCE_PLANKS);
        }
        for (int dx = -5; dx <= 5; dx++) {
            s.set(cx + dx, low + 6, z, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
            s.set(cx + dx, low + 6, z + 1, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
            s.set(cx + dx, low + 5, z + 1, Math.abs(dx) == 5 ? Lodge.HANGING : Sculpt.AIR);
        }
    }

    /** A clock in each gable of the middle block, five across, with hands at ten past ten. */
    private void clock(int z, int out) {
        int cy = G + 15;
        for (int dx = -3; dx <= 3; dx++) for (int dy = -3; dy <= 3; dy++) {
            double d = Math.hypot(dx, dy);
            if (d > 3.3) continue;
            boolean rim = d > 2.4;
            s.set(dx, cy + dy, z, rim ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : Blocks.SMOOTH_QUARTZ.defaultBlockState());
            if (rim) s.set(dx, cy + dy, z + out, Sculpt.AIR);
        }
        BlockState hand = Blocks.BLACK_WOOL.defaultBlockState();
        for (int[] p : new int[][] {{0, 0}, {0, 1}, {0, 2}, {out, 0}, {2 * out, 0}}) s.set(p[0], cy + p[1], z, hand);
        for (int[] p : new int[][] {{0, 3}, {3, 0}, {-3, 0}, {0, -3}}) s.set(p[0], cy + p[1], z, Blocks.ORANGE_TERRACOTTA);
    }

    // ---- The post office ------------------------------------------------------------------------

    /** The counter on the east, pigeonholes behind it, parcels and a sorting table to the west. The station is the tubes' own. */
    private void postOffice() {
        for (int z = NORTH + 3; z <= SOUTH - 3; z++) {
            s.set(COUNTER, F, z, slab(Blocks.SPRUCE_SLAB, true));
        }
        s.set(COUNTER, F + 1, NORTH + 3, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        s.set(COUNTER, F + 1, SOUTH - 3, facing(Blocks.BELL, Direction.WEST));
        for (int z = NORTH + 1; z <= SOUTH - 1; z++) {
            for (int y = F; y <= F + 2; y++) {
                s.set(HOLES, y, z, Math.floorMod(y + z, 3) == 0 ? Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST) : facing(Blocks.CHISELED_BOOKSHELF, Direction.WEST));
            }
            s.set(HOLES, F + 3, z, Blocks.SPRUCE_PLANKS);
        }
        // Parcels, and the table where they are sorted.
        for (int[] p : new int[][] {{8, 68}, {9, 68}, {8, 69}, {8, 76}}) s.set(p[0], F, p[1], Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        s.set(8, F + 1, 68, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        s.set(9, F, 69, facing(Blocks.CHEST, Direction.SOUTH));
        s.set(9, F, 76, Blocks.CRAFTING_TABLE);
        s.set(8, F + 1, 76, Blocks.LANTERN);
        for (int x = 21; x <= 23; x++) s.set(x, F, NORTH + 1, facing(Blocks.CHEST, Direction.SOUTH));
        // Light.
        for (int[] p : new int[][] {{9, 72}, {22, 70}, {22, 74}, {20, 72}}) Lodge.hang(s, p[0], EAVE - 2, p[1], 0);
        for (int z : new int[] {NORTH + 2, SOUTH - 2}) {
            s.set(TX - 4, F + 3, z, Blocks.LANTERN);
            s.set(TX + 4, F + 3, z, Blocks.LANTERN);
        }
        site.labels.put("postmaster", Site.mid(POSTMASTER_X, F, RIDGE_Z));
        // A letterbox by the road, for people in a hurry.
        s.set(6, F, NORTH - 2, Blocks.DARK_OAK_FENCE);
        s.set(6, F + 1, NORTH - 2, facing(Blocks.BARREL, Direction.NORTH));
    }

    // ---- The square -----------------------------------------------------------------------------

    /** Paved from the front of the gatehouse to the quay, with a ring where a party arrives, lamps, benches and beds. */
    private void square() {
        Block warm = Blocks.MUD_BRICKS;
        for (int x = -27; x <= 27; x++) {
            for (int z = SOUTH + 2; z <= 89; z++) {
                if (Math.abs(x) > 24 && z >= 85) continue;
                double ring = Math.hypot(x, z - 84);
                if (ring <= 1.6) s.set(x, G, z, Blocks.CHISELED_STONE_BRICKS);
                else if (ring > 4.3 && ring <= 5.4 || Math.abs(x) == 2 || z == SOUTH + 2 || z == 89) s.set(x, G, z, warm);
                else if (Math.abs(x) <= 1) s.set(x, G, z, Blocks.POLISHED_ANDESITE);
                else if (Math.floorMod(x - 2, 8) == 0 || z == 84) s.set(x, G, z, Blocks.STONE_BRICKS);
                else s.set(x, G, z, Town.PAVING);
                s.set(x, G - 1, z, Lodge.FOOT);
            }
        }
        for (int side : new int[] {-1, 1}) {
            // Lamps, all well out of the party camera's way.
            Town.lamp(s, side * 12, F, 82, side < 0 ? Direction.EAST : Direction.WEST);
            Town.lamp(s, side * 26, F, 80, side < 0 ? Direction.EAST : Direction.WEST);
            Town.lamp(s, side * 23, F, 88, side < 0 ? Direction.EAST : Direction.WEST);
            Lodge.bench(s, side * 25, F, 83, side < 0 ? Direction.EAST : Direction.WEST);
            // A bed in a stone edge with a small tree and flowers.
            int cx = side * 15;
            for (int x = -2; x <= 2; x++) for (int z = 82; z <= 85; z++) {
                boolean edge = Math.abs(x) == 2 || z == 82 || z == 85;
                if (edge) s.set(cx + x, F, z, slab(Blocks.STONE_BRICK_SLAB, false));
                else {
                    s.set(cx + x, F, z, Blocks.GRASS_BLOCK);
                    Lodge.flower(s, cx + x, F + 1, z);
                }
            }
            s.box(cx, F + 1, 83, cx, F + 2, 83, Blocks.OAK_FENCE);
            for (int x = -1; x <= 1; x++) for (int z = 82; z <= 84; z++) for (int y = F + 3; y <= F + 4; y++) {
                if (y == F + 4 && x != 0 && z != 83) continue;
                s.set(cx + x, y, z, Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
            }
            s.set(side * (END + 2), F, 69, Blocks.FLOWERING_AZALEA);
            s.set(side * (END + 2), F, 74, Blocks.FLOWERING_AZALEA);
        }
        // For letters that are too early.
        s.set(-24, F, 81, Blocks.SPRUCE_FENCE);
        s.set(-24, F + 1, 81, facing(Blocks.BARREL, Direction.SOUTH));
        // Barrels and sacks of the harbour against the piers.
        Lodge.clutter(s, -24, F, 79, Direction.SOUTH);
        Lodge.clutter(s, 23, F, 79, Direction.SOUTH);
    }

    /** Flags on the gable ends, and banners of orange cloth beside the great arch. */
    private void flags() {
        for (int z : new int[] {NORTH - 2, SOUTH + 2}) {
            int y = tallRoof(0) + 1;
            s.box(0, y, z, 0, y + 3, z, Blocks.DARK_OAK_FENCE);
            boolean wrong = before && z > RIDGE_Z;
            s.set(wrong ? -1 : 1, y + 3, z, Blocks.ORANGE_WOOL);
            s.set(wrong ? -2 : 2, y + (wrong ? 2 : 3), z, Blocks.ORANGE_WOOL);
        }
        for (int side : new int[] {-1, 1}) {
            // The little pinnacles on the corner buttresses of the middle block.
            for (int z : new int[] {NORTH - 2, SOUTH + 2}) {
                int x = side * MIDDLE;
                s.set(x, TALL_EAVE, z, Blocks.STONE_BRICKS);
                s.box(x, TALL_EAVE + 1, z, x, TALL_EAVE + 2, z, Blocks.STONE_BRICK_WALL);
                s.set(x, TALL_EAVE + 3, z, Blocks.LANTERN);
            }
            // Banners.
            for (int z : new int[] {SOUTH + 2, NORTH - 2}) {
                int x = side * (PASS + 1);
                for (int y = G + 8; y >= G + 6; y--) s.set(x, y, z, y == G + 7 ? Blocks.WHITE_WOOL : Blocks.ORANGE_WOOL);
                s.set(x, G + 9, z, slab(Blocks.DARK_OAK_SLAB, false));
            }
        }
    }

    private void signs() {
        String key = "killclaude.hub." + (before ? "before" : "after") + ".sign.";
        s.sign(-6, F, 80, Direction.SOUTH, key + "welcome", 4);
        s.wallSign(11, F + 1, SOUTH + 2, Direction.SOUTH, key + "post", 4);
    }

    // ---- Cameras --------------------------------------------------------------------------------

    private void cameras() {
        site.camera("gate_front", 0.5, 122, 104, 0.5, 120, 74).camera("gate_front_low", 0.5, 116.7, 88, 0.5, 120, 74).camera("gate_front_left", -26, 121, 96, -6, 119, 74)
                .camera("gate_front_right", 30, 122, 98, 6, 119, 74).camera("gate_back", 0.5, 121, 44, 0.5, 121, 72).camera("gate_back_side", -24, 124, 46, 2, 119, 72)
                .camera("gate_end_w", -48, 124, 86, -20, 119, 72).camera("gate_end_e", 48, 124, 60, 20, 119, 72).camera("gate_pass", 0.5, 117, 82, 0.5, 118, 62)
                .camera("gate_pass_in", -2.5, 117, 76, 2.5, 118, 68).camera("gate_west_in", -9.5, 118, 79.5, -20, 117, 68).camera("gate_west_bay", -15.5, 117, 82, -15.5, 116.5, 70)
                .camera("gate_east_in", 9, 118.5, 75.5, 20, 116, 70).camera("gate_post_door", 15.5, 117, 84, 15.5, 117, 70).camera("gate_post_counter", 16.5, 117.5, 75.5, 23, 116, 71)
                .camera("gate_air", -34, 154, 106, 2, 116, 72).camera("gate_air_back", 36, 150, 42, 0, 118, 72).camera("gate_water", 3, 119, 137, 0, 121, 72).camera("gate_blade", -22.5, 117.5, 81.5, -21.5, 116.5, 68).camera("gate_wand", -12, 117.5, 81, -9, 116.5, 68)
                .camera("gate_end_face", -36, 118.5, 72.5, -24, 118.5, 72.5).camera("gate_up", 0.5, 134, 8, 0.5, 118, 72).camera("gate_tower", 36, 130, 90, 16, 128, 72)
                .camera("back_yard", 14, 122, 56, -4, 115, 66).camera("back_yard_air", -22, 134, 46, 0, 115, 64).camera("back_road", 0.5, 123, 36, 0.5, 115, 64);
    }
}
