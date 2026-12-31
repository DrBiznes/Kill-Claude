package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.Vec3;

/**
 * The great hall (docs/HUB.md §2f, docs/UNLOCKS.md §4): Claude's storage, a longhouse whose steep dark roof comes down almost to the
 * ground, over low walls of white plaster between dark timbers. The main door is in the west gable under a porch, a second one opens
 * to the town square under a gable of its own. Inside, two rows of posts carry an open roof over a long hearth. Its three aisles are
 * walls of barrels: weapons along the north side, Common and Uncommon items along the south, Rare and Legendary items at the head
 * under a round yellow window. What hangs in front of the barrels is drawn by each player's own game (meta/unlock/client/Collection),
 * because everybody has unlocked something else. The {@link Aisle}s here say where.
 *
 * <p>Also: the storekeeper with the ledger inside the west door, the dead bush that is first prize for coming, and at the head of the
 * hearth a cushion for the best thing there will ever be.
 *
 * <p>In the wrong version one barrel of the weapons' top row has its lid to the wall.
 */
public final class HubStorage {
    private HubStorage() {}

    private static final Plot PLOT = Homestead.plot("class_hall");
    /** The block you walk on, and the middle of the hall. */
    private static final int F = PLOT.y(), CX = PLOT.x(), CZ = PLOT.z();
    /** Half the length to the gable walls, and half the width to the long walls. */
    private static final int LONG = 15, WIDE = 8;
    /** Rows of barrels, from the floor. */
    public static final int ROWS = 6;
    /**
     * How big a thing on a wall may be, in blocks, and how many of those lie from one to the next: the first pair that has room for all
     * of them. So a wall is loose while it can be, then full, and only then do things get smaller.
     */
    private static final double[][] FITS = {{1, 2}, {1, 1}, {2 / 3.0, 1}, {0.5, 1}};

    public static final Vec3 MIDDLE = new Vec3(CX + 0.5, F + 1, CZ + 0.5);
    /** Where the storekeeper keeps the ledger. His screen shuts when you walk off from here. */
    public static final Vec3 DESK = new Vec3(CX - LONG + 6.5, F + 1, CZ + 2.5);
    /** Just inside the door, looking up the nave. */
    public static final Vec3 ARRIVE = new Vec3(CX - LONG + 2.5, F + 1, CZ + 0.5);
    public static final float ARRIVE_YAW = -90;
    /** On top of every third chest sits a cat. Its feet are here. */
    public static final List<Vec3> CATS = List.of(new Vec3(CX + 1.5, F + 1.875, CZ - 2.5), new Vec3(CX + 6.5, F + 1.875, CZ + 3.5));

    /**
     * One stretch of barrels that things hang on.
     *
     * @param middle on the front of the lowest barrel, in the middle of the stretch
     * @param wide   in blocks, always odd, so that things hang on barrels and not between two
     */
    public record Face(Vec3 middle, Direction faces, int wide) {
        private int across(double cell, double step) {
            return (int) Math.floor((wide - 1) / (cell * step) + 1e-6) + 1;
        }
    }

    /** A thing's place: where, and on which stretch. */
    public record Slot(Vec3 at, Face face) {}

    private static Face stretch(double x, double z, Direction faces, int wide) {
        return new Face(new Vec3(x, F + 1.5, z), faces, wide);
    }

    /** One part of the hall, for one section of the collection. Its stretches go from the left of whoever walks in to their right. */
    public enum Aisle {
        WEAPONS(stretch(CX - 1.5, CZ - 6, Direction.SOUTH, 23), 6.6,
                stretch(CX - 13, CZ - 3.5, Direction.EAST, 5), stretch(CX - 1.5, CZ - 6, Direction.SOUTH, 23)),
        ITEMS(stretch(CX - 1.5, CZ + 7, Direction.NORTH, 23), 6.6,
                stretch(CX + 6.5, CZ + 7, Direction.NORTH, 9), stretch(CX - 7.5, CZ + 7, Direction.NORTH, 11), stretch(CX - 13, CZ + 4.5, Direction.EAST, 5)),
        RARE_ITEMS(stretch(CX + 14, CZ + 0.5, Direction.WEST, 15), 9,
                stretch(CX + 14, CZ + 0.5, Direction.WEST, 15));

        public final List<Face> faces;
        private final Face end;
        /** How far out from its long wall or head somebody still counts as in it. */
        private final double reach;

        Aisle(Face end, double reach, Face... faces) {
            this.end = end;
            this.reach = reach;
            this.faces = List.of(faces);
        }

        /** The wall its name hangs over: the whole long side, or the head. */
        public Face end() {
            return end;
        }

        /** Whether somebody there stands in this aisle, or a few steps before it. */
        public boolean near(Vec3 at) {
            Vec3 off = at.subtract(end().middle());
            Direction out = end().faces();
            double away = off.x * out.getStepX() + off.z * out.getStepZ(), beside = Math.abs(off.x * out.getStepZ()) + Math.abs(off.z * out.getStepX());
            return away > -1 && away < reach && beside < end().wide() / 2.0 + 2 && Math.abs(off.y) < 6;
        }

        /** How many things it has room for, at their smallest. */
        public int room() {
            return room(FITS[FITS.length - 1]);
        }

        private int across(double[] fit) {
            return faces.stream().mapToInt(face -> face.across(fit[0], fit[1])).sum();
        }

        private static int down(double[] fit) {
            return (int) Math.floor((ROWS - 1) / fit[0] + 1e-6) + 1;
        }

        private int room(double[] fit) {
            return across(fit) * down(fit);
        }

        private double[] fit(int n) {
            for (double[] fit : FITS) if (n <= room(fit)) return fit;
            throw new IllegalArgumentException(n + " things in the aisle " + this + ", which has room for " + room());
        }

        /** How much of a barrel's front each of {@code n} things gets: all of it, and less once there are more things than barrels. */
        public double cell(int n) {
            return fit(n)[0];
        }

        /**
         * Where {@code n} things hang, in their order: column after column from the left, each from the top down, in as few rows as they
         * need and those at eye level. Columns that stay free are spread evenly.
         */
        public List<Slot> slots(int n) {
            double[] fit = fit(n);
            double cell = fit[0], step = cell * fit[1];
            int columns = across(fit), rows = Math.max(1, (n + columns - 1) / columns), used = (n + rows - 1) / rows;
            // One or two rows hang a barrel up from the floor. Small things fill the wall from the top.
            double top = cell < 1 ? ROWS - 1 : rows <= 2 ? rows : rows - 1;
            List<Slot> out = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                int column = used == 1 ? columns / 2 : (int) Math.round((i / rows) * (columns - 1) / (double) (used - 1));
                for (Face face : faces) {
                    int here = face.across(cell, fit[1]);
                    if (column >= here) {
                        column -= here;
                        continue;
                    }
                    Direction right = face.faces().getCounterClockWise();
                    double along = (column - (here - 1) / 2.0) * step;
                    out.add(new Slot(face.middle().add(right.getStepX() * along, top - (i % rows) * cell, right.getStepZ() * along), face));
                    break;
                }
            }
            return out;
        }
    }

    /** The roof's height over the floor by the distance from the ridge: steep above, flaring at the eaves. */
    private static final int[] ROOF = {20, 19, 17, 15, 13, 11, 10, 8, 7, 5, 4};
    /** The same for the gable over the south door, by the distance from its ridge, and for a dormer. */
    private static final int[] GABLE = {16, 15, 13, 11, 10, 8, 7}, DORMER = {13, 12, 11}, PORCH = {8, 7, 6, 5};
    /** How far out the walls of the south gable stand, and where the dormers are along the roof. */
    private static final int FRONT = 9, DORMER_AT = 9;

    private static final Mix PLASTER = Mix.patches(Blocks.CALCITE, 8, Blocks.DIORITE, 1, Blocks.CALCITE, 6);
    private static final BlockState BEAM_X = Town.TRIM.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
    private static final BlockState BEAM_Z = Town.TRIM.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
    private static final BlockState RAFTER = Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState();

    static void build(Site site, boolean before) {
        Sculpt s = site.sculpt;
        ground(s);
        roof(s);
        longWalls(s);
        gable(s, -1);
        gable(s, 1);
        southGable(s);
        dormers(s);
        ridge(s);
        porch(s);
        shelves(s, before);
        frame(s);
        hearth(s);
        furnish(s);
        chests(s);
        lights(s);
        outside(s);
        Lodge.lawn(s, PLOT);
        // Behind the ledger, looking at whoever comes in.
        site.labels.put("storekeeper", Site.mid(CX - LONG + 6, F + 1, CZ + 2));
        site.camera("hall_out", CX - 27, F + 8, CZ - 17, CX - 4, F + 9, CZ).camera("hall_back", CX + 28, F + 17, CZ - 27, CX, F + 7, CZ).camera("hall_side", CX + 4, F + 16, CZ + 36, CX, F + 8, CZ)
                .camera("hall_square", CX + 7, F + 4, CZ + 24, CX - 1, F + 8, CZ + 6).camera("hall_front", CX - 29, F + 5, CZ + 5, CX - 14, F + 9, CZ)
                .camera("hall_in", CX - 13.5, F + 2.7, CZ + 0.5, CX + 10, F + 5, CZ + 0.5).camera("hall_nave", CX - 11.5, F + 4.5, CZ + 0.5, CX + 10, F + 5, CZ + 1.5)
                .camera("hall_desk", CX - 13, F + 2.7, CZ - 1.5, CX - 8, F + 2.2, CZ + 2.5)
                .camera("hall_north", CX + 0.5, F + 3.5, CZ + 1.5, CX - 4, F + 3.5, CZ - 6).camera("hall_south", CX + 0.5, F + 3.5, CZ - 0.5, CX - 4, F + 3.5, CZ + 7)
                .camera("hall_east", CX + 3.5, F + 2.7, CZ + 1.5, CX + 14, F + 6, CZ + 0.5).camera("hall_west", CX + 9, F + 4, CZ + 2.5, CX - 15, F + 6, CZ)
                .camera("hall_roof", CX - 9.5, F + 2, CZ + 1.5, CX + 3, F + 17, CZ);
    }

    private static int at(int[] heights, int i) {
        return i < heights.length ? F + heights[i] : Integer.MIN_VALUE;
    }

    /** The long roof alone over a column. */
    private static int main(int dx, int dz) {
        return Math.abs(dx) <= LONG + 1 ? at(ROOF, Math.abs(dz)) : Integer.MIN_VALUE;
    }

    private static int cross(int dx, int dz) {
        return dz > 0 && dz <= FRONT + 1 ? at(GABLE, Math.abs(dx)) : Integer.MIN_VALUE;
    }

    private static int dormer(int dx, int dz) {
        return Math.abs(dz) >= 3 && Math.abs(dz) <= 7 ? at(DORMER, Math.abs(Math.abs(dx) - DORMER_AT)) : Integer.MIN_VALUE;
    }

    /** The highest roof over a column, or MIN_VALUE. */
    private static int top(int dx, int dz) {
        return Math.max(main(dx, dz), Math.max(cross(dx, dz), dormer(dx, dz)));
    }

    /** Stone under the walls, and a plank floor with darker strips where the posts stand. */
    private static void ground(Sculpt s) {
        for (int dx = -LONG; dx <= LONG; dx++) for (int dz = -WIDE; dz <= FRONT; dz++) {
            if (dz > WIDE && Math.abs(dx) > 5) continue;
            int x = CX + dx, z = CZ + dz;
            s.box(x, F - 2, z, x, F - 1, z, Town.FOOT);
            s.set(x, F, z, Math.abs(dz) == 3 || Math.floorMod(dx, 6) == 3 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.SPRUCE_PLANKS);
            s.clear(x, F + 1, z, x, Math.max(F + 6, top(dx, dz) - 1), z);
        }
    }

    private static BlockState shingle(Sculpt s, int x, int y, int z, Direction up) {
        double k = s.roll(x, y, z, 4411);
        Block stair = k < 0.1 ? Blocks.SPRUCE_STAIRS : k < 0.12 ? Blocks.DEEPSLATE_TILE_STAIRS : Blocks.DARK_OAK_STAIRS;
        return stairs(stair, up, false);
    }

    /** Dark shingles, with pale boards along every gable's edge. Inside it is boards with a rafter every fourth block. */
    private static void roof(Sculpt s) {
        for (int dx = -LONG - 1; dx <= LONG + 1; dx++) for (int dz = -10; dz <= 10; dz++) {
            int y = top(dx, dz);
            if (y == Integer.MIN_VALUE) continue;
            int x = CX + dx, z = CZ + dz;
            boolean dormer = dormer(dx, dz) == y && y > main(dx, dz), cross = !dormer && cross(dx, dz) == y && y > main(dx, dz);
            // Across which way this roof falls, and how far from its ridge.
            int off = cross ? dx : dormer ? dx - Integer.signum(dx) * DORMER_AT : dz;
            Direction up = cross || dormer ? off < 0 ? Direction.EAST : Direction.WEST : off < 0 ? Direction.SOUTH : Direction.NORTH;
            boolean board = !cross && !dormer && Math.abs(dx) == LONG + 1 || cross && dz == FRONT + 1 || dormer && Math.abs(dz) == 7;
            if (off == 0) s.set(x, y, z, Blocks.DARK_OAK_PLANKS);
            else if (board) s.set(x, y, z, stairs(Blocks.SPRUCE_STAIRS, up, false));
            else if (!cross && !dormer && Math.abs(dz) == 10) s.set(x, y, z, slab(Blocks.DARK_OAK_SLAB, true));
            else s.set(x, y, z, shingle(s, x, y, z, up));
            // Where the next block out lies two lower, a second one under it closes the step.
            int low = y;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int n = top(dx + d.getStepX(), dz + d.getStepZ());
                if (n != Integer.MIN_VALUE) low = Math.min(low, n);
            }
            for (int k = y - 1; k > low; k--) s.set(x, k, z, board ? Blocks.SPRUCE_PLANKS : Blocks.DARK_OAK_PLANKS);
            if (Math.abs(dx) < LONG && Math.abs(dz) < WIDE) {
                s.set(x, y - 1, z, Math.floorMod(dx, 6) == 3 ? RAFTER : Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
        }
    }

    /** Stone, then plaster between posts that lean their braces into each bay, and posts of their own under the eaves. */
    private static void longWalls(Sculpt s) {
        for (int side : new int[] {-1, 1}) {
            int z = CZ + side * WIDE;
            for (int dx = -LONG; dx <= LONG; dx++) {
                int x = CX + dx;
                boolean post = Math.abs(dx) == LONG || Math.floorMod(dx, 5) == 0;
                s.box(x, F + 1, z, x, F + 2, z, Town.FOOT);
                for (int y = F + 3; y <= F + 5; y++) {
                    if (post) s.set(x, y, z, Town.TRIM);
                    else s.set(x, y, z, PLASTER);
                }
                int m = Math.floorMod(dx, 5);
                if (!post && (m == 1 || m == 4)) s.set(x, F + 5, z, stairs(Blocks.DARK_OAK_STAIRS, m == 1 ? Direction.WEST : Direction.EAST, true));
                s.set(x, F + 6, z, BEAM_X);
                if (!post) continue;
                // The eave rests on a post that stands a step out.
                int out = z + side;
                s.set(x, F + 1, out, Blocks.STONE_BRICK_WALL);
                s.box(x, F + 2, out, x, F + 4, out, Blocks.DARK_OAK_FENCE);
            }
        }
    }

    /** Whether the gable's frame has a timber here, {@code a} blocks from the middle and {@code h} over the floor. */
    private static BlockState timber(int a, int h) {
        if (h == 6 || h == 11 || h == 16) return BEAM_Z;
        boolean upright = h < 6 ? a == 2 || a == 5 : h < 11 ? a == 0 || a == 4 : a == 0;
        // Braces that lean in towards the middle, a pair in each of the upper bands.
        boolean brace = h > 6 && h < 11 ? a == 11 - h + 4 : h > 11 && h < 16 ? a == 16 - h : false;
        return upright ? Town.TRIM : brace ? RAFTER : null;
    }

    /** A gable end, {@code side} -1 for the west: the frame shown off, a window in it, and a course that stands out of it. */
    private static void gable(Sculpt s, int side) {
        int x = CX + side * LONG;
        for (int dz = -WIDE; dz <= WIDE; dz++) {
            int z = CZ + dz, a = Math.abs(dz), high = main(side * LONG, dz) - 1;
            for (int y = F + 1; y <= high; y++) {
                int h = y - F;
                if (h <= 2) {
                    s.set(x, y, z, Town.FOOT);
                    continue;
                }
                BlockState wood = a == WIDE ? Town.TRIM : timber(a, h);
                if (y == high && wood == null) wood = RAFTER;
                if (wood != null) s.set(x, y, z, wood);
                else s.set(x, y, z, PLASTER);
                if (side < 0 && h >= 12 && h <= 14 && a >= 1 && a <= 2) s.set(x, y, z, Blocks.GLASS_PANE);
                double d = Math.hypot(dz, h - 13.0);
                if (side > 0 && d < 3.6) {
                    s.set(x, y, z, d >= 2.7 ? Blocks.STRIPPED_SPRUCE_WOOD : d < 1.1 ? Blocks.YELLOW_STAINED_GLASS : Math.floorMod(dz + h, 2) == 0 ? Blocks.ORANGE_STAINED_GLASS : Blocks.YELLOW_STAINED_GLASS);
                }
            }
            if (a <= 5) s.set(x + side, F + 10, z, stairs(Blocks.DARK_OAK_STAIRS, side < 0 ? Direction.EAST : Direction.WEST, true));
        }
    }

    /** The face the square sees: a tall gable out of the long roof, with the door, two windows over it and two banners. */
    private static void southGable(Sculpt s) {
        int front = CZ + FRONT;
        for (int dx = -5; dx <= 5; dx++) {
            int x = CX + dx, a = Math.abs(dx), high = cross(dx, FRONT) - 1;
            for (int y = F + 1; y <= high; y++) {
                int h = y - F;
                if (h <= 2) s.set(x, y, front, Town.FOOT);
                else if (h == 6 || h == 11 || y == high) s.set(x, y, front, BEAM_X);
                else if (a == 5 || a == 0 && h > 6) s.set(x, y, front, Town.TRIM);
                else if (h >= 8 && h <= 9 && a >= 1 && a <= 2) s.set(x, y, front, Blocks.GLASS_PANE);
                else if (h > 6 && h < 11 && a == 11 - h + 2) s.set(x, y, front, RAFTER);
                else s.set(x, y, front, PLASTER);
            }
        }
        // A sill under each window.
        for (int dx = -2; dx <= 2; dx++) if (dx != 0) s.set(CX + dx, F + 7, front + 1, stairs(Blocks.DARK_OAK_STAIRS, Direction.NORTH, true));
        // Its cheeks, over the long roof and beside the door.
        for (int side : new int[] {-1, 1}) {
            for (int dz = 3; dz < FRONT; dz++) {
                int x = CX + side * 5, high = cross(side * 5, dz) - 1;
                for (int y = dz < WIDE ? Math.max(F + 6, main(side * 5, dz) + 1) : F + 3; y <= high; y++) s.set(x, y, CZ + dz, PLASTER);
                if (dz >= WIDE) s.box(x, F + 1, CZ + dz, x, F + 2, CZ + dz, Town.FOOT);
            }
        }
        // Open to the hall, so that its windows light it.
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = 3; dz <= WIDE; dz++) {
                for (int y = dz == WIDE ? F + 7 : main(dx, dz) - 1; y <= cross(dx, dz) - 2; y++) s.set(CX + dx, y, CZ + dz, Sculpt.AIR);
                if (cross(dx, dz) > main(dx, dz)) s.set(CX + dx, cross(dx, dz) - 1, CZ + dz, Math.abs(dx) == 3 ? RAFTER : Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
        }
        // The door.
        for (int dx = -2; dx <= 2; dx++) {
            int x = CX + dx;
            boolean jamb = Math.abs(dx) == 2;
            if (jamb) s.box(x, F + 1, front, x, F + 4, front, Town.TRIM);
            else {
                s.clear(x, F + 1, CZ + WIDE - 1, x, F + 4, front);
                s.set(x, F, front + 1, Town.PAVING);
            }
            s.set(x, F + 5, front, BEAM_X);
        }
        for (int side : new int[] {-1, 1}) {
            s.set(CX + side, F + 4, front, stairs(Blocks.DARK_OAK_STAIRS, side < 0 ? Direction.WEST : Direction.EAST, true));
            // The alcove's own jamb, inside.
            s.box(CX + side * 2, F + 1, CZ + WIDE, CX + side * 2, F + 4, CZ + WIDE, Town.TRIM);
            s.set(CX + side * 4, F + 4, front + 1, facing(Blocks.RED_WALL_BANNER, Direction.SOUTH));
            s.set(CX + side * 4, F + 1, front + 1, Blocks.COMPOSTER);
            Lodge.flower(s, CX + side * 4, F + 2, front + 1);
        }
        s.box(CX - 2, F + 1, CZ + WIDE - 1, CX - 2, F + 6, CZ + WIDE - 1, Town.TRIM);
        // The lamp over the door.
        s.set(CX, F + 5, front + 1, Blocks.DARK_OAK_PLANKS);
        s.set(CX, F + 4, front + 1, Lodge.HANGING);
    }

    /** Two on each long side, so that the roof is not all night inside. */
    private static void dormers(Sculpt s) {
        for (int at : new int[] {-DORMER_AT, DORMER_AT}) for (int side : new int[] {-1, 1}) {
            for (int ix = -2; ix <= 2; ix++) {
                int dx = at + ix, x = CX + dx, high = dormer(dx, side * 7) - 1;
                for (int y = F + 9; y <= high; y++) {
                    if (Math.abs(ix) == 2) s.set(x, y, CZ + side * 7, PLASTER);
                    else if (y == high) s.set(x, y, CZ + side * 7, BEAM_X);
                    else s.set(x, y, CZ + side * 7, Blocks.GLASS_PANE);
                }
                for (int dz = 3; dz < 7; dz++) {
                    int z = CZ + side * dz, roof = dormer(dx, side * dz), under = main(dx, side * dz);
                    if (roof <= under) continue;
                    if (Math.abs(ix) == 2) {
                        for (int y = under + 1; y < roof; y++) s.set(x, y, z, PLASTER);
                        continue;
                    }
                    s.clear(x, under - 1, z, x, roof - 2, z);
                    s.set(x, roof - 1, z, Blocks.SPRUCE_PLANKS);
                }
            }
        }
    }

    /** A carved crest along the ridge, and at each gable two boards that cross and go on. */
    private static void ridge(Sculpt s) {
        int y = F + ROOF[0] + 1;
        for (int dx = -LONG; dx <= LONG; dx++) {
            s.set(CX + dx, y, CZ, BEAM_X);
            if (Math.floorMod(dx, 5) == 0) s.set(CX + dx, y + 1, CZ, Blocks.DARK_OAK_FENCE);
        }
        for (int side : new int[] {-1, 1}) {
            int x = CX + side * (LONG + 1);
            s.set(x, y, CZ, Blocks.STRIPPED_SPRUCE_WOOD);
            for (int d : new int[] {-1, 1}) {
                Direction up = d < 0 ? Direction.NORTH : Direction.SOUTH;
                s.set(x, y, CZ + d, stairs(Blocks.SPRUCE_STAIRS, up, true));
                s.set(x, y + 1, CZ + d, stairs(Blocks.SPRUCE_STAIRS, up, false));
            }
        }
        // The gable over the south door has a small pair of its own.
        int top = F + GABLE[0] + 1, z = CZ + FRONT + 1;
        for (int d : new int[] {-1, 1}) s.set(CX + d, top, z, stairs(Blocks.SPRUCE_STAIRS, d < 0 ? Direction.WEST : Direction.EAST, false));
    }

    /** The main door, its porch and the sign. */
    private static void porch(Sculpt s) {
        int wall = CX - LONG;
        for (int dz = -2; dz <= 2; dz++) {
            int z = CZ + dz;
            if (Math.abs(dz) == 2) s.box(wall, F + 1, z, wall, F + 4, z, Town.TRIM);
            else s.clear(wall, F + 1, z, wall, F + 4, z);
            s.set(wall, F + 5, z, BEAM_Z);
        }
        for (int d : new int[] {-1, 1}) s.set(wall, F + 4, CZ + d, stairs(Blocks.DARK_OAK_STAIRS, d < 0 ? Direction.NORTH : Direction.SOUTH, true));
        for (int dx = 1; dx <= 3; dx++) {
            int x = wall - dx;
            for (int dz = -3; dz <= 3; dz++) {
                int z = CZ + dz, y = F + PORCH[Math.abs(dz)];
                if (Math.abs(dz) <= 2) {
                    s.set(x, F, z, Town.PAVING);
                    s.clear(x, F + 1, z, x, y - 1, z);
                }
                if (dz == 0) s.set(x, y, z, Blocks.DARK_OAK_PLANKS);
                else {
                    Direction up = dz < 0 ? Direction.SOUTH : Direction.NORTH;
                    s.set(x, y, z, dx == 3 ? stairs(Blocks.SPRUCE_STAIRS, up, false) : shingle(s, x, y, z, up));
                }
            }
        }
        int front = wall - 2;
        for (int d : new int[] {-2, 2}) {
            s.set(front, F + 1, CZ + d, Blocks.STONE_BRICK_WALL);
            s.box(front, F + 2, CZ + d, front, F + 4, CZ + d, Town.TRIM);
        }
        for (int dz = -2; dz <= 2; dz++) s.set(front, F + 5, CZ + dz, BEAM_Z);
        s.set(front, F + 6, CZ, Town.TRIM);
        s.set(front, F + 4, CZ, Lodge.HANGING);
        s.wallSign(front - 1, F + 3, CZ - 2, Direction.WEST, "killclaude.hub.great_hall.sign", 4);
        for (int d : new int[] {-3, 3}) s.set(wall - 1, F + 4, CZ + d, facing(Blocks.RED_WALL_BANNER, Direction.WEST));
    }

    private static BlockState barrel(Direction lid) {
        return Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, lid);
    }

    /** A barrel behind every place of an {@link Aisle}, and the corners between them. */
    private static void shelves(Sculpt s, boolean before) {
        for (Aisle aisle : Aisle.values()) {
            for (Face face : aisle.faces) {
                Direction out = face.faces(), right = out.getCounterClockWise();
                for (int i = -(face.wide() / 2); i <= face.wide() / 2; i++) {
                    // The barrel behind the stretch's plane, and i blocks along it.
                    int x = out.getStepX() != 0 ? (int) Math.round(face.middle().x) - Math.max(0, out.getStepX()) : (int) Math.floor(face.middle().x) + right.getStepX() * i;
                    int z = out.getStepZ() != 0 ? (int) Math.round(face.middle().z) - Math.max(0, out.getStepZ()) : (int) Math.floor(face.middle().z) + right.getStepZ() * i;
                    for (int y = F + 1; y <= F + ROWS; y++) s.set(x, y, z, barrel(out));
                }
            }
        }
        // The two corners by the door.
        for (int side : new int[] {-1, 1}) s.box(CX - LONG + 1, F + 1, CZ + side * 7, CX - LONG + 1, F + ROWS, CZ + side * 7, barrel(side < 0 ? Direction.SOUTH : Direction.NORTH));
        // The head stands clear of the roof at its two ends, under a board.
        for (int dz = -7; dz <= 7; dz++) {
            int x = CX + LONG - 1;
            if (s.v.isAir(x, F + ROWS + 1, CZ + dz)) s.set(x, F + ROWS + 1, CZ + dz, slab(Blocks.SPRUCE_SLAB, false));
        }
        if (before) s.set(CX + 4, F + ROWS, CZ - 7, barrel(Direction.NORTH));
    }

    /** Two rows of posts, a plate along each, tie beams across with braces, and a king post up to the ridge. */
    private static void frame(Sculpt s) {
        int tie = F + 11;
        for (int side : new int[] {-1, 1}) {
            for (int dx = -LONG + 1; dx < LONG; dx++) s.set(CX + dx, tie, CZ + side * 3, BEAM_X);
        }
        for (int dx : new int[] {-9, -3, 3, 9}) {
            int x = CX + dx;
            for (int dz = -4; dz <= 4; dz++) s.set(x, tie, CZ + dz, BEAM_Z);
            for (int side : new int[] {-1, 1}) {
                int z = CZ + side * 3;
                Direction out = side < 0 ? Direction.NORTH : Direction.SOUTH;
                s.set(x, F + 1, z, Blocks.POLISHED_ANDESITE);
                s.box(x, F + 2, z, x, tie - 1, z, Blocks.STRIPPED_SPRUCE_LOG);
                s.set(x, tie - 1, CZ + side * 2, stairs(Blocks.DARK_OAK_STAIRS, out, true));
                for (int i : new int[] {-1, 1}) s.set(x + i, tie - 1, z, stairs(Blocks.DARK_OAK_STAIRS, i < 0 ? Direction.EAST : Direction.WEST, true));
            }
            int under = F + ROOF[0] - 2;
            s.box(x, tie + 1, CZ, x, under, CZ, Town.TRIM);
            for (int d : new int[] {-1, 1}) {
                s.set(x, tie + 1, CZ + d, stairs(Blocks.DARK_OAK_STAIRS, d < 0 ? Direction.SOUTH : Direction.NORTH, false));
                s.set(x, under, CZ + d, stairs(Blocks.DARK_OAK_STAIRS, d < 0 ? Direction.SOUTH : Direction.NORTH, true));
            }
        }
    }

    /**
     * A long hearth down the middle with a low kerb to each side: three fires under iron grates, and between them stones with a pot
     * and candles. A grate leaves no room to walk into its fire, and whoever jumps on it stands over it.
     */
    private static void hearth(Sculpt s) {
        for (int dx = -6; dx <= 6; dx++) for (int dz = -1; dz <= 1; dz++) {
            int x = CX + dx, z = CZ + dz;
            s.set(x, F, z, Blocks.STONE_BRICKS);
            if (dz != 0) s.set(x, F + 1, z, slab(Blocks.STONE_BRICK_SLAB, false));
            else if (Math.abs(dx) == 6 || Math.abs(dx) == 2 || Math.abs(dx) == 3) {
                s.set(x, F + 1, z, Blocks.CHISELED_STONE_BRICKS);
            } else {
                s.set(x, F + 1, z, Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
                s.set(x, F + 2, z, Blocks.IRON_TRAPDOOR);
            }
        }
        s.set(CX - 3, F + 2, CZ, Blocks.CAULDRON);
        for (int dx : new int[] {-2, 2, 3}) s.set(CX + dx, F + 2, CZ, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3).setValue(BlockStateProperties.LIT, true));
    }

    /** Rugs, the storekeeper's place, the first prize, the cushion, and two banners at the head. */
    private static void furnish(Sculpt s) {
        for (int dx = -12; dx <= 12; dx++) for (int dz : new int[] {-2, 2}) rug(s, CX + dx, CZ + dz, Math.floorMod(dx, 4) == 0 ? Blocks.LIGHT_GRAY_CARPET : Blocks.BROWN_CARPET);
        // Bare boards where the storekeeper stands.
        s.set(CX - LONG + 6, F + 1, CZ + 2, Sculpt.AIR);
        for (int dx = -14; dx <= -7; dx++) for (int dz = -1; dz <= 1; dz++) rug(s, CX + dx, CZ + dz, dz == 0 ? Blocks.LIGHT_GRAY_CARPET : Blocks.BROWN_CARPET);
        for (int dx = -1; dx <= 1; dx++) for (int dz = 3; dz <= WIDE; dz++) rug(s, CX + dx, CZ + dz, dx == 0 ? Blocks.LIGHT_GRAY_CARPET : Blocks.BROWN_CARPET);
        // At the head of the fire, a cushion for the best one there will ever be.
        int cx = CX + 9;
        s.set(cx, F + 1, CZ, Blocks.CHISELED_STONE_BRICKS);
        s.set(cx, F + 2, CZ, Blocks.RED_CARPET);
        for (Direction d : Direction.Plane.HORIZONTAL) s.set(cx + d.getStepX(), F + 1, CZ + d.getStepZ(), slab(Blocks.STONE_BRICK_SLAB, false));
        for (int dx : new int[] {-1, 1}) for (int dz : new int[] {-1, 1}) s.set(cx + dx, F + 1, CZ + dz, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 2).setValue(BlockStateProperties.LIT, true));
        for (int d : new int[] {-5, 5}) s.set(CX + LONG - 1, F + 9, CZ + d, facing(Blocks.RED_WALL_BANNER, Direction.WEST));
        // The storekeeper's ledger, and his counter.
        int x = CX - LONG;
        s.set(x + 5, F + 1, CZ + 2, facing(Blocks.LECTERN, Direction.WEST));
        s.set(x + 5, F + 1, CZ + 3, slab(Blocks.SPRUCE_SLAB, true));
        s.set(x + 5, F + 2, CZ + 3, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        // First prize, for coming. Out of the way, or whoever comes in walks into it.
        s.set(x + 5, F + 1, CZ - 3, Blocks.STRIPPED_SPRUCE_WOOD);
        s.set(x + 5, F + 2, CZ - 3, Blocks.POTTED_DEAD_BUSH);
        s.chat(x + 7, F + 1, CZ - 3, "killclaude.hub.trophies.first");
    }

    private static void rug(Sculpt s, int x, int z, Block carpet) {
        if (s.v.isAir(x, F + 1, z)) s.set(x, F + 1, z, carpet);
    }

    /** Low, or they stand before the walls that count. Three on each side of the fire, and the third is taken. */
    private static void chests(Sculpt s) {
        for (boolean north : new boolean[] {true, false}) {
            int z = north ? CZ - 3 : CZ + 3, x = north ? CX - 1 : CX + 4;
            Direction faces = north ? Direction.SOUTH : Direction.NORTH;
            s.set(x, F + 1, z, facing(Blocks.CHEST, faces).setValue(BlockStateProperties.CHEST_TYPE, north ? ChestType.RIGHT : ChestType.LEFT));
            s.set(x + 1, F + 1, z, facing(Blocks.CHEST, faces).setValue(BlockStateProperties.CHEST_TYPE, north ? ChestType.LEFT : ChestType.RIGHT));
            s.set(x + 2, F + 1, z, facing(Blocks.CHEST, faces));
        }
    }

    /** Lanterns over the fire from the tie beams, over the aisles from the roof, and by the doors. */
    private static void lights(Sculpt s) {
        for (int dx : new int[] {-9, -3, 3, 9}) for (int d : new int[] {-1, 1}) Lodge.hang(s, CX + dx, F + 10, CZ + d * 2, 1);
        for (int dx : new int[] {-12, -6, 0, 6, 12}) for (int side : new int[] {-1, 1}) {
            // From whatever boards are there, down to over the barrels' top row.
            int z = CZ + side * 4, y = F + 10;
            while (y < F + 18 && s.v.isAir(CX + dx, y + 1, z)) y++;
            Lodge.hang(s, CX + dx, y, z, y - (F + 8));
        }
    }

    private static void outside(Sculpt s) {
        for (int d : new int[] {-6, 6}) Town.lamp(s, CX - LONG - 2, F + 1, CZ + d, d < 0 ? Direction.SOUTH : Direction.NORTH);
        // Firewood under the eaves, and what didn't fit inside.
        for (int side : new int[] {-1, 1}) {
            int z = CZ + side * (WIDE + 1);
            for (int dx = 6; dx <= 9; dx++) {
                s.set(CX + dx, F + 1, z, BEAM_Z);
                if (dx == 7 || dx == 8) s.set(CX + dx, F + 2, z, BEAM_Z);
            }
        }
        Lodge.clutter(s, CX - 9, F + 1, CZ + WIDE + 1, Direction.SOUTH);
        s.set(CX - 13, F + 1, CZ + WIDE + 1, barrel(Direction.UP));
        s.set(CX - 12, F + 1, CZ - WIDE - 1, barrel(Direction.UP));
        s.set(CX - 11, F + 1, CZ - WIDE - 1, facing(Blocks.CHEST, Direction.NORTH));
        for (int dx = -14; dx <= 14; dx++) for (int side : new int[] {-1, 1}) {
            int x = CX + dx, z = CZ + side * (WIDE + 1);
            if (side > 0 && Math.abs(dx) < 7 || !s.v.isAir(x, F + 1, z) || !s.v.isFull(x, F, z)) continue;
            if (s.roll(x, F, z, 4419) < 0.3) {
                s.set(x, F, z, Blocks.GRASS_BLOCK);
                s.set(x, F + 1, z, s.roll(x, F, z, 4421) < 0.5 ? Blocks.FERN : Blocks.FLOWERING_AZALEA);
            }
        }
    }
}
