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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.Vec3;

/**
 * The great hall (docs/HUB.md §2b, docs/UNLOCKS.md §4): Claude's storage, and the biggest thing he built at home. A nave from the door
 * in the west to a small east end, crossed by a wider hall, under copper and a lantern tower. Each of its three ends is an aisle with
 * barrels up its walls: weapons in the north, Common and Uncommon items in the south, Rare and Legendary items at the head. What hangs
 * in front of the barrels is drawn by each player's own game (meta/unlock/client/Collection), because everybody has unlocked something
 * else. The {@link Aisle}s here say where.
 *
 * <p>In the nave: the storekeeper with the ledger, the dead bush that is first prize for coming, and under the tower a cushion for the
 * best thing there will ever be.
 *
 * <p>In the wrong version one barrel of the weapons' top row has its lid to the wall.
 */
public final class HubStorage {
    private HubStorage() {}

    private static final Plot PLOT = Homestead.plot("class_hall");
    /** The block you walk on, and the middle of the crossing. */
    private static final int F = PLOT.y(), CX = PLOT.x(), CZ = PLOT.z();
    /** The nave, along x. */
    private static final int X0 = CX - 14, X1 = CX + 14, NZ0 = CZ - 4, NZ1 = CZ + 4, NAVE_EAVE = F + 13;
    /** The hall across it, along z. Both ridges are equally high. */
    private static final int TX0 = CX - 7, TX1 = CX + 7, Z0 = CZ - 13, Z1 = CZ + 13, EAVE = F + 10;
    /** Rows of barrels, from the floor. */
    public static final int ROWS = 5;
    /**
     * How big a thing on a wall may be, in blocks, and how many of those lie from one to the next: the first pair that has room for all
     * of them. So a wall is loose while it can be, then full, and only then do things get smaller.
     */
    private static final double[][] FITS = {{1, 2}, {1, 1}, {2 / 3.0, 1}, {0.5, 1}};

    public static final Vec3 MIDDLE = new Vec3(CX + 0.5, F + 1, CZ + 0.5);
    /** Where the storekeeper keeps the ledger. His screen shuts when you walk off from here. */
    public static final Vec3 DESK = new Vec3(X0 + 6.5, F + 1, CZ + 2.5);
    /** Just inside the door, looking up the nave. */
    public static final Vec3 ARRIVE = new Vec3(X0 + 2.5, F + 1, CZ + 0.5);
    public static final float ARRIVE_YAW = -90;
    /** On top of every third chest sits a cat. Its feet are here. */
    public static final List<Vec3> CATS = List.of(new Vec3(CX + 1.5, F + 1.875, Z0 + 6.5), new Vec3(CX + 1.5, F + 1.875, Z1 - 5.5));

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

    /** One end of the hall, for one section of the collection. Its stretches go from the left of whoever walks in to their right. */
    public enum Aisle {
        WEAPONS(new Face(new Vec3(TX0 + 2, F + 1.5, Z0 + 5.5), Direction.EAST, 7), new Face(new Vec3(CX + 0.5, F + 1.5, Z0 + 2), Direction.SOUTH, 11),
                new Face(new Vec3(TX1 - 1, F + 1.5, Z0 + 5.5), Direction.WEST, 7)),
        ITEMS(new Face(new Vec3(TX1 - 1, F + 1.5, Z1 - 4.5), Direction.WEST, 7), new Face(new Vec3(CX + 0.5, F + 1.5, Z1 - 1), Direction.NORTH, 11),
                new Face(new Vec3(TX0 + 2, F + 1.5, Z1 - 4.5), Direction.EAST, 7)),
        RARE_ITEMS(new Face(new Vec3(X1 - 3.5, F + 1.5, NZ0 + 2), Direction.SOUTH, 5), new Face(new Vec3(X1 - 1, F + 1.5, CZ + 0.5), Direction.WEST, 5),
                new Face(new Vec3(X1 - 3.5, F + 1.5, NZ1 - 1), Direction.NORTH, 5));

        public final List<Face> faces;

        Aisle(Face... faces) {
            this.faces = List.of(faces);
        }

        /** The wall at its end, which its name hangs over. */
        public Face end() {
            return faces.get(1);
        }

        /** Whether somebody there stands in this aisle, or a few steps before it. */
        public boolean near(Vec3 at) {
            Vec3 off = at.subtract(end().middle());
            Direction out = end().faces();
            double away = off.x * out.getStepX() + off.z * out.getStepZ(), beside = Math.abs(off.x * out.getStepZ()) + Math.abs(off.z * out.getStepX());
            return away > -1 && away < 12 && beside < end().wide() / 2.0 + 2 && Math.abs(off.y) < 6;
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

    static void build(Site site, boolean before) {
        Sculpt s = site.sculpt;
        List<Lodge.Wing> wings = List.of(
                Lodge.wing(X0, NZ0, X1, NZ1, NAVE_EAVE, true),
                Lodge.wing(TX0, Z0, TX1, Z1, EAVE, false),
                new Lodge.Wing(X0 - 2, CZ - 3, X0, CZ + 3, F + 5, true, true, 5));
        Mix floor = (x, y, z, seed, depth) -> (Math.floorMod(x - CX, 5) == 0 || Math.floorMod(z - CZ, 9) == 5 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.SPRUCE_PLANKS).defaultBlockState();
        Lodge.house(s, F, wings, Lodge.FILL, floor, Lodge.COPPER);
        windows(s);
        tower(s);
        Lodge.doorway(s, X0, F, CZ, Direction.WEST, 1, 4);
        front(s);
        gables(s);
        shelves(s, before);
        beams(s);
        nave(s);
        chests(s);
        outside(s);
        Lodge.path(s, X0 - 6, CZ + 0.5, X0 - 1, CZ + 0.5, F, 2.6);
        Lodge.lawn(s, PLOT);
        // Behind the ledger, looking at whoever comes in.
        site.labels.put("storekeeper", Site.mid(X0 + 6, F + 1, CZ + 2));
        site.camera("hall_out", CX - 26, F + 7, CZ - 15, CX - 2, F + 9, CZ).camera("hall_back", CX + 28, F + 18, CZ - 30, CX, F + 8, CZ).camera("hall_side", CX + 4, F + 14, CZ + 38, CX, F + 8, CZ)
                .camera("hall_in", X0 + 1.5, F + 2.7, CZ + 0.5, CX + 10, F + 3.5, CZ + 0.5).camera("hall_desk", X0 + 2, F + 2.7, CZ - 1.5, X0 + 7, F + 2.2, CZ + 2.5)
                .camera("hall_north", CX + 0.5, F + 2.7, CZ + 2.5, CX + 0.5, F + 3, Z0 + 2).camera("hall_south", CX + 0.5, F + 2.7, CZ - 1.5, CX + 0.5, F + 3, Z1 - 1)
                .camera("hall_east", CX + 2.5, F + 2.7, CZ + 0.5, X1 - 1, F + 3, CZ + 0.5).camera("hall_west", X1 - 3, F + 3, CZ + 0.5, X0, F + 6, CZ + 0.5)
                .camera("hall_roof", CX - 1.5, F + 2, CZ + 2.5, CX + 0.5, F + 20, CZ);
    }

    private static BlockState barrel(Direction lid) {
        return Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, lid);
    }

    /** Whether barrels stand before this piece of wall: everywhere but in the nave's west arm. */
    private static boolean shelved(int x, int z) {
        return x > TX0 - 1 || z < NZ0 || z > NZ1;
    }

    /**
     * Nobody needs a window behind a shelf, so those are boarded up. The light comes in over the barrels instead: a band of glass under
     * every eave, and a taller one high in the nave.
     */
    private static void windows(Sculpt s) {
        for (int x = X0; x <= X1; x++) {
            for (int z = Z0; z <= Z1; z++) {
                // Only the outer walls, and of those only what stands between two posts.
                if (!s.v.at(x, F + 4, z).is(Blocks.GLASS_PANE)) continue;
                boolean nave = z == NZ0 || z == NZ1 || x == X1;
                if (shelved(x, z)) for (int y = F + 2; y <= F + ROWS + 1; y++) s.set(x, y, z, Lodge.FILL);
                for (int y = F + (shelved(x, z) ? ROWS + 2 : 7); y <= (nave ? NAVE_EAVE : EAVE) - 2; y++) s.set(x, y, z, Blocks.GLASS_PANE);
            }
        }
    }

    /** A lantern over the crossing: glass on all four sides, so the cushion below stands in daylight. */
    private static void tower(Sculpt s) {
        int y0 = F + 16, y1 = F + 23;
        s.clear(CX - 1, F + 14, CZ - 1, CX + 1, y1, CZ + 1);
        for (int x = CX - 2; x <= CX + 2; x++) {
            for (int z = CZ - 2; z <= CZ + 2; z++) {
                boolean ex = Math.abs(x - CX) == 2, ez = Math.abs(z - CZ) == 2;
                if (!ex && !ez) continue;
                s.box(x, y0, z, x, y1, z, ex && ez ? Mix.of(Lodge.POST) : Mix.of(Blocks.GLASS_PANE));
                for (int y : new int[] {y0, y0 + 3, y1}) if (!(ex && ez)) s.set(x, y, z, Lodge.POST.setValue(RotatedPillarBlock.AXIS, ex ? Direction.Axis.Z : Direction.Axis.X));
            }
        }
        // A steep hat with a wide brim, and a rod for the weather.
        for (int i = 0; i <= 3; i++) {
            int r = 3 - i, y = y1 + 1 + i * 2 - (i > 0 ? 1 : 0);
            for (int x = CX - r; x <= CX + r; x++) {
                for (int z = CZ - r; z <= CZ + r; z++) {
                    int dx = x - CX, dz = z - CZ;
                    if (Math.max(Math.abs(dx), Math.abs(dz)) < r) continue;
                    if (r == 0) {
                        s.box(x, y - 1, z, x, y, z, Blocks.WAXED_CUT_COPPER);
                        continue;
                    }
                    Direction in = Math.abs(dx) >= Math.abs(dz) ? dx > 0 ? Direction.WEST : Direction.EAST : dz > 0 ? Direction.NORTH : Direction.SOUTH;
                    s.set(x, y, z, stairs(Blocks.WAXED_CUT_COPPER_STAIRS, in, false));
                    if (i > 0) s.set(x, y - 1, z, Blocks.WAXED_CUT_COPPER);
                }
            }
        }
        int tip = y1 + 7;
        s.set(CX, tip, CZ, Blocks.GOLD_BLOCK);
        s.set(CX, tip + 1, CZ, Blocks.LIGHTNING_ROD);
        // The lamps, on long chains.
        for (int d = -1; d <= 1; d++) s.set(CX + d, y1, CZ, Lodge.POST.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        for (int d : new int[] {-1, 1}) Lodge.hang(s, CX + d, y1 - 1, CZ, 4);
    }

    /** The west front: tall glass over the door, a lamp under the porch and the sign. */
    private static void front(Sculpt s) {
        for (int z = NZ0 + 1; z < NZ1; z++) {
            int high = NAVE_EAVE + 4 - Math.abs(z - CZ);
            for (int y = F + 10; y <= high; y++) s.set(X0, y, z, z == CZ || y == F + 14 ? Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState());
        }
        s.set(X0 - 1, F + 5, CZ, Lodge.HANGING);
        s.wallSign(X0 - 3, F + 3, CZ - 3, Direction.WEST, "killclaude.hub.great_hall.sign", 4);
        for (int z : new int[] {CZ - 2, CZ + 2}) s.set(X0 - 1, F + 6, z, facing(Blocks.ORANGE_WALL_BANNER, Direction.WEST));
    }

    /** Glass under the roof at the three other ends. The head of the nave has a round one, the colour of what hangs under it. */
    private static void gables(Sculpt s) {
        for (int z : new int[] {Z0, Z1}) {
            for (int x = TX0 + 3; x <= TX1 - 3; x++) {
                for (int y = EAVE + 1; y <= EAVE + 6 - Math.abs(x - CX); y++) s.set(x, y, z, x == CX || y == EAVE + 3 ? Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState());
            }
        }
        for (int z = NZ0 + 1; z < NZ1; z++) {
            for (int y = F + 8; y <= F + 14; y++) {
                double d = Math.hypot(z - CZ, y - F - 11);
                if (d < 2.6) s.set(X1, y, z, d < 1 ? Blocks.YELLOW_STAINED_GLASS : Math.floorMod(z + y, 2) == 0 ? Blocks.ORANGE_STAINED_GLASS : Blocks.YELLOW_STAINED_GLASS);
                else if (d < 3.5) s.set(X1, y, z, Blocks.STRIPPED_SPRUCE_WOOD);
            }
        }
    }

    /** A barrel behind every place of an {@link Aisle}, the corners between them, and a board on top with what didn't fit. */
    private static void shelves(Sculpt s, boolean before) {
        int top = F + ROWS + 1;
        for (Aisle aisle : Aisle.values()) {
            for (Face face : aisle.faces) {
                Direction out = face.faces(), right = out.getCounterClockWise();
                // The end wall's row goes on behind the side rows, into both corners.
                int half = face.wide() / 2 + (face == aisle.end() ? 1 : 0);
                for (int i = -half; i <= half; i++) {
                    // The barrel behind the stretch's plane, and i blocks along it.
                    int x = out.getStepX() != 0 ? (int) Math.round(face.middle().x) - Math.max(0, out.getStepX()) : (int) Math.floor(face.middle().x) + right.getStepX() * i;
                    int z = out.getStepZ() != 0 ? (int) Math.round(face.middle().z) - Math.max(0, out.getStepZ()) : (int) Math.floor(face.middle().z) + right.getStepZ() * i;
                    for (int y = F + 1; y <= F + ROWS; y++) s.set(x, y, z, barrel(out));
                    s.set(x, top, z, slab(Blocks.SPRUCE_SLAB, false));
                    double k = s.roll(x, top, z, 4407);
                    if (Math.abs(i) == half && face == aisle.end()) {
                        s.set(x, top, z, Blocks.BARREL);
                        s.set(x, top + 1, z, Blocks.LANTERN);
                    } else if (k < 0.08) s.set(x, top, z, Blocks.HAY_BLOCK);
                    else if (k < 0.16) s.set(x, top, z, barrel(Direction.UP));
                    else if (k < 0.2) s.set(x, top, z, Blocks.CRAFTING_TABLE);
                }
            }
        }
        if (before) s.set(TX1 - 1, F + ROWS, Z0 + 4, barrel(Direction.EAST));
    }

    /** Beams from wall to wall, each with a pair of lanterns. */
    private static void beams(Sculpt s) {
        for (int x : new int[] {X0 + 4, X1 - 4}) {
            for (int z = NZ0 + 1; z < NZ1; z++) s.set(x, NAVE_EAVE, z, Lodge.POST.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
            for (int d : new int[] {-2, 2}) Lodge.hang(s, x, NAVE_EAVE - 1, CZ + d, 4);
        }
        for (int z : new int[] {Z0 + 5, Z1 - 5}) {
            for (int x = TX0 + 1; x < TX1; x++) s.set(x, EAVE, z, Lodge.POST.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            for (int d : new int[] {-3, 3}) Lodge.hang(s, CX + d, EAVE - 1, z, 2);
        }
    }

    /** A runner from the door to the head, the storekeeper's place, the first prize, and the cushion. */
    private static void nave(Sculpt s) {
        for (int x = X0 + 1; x <= X1 - 2; x++) {
            if (Math.abs(x - CX) < 3) continue;
            for (int d = -1; d <= 1; d++) s.set(x, F + 1, CZ + d, d == 0 ? Blocks.ORANGE_CARPET : Blocks.BROWN_CARPET);
        }
        // In the middle of everything, a cushion for the best one there will ever be.
        s.set(CX, F + 1, CZ, Blocks.CHISELED_STONE_BRICKS);
        s.set(CX, F + 2, CZ, Blocks.RED_CARPET);
        for (Direction d : Direction.Plane.HORIZONTAL) s.set(CX + d.getStepX(), F + 1, CZ + d.getStepZ(), slab(Blocks.STONE_BRICK_SLAB, false));
        for (int dx : new int[] {-1, 1}) for (int dz : new int[] {-1, 1}) s.set(CX + dx, F + 1, CZ + dz, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 2).setValue(BlockStateProperties.LIT, true));
        // The storekeeper's ledger, and his counter.
        s.set(X0 + 5, F + 1, CZ + 2, facing(Blocks.LECTERN, Direction.WEST));
        s.set(X0 + 5, F + 1, CZ + 3, slab(Blocks.SPRUCE_SLAB, true));
        s.set(X0 + 5, F + 2, CZ + 3, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        Lodge.clutter(s, X0 + 1, F + 1, CZ + 3, Direction.NORTH);
        // First prize, for coming.
        s.set(X0 + 5, F + 1, CZ - 3, Blocks.STRIPPED_SPRUCE_WOOD);
        s.set(X0 + 5, F + 2, CZ - 3, Blocks.POTTED_DEAD_BUSH);
        // Against the wall, or whoever comes in walks into it.
        s.chat(X0 + 6, F + 1, CZ - 3, "killclaude.hub.trophies.first");
    }

    /** Low, or they stand before the walls that count. Three in each of the big aisles, and the third is taken. */
    private static void chests(Sculpt s) {
        for (boolean north : new boolean[] {true, false}) {
            int z = north ? Z0 + 6 : Z1 - 6;
            Direction faces = north ? Direction.SOUTH : Direction.NORTH;
            for (int x : new int[] {CX - 1, CX}) {
                s.set(x, F + 1, z, facing(Blocks.CHEST, faces).setValue(BlockStateProperties.CHEST_TYPE, (x == CX) == north ? ChestType.LEFT : ChestType.RIGHT));
            }
            s.set(CX + 1, F + 1, z, facing(Blocks.CHEST, faces));
            for (int x = CX - 2; x <= CX + 2; x++) for (int dz = -1; dz <= 1; dz++) if (s.v.isAir(x, F + 1, z + dz)) s.set(x, F + 1, z + dz, Math.abs(x - CX) == 2 || dz != 0 ? Blocks.BROWN_CARPET : Blocks.ORANGE_CARPET);
        }
    }

    private static void outside(Sculpt s) {
        for (int z : new int[] {CZ - 5, CZ + 5}) {
            s.set(X0 - 2, F + 1, z, Blocks.COMPOSTER);
            Lodge.flower(s, X0 - 2, F + 2, z);
        }
        // What didn't fit inside either.
        Lodge.clutter(s, TX0 - 2, F + 1, NZ1 + 2, Direction.SOUTH);
        s.set(TX1 + 2, F + 1, NZ0 - 2, barrel(Direction.UP));
        s.set(TX1 + 3, F + 1, NZ0 - 2, facing(Blocks.CHEST, Direction.NORTH));
    }
}
