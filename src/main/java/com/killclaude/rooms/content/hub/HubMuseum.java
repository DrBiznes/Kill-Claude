package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Wilds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The museum (docs/HUB.md §2f): a museum of natural history. A long front of cream sandstone with bands of slate, two towers and a round
 * arch on the square, and behind it the great hall under a ridge of glass, with a chicken put together from memory. The two wings hold the
 * bestiary, every case under a cloth until somebody has met what belongs there. A stair at the far end parts to both sides and leads to the
 * gallery, round the hall and over the wings: every boss a player has beaten stands there, as it was before.
 *
 * <p>In the wrong version the chicken has a leg too many and one column is upside down.
 */
public final class HubMuseum {
    private static final Plot PLOT = Homestead.plot("museum");
    private static final int F = PLOT.y(), CX = PLOT.x(), CZ = PLOT.z();
    /** The north and south walls, the hall's side walls and the wings' ends (from the middle). One more bay to a wing is a matter of {@code END}. */
    private static final int Z0 = CZ - 9, Z1 = CZ + 9, HALL = 8, END = 19;
    /** The gallery's floor, and the top course of the wings' walls. */
    private static final int G = F + 5, WALL = F + 10;

    private static final Mix CREAM = Mix.patches(Blocks.SMOOTH_SANDSTONE, 9, Blocks.CUT_SANDSTONE, 1);
    private static final Block SLATE = Blocks.CYAN_TERRACOTTA;
    private static final Block TILE = Blocks.DEEPSLATE_TILE_STAIRS, ODD = Blocks.DEEPSLATE_BRICK_STAIRS;

    /**
     * One place for a figure.
     *
     * @param feet  the block the figure stands in
     * @param faces the way it looks
     */
    public record Case(BlockPos feet, Direction faces) {}

    /** Every case, in the order they fill: from the door, the east wing (left) first, round its walls and then its island. */
    public static final List<Case> CASES = cases();

    /** Where the beaten bosses stand, upstairs, in the order they fill: first what is seen from the hall, then over the wings. A free place shows nothing. */
    public static final List<Case> GALLERY = gallery();

    /** Where the curator stands, and the screen with the bestiary is his. */
    public static final BlockPos DESK = new BlockPos(CX + 5, F + 1, Z0 + 3);

    /** The middle of the building: from here it is measured who is near enough to see what stands in it. */
    public static final BlockPos MIDDLE = new BlockPos(CX, F + 5, CZ);

    private static BlockPos at(int dx, int y, int z) {
        return new BlockPos(CX + dx, y, z);
    }

    private static List<Case> cases() {
        List<Case> out = new ArrayList<>();
        for (int side : new int[] {1, -1}) wing(out, side, F + 2);
        return List.copyOf(out);
    }

    /** Round one wing: the north wall going out, the end, the south wall coming back, and both sides of the screen in the middle. */
    private static void wing(List<Case> out, int side, int y) {
        Direction outward = side > 0 ? Direction.EAST : Direction.WEST;
        for (int dx = 10; dx <= END - 3; dx += 2) out.add(new Case(at(side * dx, y, Z0 + 1), Direction.SOUTH));
        for (int z = Z0 + 3; z <= Z1 - 3; z += 2) out.add(new Case(at(side * (END - 1), y, z), outward.getOpposite()));
        for (int dx = END - 3; dx >= 10; dx -= 2) out.add(new Case(at(side * dx, y, Z1 - 1), Direction.NORTH));
        for (int z = CZ + 4; z >= CZ - 4; z -= 2) out.add(new Case(at(side * 14, y, z), outward));
        for (int z = CZ - 4; z <= CZ + 4; z += 2) out.add(new Case(at(side * 12, y, z), outward.getOpposite()));
    }

    private static List<Case> gallery() {
        List<Case> out = new ArrayList<>();
        // Over the far end of the hall, and along its two sides.
        for (int dx : new int[] {0, 2, -2}) out.add(new Case(at(dx, G, Z1 - 1), Direction.NORTH));
        for (int dx : new int[] {5, -5}) out.add(new Case(at(dx, G + 1, Z1 - 1), Direction.NORTH));
        for (int z : new int[] {CZ + 7, CZ + 5, CZ - 4, CZ - 6}) {
            out.add(new Case(at(7, G + 1, z), Direction.WEST));
            out.add(new Case(at(-7, G + 1, z), Direction.EAST));
        }
        for (int side : new int[] {1, -1}) wing(out, side, G + 1);
        return List.copyOf(out);
    }

    private final Site site;
    private final Sculpt s;
    private final boolean before;

    private HubMuseum(Site site, boolean before) {
        this.site = site;
        this.s = site.sculpt;
        this.before = before;
    }

    static void build(Site site, boolean before) {
        new HubMuseum(site, before).make();
    }

    private void make() {
        ground();
        roofs();
        walls();
        floors();
        endGables();
        front();
        for (int side : new int[] {-1, 1}) tower(side);
        back();
        stair();
        galleries();
        plinths();
        desk();
        chicken();
        lights();
        furnish();
        garden();
        site.labels.put("curator", Site.mid(DESK.getX(), DESK.getY(), DESK.getZ()));
        site.arrival("museum", CX + 0.5, F + 1, Z0 - 3.5, 0);
        site.arrival("museum_gallery", CX + 6.5, G + 1, CZ + 6.5, 135);
        cameras();
    }

    private void cameras() {
        site.camera("mus_square", 50, 126, 27, CX, F + 9, Z0).camera("mus_front", CX + 0.5, F + 4, Z0 - 17, CX + 0.5, F + 10, Z0)
                .camera("mus_out", CX + 24, F + 13, Z0 - 17, CX, F + 7, CZ).camera("mus_roof", CX + 26, F + 30, CZ + 16, CX, F + 8, CZ)
                .camera("mus_south", CX - 14, F + 7, Z1 + 18, CX + 1, F + 7, CZ).camera("mus_in", CX + 0.5, F + 2.7, Z0 + 0.7, CX + 0.5, F + 7.5, CZ)
                .camera("mus_hall", CX + 3.5, F + 6.7, Z1 - 1.5, CX - 1, F + 7.5, CZ - 3).camera("mus_up", CX + 0.5, F + 6.7, Z1 - 1.5, CX + 0.5, F + 8, Z0)
                .camera("mus_gallery", CX - 6.5, G + 3, CZ + 7.5, CX + 6, G + 1, CZ - 5).camera("mus_north", CX + 10.5, G + 3.2, Z0 + 2.5, CX + 17, G + 1, CZ + 5)
                .camera("mus_wing_west", CX - 9.5, F + 3.6, Z0 + 1.5, CX - 17, F + 2, CZ + 4).camera("mus_wing_east", CX + 9.5, F + 3.6, Z1 - 1.5, CX + 17, F + 2, CZ - 5)
                .camera("mus_west", CX - 4, F + 3, CZ, CX - 15, F + 2.5, CZ + 1).camera("mus_east", CX + 15.5, F + 3.4, Z0 + 1.5, CX + 16, F + 2, Z1);
    }

    /** What was there goes, and under everything lies the town's stone. */
    private void ground() {
        for (int x = CX - END - 1; x <= CX + END + 1; x++) for (int z = Z0 - 2; z <= Z1 + 3; z++) s.clear(x, F + 1, z, x, F + 24, z);
        for (int x = CX - END; x <= CX + END; x++) for (int z = Z0; z <= Z1; z++) s.box(x, F - 2, z, x, F, z, Town.FOOT);
    }

    // ---- Walls ---------------------------------------------------------------------------------

    /** A course of the outer wall: stone at the foot, two thin bands of slate, cream between. */
    private void course(int x, int y, int z) {
        if (y <= F + 2) s.set(x, y, z, Town.FOOT);
        else if (y == G) s.set(x, y, z, SLATE);
        else if (y == WALL - 1) s.set(x, y, z, SLATE);
        else s.set(x, y, z, CREAM);
    }

    /** Stone two courses high against a wing's wall, on the outside of it; indoors it is smooth down to a skirting. */
    private void foot(int x, int z, Direction out) {
        s.set(x, F + 1, z, Blocks.POLISHED_ANDESITE);
        s.set(x, F + 2, z, CREAM);
        s.set(x + out.getStepX(), F + 1, z + out.getStepZ(), Town.FOOT);
        s.set(x + out.getStepX(), F + 2, z + out.getStepZ(), stairs(Blocks.STONE_BRICK_STAIRS, out.getOpposite(), false));
    }

    private void walls() {
        for (int side : new int[] {-1, 1}) {
            // The wings' long sides.
            for (int wall : new int[] {-1, 1}) {
                int z = wall < 0 ? Z0 : Z1;
                Direction out = wall < 0 ? Direction.NORTH : Direction.SOUTH;
                for (int dx = HALL + 1; dx <= END; dx++) {
                    int x = CX + side * dx;
                    for (int y = F + 1; y <= WALL + 1; y++) course(x, y, z);
                    foot(x, z, out);
                    s.set(x, WALL, z + wall, stairs(Blocks.SMOOTH_SANDSTONE_STAIRS, out.getOpposite(), true));
                    if (dx >= 11 && (dx - 11) % 4 == 0) pilaster(x, z + wall);
                }
                for (int dx : new int[] {13, 17}) window(CX + side * dx, z, out);
            }
            // The ends, ready for one more bay: the next arch is drawn and bricked up.
            int x = CX + side * END;
            Direction out = side < 0 ? Direction.WEST : Direction.EAST;
            for (int z = Z0; z <= Z1; z++) {
                for (int y = F + 1; y <= WALL + 1; y++) course(x, y, z);
                foot(x, z, out);
                int d = Math.abs(z - CZ);
                if (z > Z0 && z < Z1) s.set(x + side, WALL, z, stairs(Blocks.SMOOTH_SANDSTONE_STAIRS, out.getOpposite(), true));
                for (int y = F + 3; y <= F + 9; y++) {
                    int top = F + 6 + (int) Math.round(Math.sqrt(Math.max(0, 3.5 * 3.5 - d * d)));
                    if (d <= 3 && y <= top) s.set(x, y, z, y == top || d == 3 ? Mix.of(SLATE) : Mix.patches(Blocks.STONE_BRICKS, 5, Blocks.MOSSY_STONE_BRICKS, 1));
                }
                if (d == 5 || d == 9) pilaster(x + side, z);
            }
            // The hall's side walls, from the tower to the back.
            int hx = CX + side * HALL;
            for (int z = Z0 + 1; z < Z1; z++) for (int y = F + 1; y <= F + 12; y++) s.set(hx, y, z, y == F + 1 || y == G ? Mix.of(Blocks.POLISHED_ANDESITE) : y == WALL ? Mix.of(SLATE) : CREAM);
            // Through to the wings, below and upstairs, under a round head.
            for (int z = CZ - 2; z <= CZ + 2; z++) {
                int d = Math.abs(z - CZ);
                for (int floor : new int[] {F, G}) {
                    s.clear(hx, floor + 1, z, hx, floor + 4, z);
                    if (d == 2) s.set(hx, floor + 4, z, stairs(Blocks.SMOOTH_SANDSTONE_STAIRS, z < CZ ? Direction.NORTH : Direction.SOUTH, true));
                }
            }
        }
    }

    /** It stands a block out of the wall, with a foot, the bands round it, and a head over the cornice. */
    private void pilaster(int x, int z) {
        for (int y = F + 1; y < WALL; y++) course(x, y, z);
        s.box(x, F + 1, z, x, F + 2, z, Town.FOOT);
        s.set(x, WALL - 2, z, Blocks.CHISELED_SANDSTONE);
        s.set(x, WALL, z, Blocks.SMOOTH_SANDSTONE);
        s.set(x, WALL + 1, z, Blocks.SANDSTONE_WALL);
    }

    /** Three wide with a round head, through both floors, with a sill that moss has found. */
    private void window(int x, int z, Direction out) {
        Direction side = out.getClockWise();
        for (int i = -1; i <= 1; i++) {
            int px = x + side.getStepX() * i, pz = z + side.getStepZ() * i, oz = pz + out.getStepZ();
            for (int y = F + 3; y <= F + 8; y++) if (y != G) s.set(px, y, pz, Blocks.GLASS_PANE);
            s.set(px, F + 2, oz, stairs(Blocks.SMOOTH_SANDSTONE_STAIRS, out.getOpposite(), true));
            if (s.roll(px, F + 3, oz, 4101) < 0.4) s.set(px, F + 3, oz, Blocks.MOSS_CARPET);
        }
        s.set(x, F + 9, z, Blocks.GLASS_PANE);
        for (int i : new int[] {-1, 1}) s.set(x + side.getStepX() * i, F + 9, z, stairs(Blocks.STONE_BRICK_STAIRS, i < 0 ? side.getOpposite() : side, true));
        s.set(x, WALL, z, Blocks.GREEN_TERRACOTTA);
    }

    // ---- Floors --------------------------------------------------------------------------------

    private void floors() {
        for (int x = CX - HALL + 1; x < CX + HALL; x++) for (int z = Z0 + 1; z < Z1; z++) {
            int dx = Math.abs(x - CX);
            s.set(x, F, z, dx == 4 ? Blocks.POLISHED_DEEPSLATE : Math.floorMod(dx + z, 2) == 0 ? Blocks.SMOOTH_SANDSTONE : Blocks.POLISHED_DIORITE);
        }
        for (int side : new int[] {-1, 1}) {
            s.box(CX + side * HALL, F, CZ - 2, CX + side * HALL, F, CZ + 2, Blocks.POLISHED_ANDESITE);
            for (int dx = HALL + 1; dx < END; dx++) for (int z = Z0 + 1; z < Z1; z++) {
                int x = CX + side * dx;
                boolean edge = dx == HALL + 1 || dx == END - 1 || z == Z0 + 1 || z == Z1 - 1;
                s.set(x, F, z, edge ? Blocks.POLISHED_ANDESITE : Blocks.BIRCH_PLANKS);
                s.set(x, G, z, Math.abs(z - CZ) == 5 ? Blocks.STRIPPED_SPRUCE_WOOD : edge ? Blocks.SMOOTH_STONE : Blocks.BIRCH_PLANKS);
            }
            s.box(CX + side * HALL, G, CZ - 2, CX + side * HALL, G, CZ + 2, Blocks.POLISHED_ANDESITE);
        }
    }

    // ---- Roofs ---------------------------------------------------------------------------------

    /** The wings' roof, ridge along x: steep at the eave, gentle on top. The top of what is laid, in half blocks over {@code F}. */
    private static int wingRoof(int dx, int z) {
        int d = Math.min(z - (Z0 - 1), Z1 + 1 - z);
        if (dx > END || d < 0) return 0;
        return d <= 2 ? (12 + d) * 2 : 28 + (d - 1) / 2;
    }

    /** The hall's roof, ridge along z, with glass along the top. */
    private static int hallRoof(int dx, int z) {
        if (dx > HALL + 1 || z < Z0 || z > Z1) return 0;
        return (13 + Math.min(HALL + 1 - dx, 6)) * 2 + (dx <= 1 ? 2 : 0);
    }

    private static int roof(int dx, int z) {
        // The wings run into the hall's slopes, but not under its glass or past its gables.
        int wing = dx >= 4 && (dx > HALL + 1 || z >= Z0 && z <= Z1) ? wingRoof(dx, z) : 0;
        return Math.max(wing, hallRoof(dx, z));
    }

    private void roofs() {
        for (int x = CX - END; x <= CX + END; x++) for (int z = Z0 - 1; z <= Z1 + 1; z++) {
            int dx = Math.abs(x - CX), h = roof(dx, z);
            if (h == 0) continue;
            int y = F + (h - 1) / 2;
            boolean hall = h == hallRoof(dx, z) && h > wingRoof(dx, z), inside = z > Z0 && z < Z1 && dx < END;
            if (hall && dx <= 2) {
                if (!inside) s.set(x, y, z, Blocks.DEEPSLATE_TILES);
                else if (dx == 2) s.set(x, y, z, slab(Blocks.STONE_BRICK_SLAB, false));
                else s.set(x, y, z, Blocks.GLASS);
                if (dx == 1) s.set(x, y - 1, z, Blocks.GLASS);
                continue;
            }
            boolean steep = hall ? dx > 3 : Math.min(z - (Z0 - 1), Z1 + 1 - z) <= 2;
            if (h % 2 == 1) s.set(x, y, z, slab(Blocks.DEEPSLATE_TILE_SLAB, false));
            else if (steep) {
                Direction up = hall ? x < CX ? Direction.EAST : Direction.WEST : z < CZ ? Direction.SOUTH : Direction.NORTH;
                s.set(x, y, z, stairs(s.roll(x, y, z, 4102) < 0.14 ? ODD : TILE, up, false));
            } else s.set(x, y, z, Blocks.DEEPSLATE_TILES);
            // Where one roof drops to the next, no gap.
            int low = y;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int n = roof(Math.abs(x + d.getStepX() - CX), z + d.getStepZ());
                if (n > 0) low = Math.min(low, F + (n - 1) / 2);
            }
            for (int k = low + 1; k < y; k++) s.set(x, k, z, Blocks.DEEPSLATE_TILES);
            // From inside it is pale plaster with dark ribs.
            if (!inside) continue;
            boolean rib = dx <= HALL ? Math.floorMod(z - CZ, 4) == 0 : Math.floorMod(dx - 11, 4) == 0;
            s.set(x, y - 1, z, rib ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.SMOOTH_SANDSTONE);
        }
        // A crest of stone along the glass, and along each wing's ridge.
        for (int z = Z0 + 3; z < Z1; z += 3) s.set(CX, F + 20, z, Blocks.STONE_BRICK_WALL);
        for (int side : new int[] {-1, 1}) for (int dx = HALL + 2; dx < END; dx++) {
            int x = CX + side * dx, y = F + (wingRoof(dx, CZ) - 1) / 2;
            s.set(x, y, CZ, Blocks.STONE_BRICKS);
            s.set(x, y + 1, CZ, slab(Blocks.STONE_BRICK_SLAB, false));
        }
        for (int side : new int[] {-1, 1}) for (int end : new int[] {-1, 1}) dormer(CX + side * 15, CZ + end * 8, end < 0 ? Direction.NORTH : Direction.SOUTH);
    }

    /** A little window in the roof, between the two big ones. */
    private void dormer(int x, int z, Direction out) {
        int y = F + 12, back = -out.getStepZ();
        for (int i = -1; i <= 1; i++) {
            s.set(x + i, y, z, CREAM);
            s.set(x + i, y + 1, z, i == 0 ? Blocks.GLASS : Blocks.SMOOTH_SANDSTONE);
            for (int k = 1; k <= 2; k++) s.set(x + i, y + 1, z + back * k, Blocks.DEEPSLATE_TILES);
        }
        for (int i : new int[] {-1, 1}) {
            Direction up = i < 0 ? Direction.EAST : Direction.WEST;
            for (int k = 0; k <= 2; k++) s.set(x + i, y + 2, z + back * k, stairs(TILE, up, false));
        }
        for (int k = 0; k <= 2; k++) s.set(x, y + 2, z + back * k, Blocks.DEEPSLATE_TILES);
        for (int k = 0; k <= 2; k++) s.set(x, y + 3, z + back * k, slab(Blocks.STONE_BRICK_SLAB, false));
    }

    /** The wings end in walls that stand over their roofs. */
    private void endGables() {
        for (int side : new int[] {-1, 1}) {
            int x = CX + side * END;
            for (int z = Z0; z <= Z1; z++) {
                int y = F + (wingRoof(END, z) - 1) / 2;
                for (int k = WALL + 2; k <= y; k++) s.set(x, k, z, CREAM);
                s.set(x, y + 1, z, Math.abs(z - CZ) % 3 == 0 ? Mix.of(Blocks.CHISELED_SANDSTONE) : Mix.of(slab(Blocks.SMOOTH_SANDSTONE_SLAB, false)));
            }
            s.box(x, F + 11, CZ - 2, x, F + 11, CZ + 2, SLATE);
            s.box(x, F + 12, CZ - 1, x, F + 13, CZ + 1, Blocks.GLASS_PANE);
        }
    }

    // ---- The front -----------------------------------------------------------------------------

    private static int archTop(int dx, double r, int spring) {
        return spring + (int) Math.round(Math.sqrt(Math.max(0, r * r - dx * dx)));
    }

    /** Three round arches, one inside the other, and over them the gable with an egg for a window. */
    private void front() {
        int[] half = {4, 3, 2};
        double[] round = {4.6, 3.6, 2.7};
        int[] spring = {F + 6, F + 6, F + 5};
        for (int step = 0; step < 3; step++) {
            int z = Z0 - 2 + step;
            for (int x = CX - 4; x <= CX + 4; x++) {
                int dx = Math.abs(x - CX);
                int top = dx <= half[step] ? archTop(dx, round[step], spring[step]) : F;
                s.box(x, F - 2, z, x, F - 1, z, Town.FOOT);
                s.set(x, F, z, Town.PAVING);
                for (int y = F + 1; y <= F + 12; y++) {
                    if (y <= top) {
                        s.set(x, y, z, Sculpt.AIR);
                        continue;
                    }
                    course(x, y, z);
                    boolean ring = dx <= half[step] + 1 && y <= archTop(Math.min(dx, half[step]), round[step], spring[step]) + 1;
                    if (ring && y > F + 2) s.set(x, y, z, step == 1 ? SLATE : Blocks.CUT_SANDSTONE);
                }
            }
            // Jambs, a column to each of the outer arches.
            if (step < 2) for (int side : new int[] {-1, 1}) {
                int x = CX + side * half[step];
                s.box(x, F + 1, z, x, spring[step] - 1, z, Blocks.SANDSTONE_WALL);
                s.set(x, F + 1, z, Blocks.POLISHED_ANDESITE);
                s.set(x, spring[step], z, Blocks.CHISELED_SANDSTONE);
            }
            // The head of the outer arch is where moss sits.
            if (step == 0) s.set(CX, archTop(0, round[step], spring[step]) + 1, z, Blocks.MOSS_BLOCK);
        }
        // Dark oak round the door itself.
        for (int side : new int[] {-1, 1}) {
            s.box(CX + side * 3, F + 1, Z0, CX + side * 3, F + 5, Z0, Town.TRIM);
            s.set(CX + side * 2, F + 5, Z0, stairs(Blocks.DARK_OAK_STAIRS, side < 0 ? Direction.WEST : Direction.EAST, true));
        }
        s.box(CX - 2, F, Z0, CX + 2, F, Z0, Blocks.POLISHED_DEEPSLATE);
        for (int x = CX - 4; x <= CX + 4; x++) s.set(x, F + 13, Z0 - 2, slab(Blocks.SMOOTH_SANDSTONE_SLAB, false));
        // The gable.
        for (int x = CX - 4; x <= CX + 4; x++) {
            int dx = Math.abs(x - CX), top = F + (hallRoof(dx, Z0) - 1) / 2 + 1;
            for (int y = F + 13; y <= top; y++) s.set(x, y, Z0, y == F + 13 ? Mix.of(SLATE) : CREAM);
            s.set(x, top + 1, Z0, dx == 0 ? Mix.of(Blocks.CHISELED_SANDSTONE) : Mix.of(slab(Blocks.SMOOTH_SANDSTONE_SLAB, false)));
        }
        // The window in it is an egg, a yolk and all.
        int[] egg = {1, 2, 2, 1, 0};
        for (int k = 0; k < egg.length; k++) {
            int y = F + 14 + k;
            for (int x = CX - egg[k] - 1; x <= CX + egg[k] + 1; x++) s.set(x, y, Z0, SLATE);
            for (int x = CX - egg[k]; x <= CX + egg[k]; x++) s.set(x, y, Z0, Blocks.CALCITE);
        }
        for (int x = CX - 1; x <= CX + 1; x++) s.set(x, F + 13, Z0, SLATE);
        s.set(CX, F + 19, Z0, SLATE);
        s.set(CX, F + 15, Z0, Blocks.YELLOW_TERRACOTTA);
        // The forecourt.
        for (int x = CX - 10; x <= CX + 10; x++) for (int z = Z0 - 4; z <= Z0 - 3; z++) if (s.v.isFull(x, F, z)) s.set(x, F, z, Town.PAVING);
        s.wallSign(CX - 5, F + 3, Z0 - 3, Direction.NORTH, "killclaude.hub.museum.sign", 4);
    }

    private void tower(int side) {
        int x0 = CX + (side < 0 ? -HALL - 1 : HALL - 3), x1 = x0 + 4, mx = x0 + 2, z0 = Z0 - 2, z1 = Z0 + 2, mz = Z0;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean edge = x == x0 || x == x1 || z == z0 || z == z1, corner = (x == x0 || x == x1) && (z == z0 || z == z1);
            s.box(x, F - 2, z, x, F, z, Town.FOOT);
            for (int y = F + 1; y <= F + 15; y++) {
                if (!edge) {
                    s.set(x, y, z, CREAM);
                    continue;
                }
                course(x, y, z);
                if (corner && y > F + 2 && y != G && y != WALL - 1) s.set(x, y, z, Blocks.CUT_SANDSTONE);
                if (y == F + 11) s.set(x, y, z, SLATE);
            }
        }
        // A cornice halfway and under the cap.
        for (int y : new int[] {WALL, F + 15}) for (int x = x0 - 1; x <= x1 + 1; x++) for (int z = z0 - 1; z <= z1 + 1; z++) {
            boolean ex = x == x0 - 1 || x == x1 + 1, ez = z == z0 - 1 || z == z1 + 1;
            if (!ex && !ez || ex && ez && y == WALL || !s.v.isAir(x, y, z)) continue;
            Direction in = ex && !ez ? x < x0 ? Direction.EAST : Direction.WEST : z < z0 ? Direction.SOUTH : Direction.NORTH;
            s.set(x, y, z, stairs(Blocks.SMOOTH_SANDSTONE_STAIRS, in, true));
        }
        // Slit windows below, and an open belfry, on the three faces you see.
        int outer = side < 0 ? x0 : x1;
        for (int y = F + 4; y <= F + 8; y++) if (y != G) s.set(mx, y, z0, Blocks.GLASS_PANE);
        s.set(mx, F + 9, z0, Blocks.GREEN_TERRACOTTA);
        for (int y = F + 12; y <= F + 14; y++) {
            for (int i = -1; i <= 1; i++) {
                if (y == F + 14 && i != 0) continue;
                for (int[] c : new int[][] {{mx + i, z0, 0, 1}, {outer, mz + i, -side, 0}}) {
                    s.set(c[0], y, c[1], Sculpt.AIR);
                    s.set(c[0] + c[2], y, c[1] + c[3], Blocks.POLISHED_DEEPSLATE);
                }
            }
        }
        for (int i : new int[] {-1, 1}) {
            s.set(mx + i, F + 14, z0, stairs(Blocks.STONE_BRICK_STAIRS, i < 0 ? Direction.WEST : Direction.EAST, true));
            s.set(outer, F + 14, mz + i, stairs(Blocks.STONE_BRICK_STAIRS, i < 0 ? Direction.NORTH : Direction.SOUTH, true));
        }
        s.set(mx, F + 12, z0, Blocks.DARK_OAK_FENCE);
        // The cap: steep, a ring every two courses.
        int[] rings = {3, 2, 2, 1, 1};
        for (int k = 0; k < rings.length; k++) {
            int r = rings[k], y = F + 16 + k;
            for (int x = mx - r; x <= mx + r; x++) for (int z = mz - r; z <= mz + r; z++) {
                boolean ex = Math.abs(x - mx) == r, ez = Math.abs(z - mz) == r;
                if (!ex && !ez || k == 2 || k == 4) s.set(x, y, z, Blocks.DEEPSLATE_TILES);
                else s.set(x, y, z, stairs(TILE, ez ? z < mz ? Direction.SOUTH : Direction.NORTH : x < mx ? Direction.EAST : Direction.WEST, false));
            }
        }
        s.set(mx, F + 21, mz, Blocks.DEEPSLATE_TILE_WALL);
        s.set(mx, F + 22, mz, Blocks.LIGHTNING_ROD);
    }

    // ---- The back ------------------------------------------------------------------------------

    /** The hall's far end, seen from the harbour: a small door, a great window over it, and a gable. */
    private void back() {
        for (int x = CX - HALL; x <= CX + HALL; x++) {
            int dx = Math.abs(x - CX), top = F + (hallRoof(dx, Z1) - 1) / 2 + (dx <= HALL - 4 ? 1 : 0);
            for (int y = F + 1; y <= F + 12; y++) course(x, y, Z1);
            for (int y = F + 13; y <= top; y++) s.set(x, y, Z1, y == F + 13 ? Mix.of(SLATE) : CREAM);
            if (dx <= 5) s.set(x, top + 1, Z1, dx == 0 ? Mix.of(Blocks.CHISELED_SANDSTONE) : Mix.of(slab(Blocks.SMOOTH_SANDSTONE_SLAB, false)));
            if (dx > 4) continue;
            int head = archTop(dx, 4.6, F + 12);
            for (int y = F + 7; y <= head; y++) s.set(x, y, Z1, dx == 2 || y == F + 11 ? Mix.of(Blocks.STONE_BRICK_WALL) : Mix.of(Blocks.GLASS_PANE));
            s.set(x, F + 6, Z1 + 1, stairs(Blocks.SMOOTH_SANDSTONE_STAIRS, Direction.NORTH, true));
            s.set(x, head + 1, Z1, SLATE);
            if (s.roll(x, F + 7, Z1 + 1, 4103) < 0.35) s.set(x, F + 7, Z1 + 1, Blocks.MOSS_CARPET);
        }
        for (int side : new int[] {-1, 1}) for (int dx : new int[] {6, HALL}) {
            int x = CX + side * dx;
            for (int y = F + 1; y <= F + 12; y++) course(x, y, Z1 + 1);
            s.set(x, F + 13, Z1 + 1, Blocks.SANDSTONE_WALL);
        }
        // The door, under a little roof.
        s.clear(CX - 1, F + 1, Z1, CX + 1, F + 3, Z1);
        s.box(CX - 1, F, Z1, CX + 1, F, Z1, Blocks.POLISHED_DEEPSLATE);
        for (int side : new int[] {-1, 1}) {
            s.box(CX + side * 2, F + 1, Z1, CX + side * 2, F + 3, Z1, Town.TRIM);
            s.box(CX + side * 3, F + 1, Z1 + 2, CX + side * 3, F + 3, Z1 + 2, Blocks.DARK_OAK_FENCE);
            s.set(CX + side * 4, F + 1, Z1 + 1, Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true));
        }
        s.box(CX - 2, F + 4, Z1, CX + 2, F + 4, Z1, Town.TRIM.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        for (int x = CX - 3; x <= CX + 3; x++) {
            s.set(x, F + 4, Z1 + 1, slab(Blocks.DEEPSLATE_TILE_SLAB, true));
            s.set(x, F + 4, Z1 + 2, slab(Blocks.DEEPSLATE_TILE_SLAB, false));
        }
        s.set(CX, F + 3, Z1 + 1, Lodge.HANGING);
    }

    // ---- Stairs and galleries ------------------------------------------------------------------

    /** Up the middle to a landing over the south door, and from there to both sides. */
    private void stair() {
        for (int x = CX - 2; x <= CX + 2; x++) {
            for (int i = 0; i < 4; i++) {
                if (i > 0) s.box(x, F + 1, CZ + 2 + i, x, F + i, CZ + 2 + i, CREAM);
                s.set(x, F + 1 + i, CZ + 2 + i, stairs(Blocks.STONE_BRICK_STAIRS, Direction.SOUTH, false));
            }
            s.box(x, F + 4, CZ + 6, x, F + 4, Z1 - 1, Math.abs(x - CX) < 2 ? Blocks.POLISHED_ANDESITE : Blocks.SMOOTH_STONE);
        }
        for (int side : new int[] {-1, 1}) {
            Direction up = side < 0 ? Direction.WEST : Direction.EAST;
            for (int z = CZ + 6; z < Z1; z++) {
                s.set(CX + side * 3, G, z, stairs(Blocks.STONE_BRICK_STAIRS, up, false));
                s.box(CX + side * 4, G, z, CX + side * 5, G, z, Blocks.SMOOTH_STONE);
            }
            // The landing's corner beside the steps.
            s.set(CX + side * 3, F + 4, CZ + 6, Blocks.SMOOTH_STONE);
            s.set(CX + side * 3, G, CZ + 6, Blocks.IRON_BARS);
            // A cheek of stone each side of the flight, with a light on its foot.
            for (int i = 0; i < 4; i++) {
                s.box(CX + side * 3, F + 1, CZ + 2 + i, CX + side * 3, F + 1 + i, CZ + 2 + i, CREAM);
                s.set(CX + side * 3, F + 2 + i, CZ + 2 + i, slab(Blocks.SMOOTH_STONE_SLAB, false));
            }
            s.set(CX + side * 3, F + 2, CZ + 2, Blocks.LANTERN);
        }
    }

    /** Along both sides of the hall, on columns. */
    private void galleries() {
        for (int side : new int[] {-1, 1}) {
            Direction in = side < 0 ? Direction.EAST : Direction.WEST;
            for (int z = Z0 + 3; z < Z1; z++) {
                s.box(CX + side * 6, G, z, CX + side * 7, G, z, Blocks.SMOOTH_STONE);
                if (z < CZ + 6) s.set(CX + side * 6, G + 1, z, Blocks.IRON_BARS);
            }
            for (int dx = 4; dx <= 6; dx++) s.set(CX + side * dx, G + 1, CZ + 6, Blocks.IRON_BARS);
            s.set(CX + side * 6, G + 1, CZ + 6, Sculpt.AIR);
            for (int z : new int[] {CZ - 3, CZ + 3}) column(CX + side * 6, z, before && side > 0 && z < CZ);
        }
    }

    private void column(int x, int z, boolean upsideDown) {
        int foot = upsideDown ? G - 1 : F + 1, head = upsideDown ? F + 1 : G - 1;
        s.box(x, F + 1, z, x, G - 1, z, Blocks.QUARTZ_PILLAR);
        for (Direction d : Direction.Plane.HORIZONTAL) s.set(x + d.getStepX(), head, z + d.getStepZ(), stairs(Blocks.SMOOTH_QUARTZ_STAIRS, d.getOpposite(), !upsideDown));
        s.set(x, foot, z, Blocks.POLISHED_DEEPSLATE);
        s.set(x, head, z, Blocks.CHISELED_QUARTZ_BLOCK);
    }

    // ---- What stands inside --------------------------------------------------------------------

    /** The figure or the cloth on it is drawn by each player's own game ({@code world/hub/keepsakes/client}). */
    private void plinths() {
        for (Case c : CASES) s.set(c.feet().getX(), F + 1, c.feet().getZ(), Blocks.POLISHED_DEEPSLATE);
        // The screens down the middle of the wings, that the islands stand against: pale panels in a dark frame.
        for (int side : new int[] {-1, 1}) for (int z = CZ - 5; z <= CZ + 5; z++) {
            int x = CX + side * 13;
            boolean post = Math.abs(z - CZ) == 5 || z == CZ;
            for (int floor : new int[] {F, G}) {
                if (post) s.box(x, floor + 1, z, x, floor + 3, z, Town.TRIM);
                else {
                    s.set(x, floor + 1, z, Blocks.POLISHED_ANDESITE);
                    s.box(x, floor + 2, z, x, floor + 3, z, Blocks.SMOOTH_SANDSTONE);
                }
            }
            s.set(x, F + 4, z, Sculpt.AIR);
            s.set(x, G + 4, z, slab(Blocks.DARK_OAK_SLAB, false));
        }
    }

    /** By the door, and the curator behind it looks west at whoever comes in. */
    private void desk() {
        BlockState counter = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        for (int z = Z0 + 3; z <= Z0 + 4; z++) s.set(CX + 4, F + 1, z, counter);
        s.set(CX + 4, F + 2, Z0 + 4, Blocks.LANTERN);
        s.set(CX + 5, F + 1, Z0 + 4, facing(Blocks.BARREL, Direction.UP));
        s.set(CX + 7, F + 1, Z0 + 3, facing(Blocks.LECTERN, Direction.WEST));
    }

    private void bone(int dx, int y, int z, Direction.Axis axis) {
        s.set(CX + dx, y, z, Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis));
    }

    /** Nobody has told him how big they are. It stands side on to the door, so that all of it is seen at once: chest out, tail up. */
    private void chicken() {
        Direction.Axis x = Direction.Axis.X, y = Direction.Axis.Y, z = Direction.Axis.Z;
        int c = CZ - 2, f = F + 1;
        for (int dx = -5; dx <= 5; dx++) for (int pz = c - 2; pz <= c + 2; pz++) {
            boolean rim = Math.abs(dx) == 5 || Math.abs(pz - c) == 2;
            s.set(CX + dx, f, pz, rim ? Mix.of(slab(Blocks.POLISHED_DEEPSLATE_SLAB, false)) : Mix.of(Blocks.POLISHED_DEEPSLATE));
        }
        leg(-2, c - 1);
        leg(2, c + 1);
        if (before) leg(0, c);
        // The backbone, and the tail going up and fanning out.
        for (int dx = -2; dx <= 3; dx++) bone(dx, f + 8, c, x);
        bone(4, f + 8, c, x);
        bone(4, f + 9, c, y);
        bone(5, f + 10, c, y);
        bone(5, f + 11, c, y);
        bone(6, f + 11, c, x);
        bone(6, f + 12, c, y);
        s.set(CX + 5, f + 12, c, slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
        // Ribs, a hand apart, so that the light comes through between them.
        for (int dx : new int[] {-1, 1, 3}) for (int side : new int[] {-1, 1}) {
            for (int py = f + (dx == 3 ? 7 : 6); py <= f + 7; py++) bone(dx, py, c + side, y);
            s.set(CX + dx, f + (dx == 3 ? 6 : 5), c + side, slab(Blocks.SMOOTH_QUARTZ_SLAB, true));
        }
        // The breastbone, a deep keel in front.
        for (int dx = -2; dx <= 1; dx++) bone(dx, f + 4, c, x);
        bone(-3, f + 5, c, y);
        bone(-3, f + 6, c, y);
        // Wings, raised over the back, as of somebody who has won.
        for (int side : new int[] {-1, 1}) {
            int pz = c + side;
            bone(-1, f + 9, pz, y);
            bone(0, f + 10, pz, x);
            bone(1, f + 11, pz, x);
            bone(2, f + 11, pz, x);
            s.set(CX + 3, f + 11, pz, slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
        }
        // The neck in its curve, and the head held high.
        bone(-3, f + 8, c, y);
        bone(-4, f + 9, c, y);
        bone(-4, f + 10, c, y);
        int h = f + 11;
        for (int dx = -5; dx <= -3; dx++) for (int pz = c - 1; pz <= c + 1; pz++) for (int py = h; py <= h + 2; py++) {
            if (py == h + 2 && (dx == -5 || pz != c)) continue;
            s.set(CX + dx, py, pz, Blocks.BONE_BLOCK);
        }
        for (int side : new int[] {-1, 1}) s.set(CX - 4, h + 1, c + side, Blocks.BLACK_CONCRETE);
        s.set(CX - 6, h + 1, c, Blocks.YELLOW_TERRACOTTA);
        s.set(CX - 7, h + 1, c, slab(Blocks.SMOOTH_SANDSTONE_SLAB, false));
        s.set(CX - 6, h, c, slab(Blocks.SMOOTH_SANDSTONE_SLAB, true));
        s.set(CX - 5, h - 1, c, Blocks.RED_TERRACOTTA);
        // The comb.
        s.set(CX - 4, h + 3, c, Blocks.RED_TERRACOTTA);
        s.set(CX - 3, h + 3, c, Blocks.RED_TERRACOTTA);
        s.set(CX - 4, h + 4, c, slab(Blocks.RED_NETHER_BRICK_SLAB, false));
        s.set(CX - 5, h + 2, c, slab(Blocks.RED_NETHER_BRICK_SLAB, false));
        s.chat(CX - 4, F + 1, c - 3, "killclaude.hub.museum.chicken");
    }

    /** A bird's leg: the joint that looks like a knee points back. */
    private void leg(int dx, int z) {
        int f = F + 1;
        for (int toe : new int[] {-2, -1, 1}) s.set(CX + dx + toe, f + 1, z, slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
        bone(dx, f + 1, z, Direction.Axis.Y);
        bone(dx, f + 2, z, Direction.Axis.Y);
        bone(dx + 1, f + 3, z, Direction.Axis.Y);
        bone(dx + 1, f + 4, z, Direction.Axis.Y);
        bone(dx, f + 5, z, Direction.Axis.Y);
        bone(dx, f + 6, z, Direction.Axis.Y);
        bone(dx + 1, f + 7, z, Direction.Axis.Y);
    }

    private void lights() {
        for (int side : new int[] {-1, 1}) {
            // Under the upper floor.
            for (int dx : new int[] {10, 16}) for (int z : new int[] {CZ - 6, CZ, CZ + 6}) s.set(CX + side * dx, G - 1, z, Lodge.HANGING);
            for (int z : new int[] {CZ - 7, CZ + 7}) s.set(CX + side * 13, G - 1, z, Lodge.HANGING);
            // Upstairs, from the roof.
            for (int dx : new int[] {10, 16}) for (int z : new int[] {CZ - 4, CZ + 4}) chain(CX + side * dx, z, F + 9);
            for (int z : new int[] {CZ - 7, CZ + 7}) chain(CX + side * 13, z, F + 9);
            // Under the gallery, and down into the hall.
            for (int z : new int[] {CZ - 5, CZ, CZ + 6}) s.set(CX + side * 7, G - 1, z, Lodge.HANGING);
            for (int z : new int[] {CZ - 5, CZ + 3}) chain(CX + side * 4, z, F + 11);
        }
        // Under the landing, on the way to the back door.
        s.set(CX, F + 3, CZ + 6, Lodge.HANGING);
        chain(CX, CZ + 6, F + 11);
    }

    /** A lantern at {@code y}, on a chain up to whatever is over it. */
    private void chain(int x, int z, int y) {
        for (int k = y + 1; k <= F + 22 && s.v.isAir(x, k, z); k++) s.set(x, k, z, Blocks.CHAIN);
        s.set(x, y, z, Lodge.HANGING);
    }

    /** Benches and pots in the hall. */
    private void furnish() {
        for (int side : new int[] {-1, 1}) {
            Direction back = side < 0 ? Direction.WEST : Direction.EAST;
            for (int z = CZ + 5; z <= CZ + 7; z++) s.set(CX + side * 7, F + 1, z, stairs(Blocks.SPRUCE_STAIRS, back, false));
            s.set(CX + side * 7, F + 1, Z1 - 1, Blocks.POTTED_FERN);
            s.set(CX + side * 7, F + 1, CZ + 4, Blocks.POTTED_AZALEA);
        }
    }

    private void garden() {
        for (int side : new int[] {-1, 1}) {
            Lodge.bench(s, CX + side * 14, F + 1, Z0 - 2, Direction.NORTH);
            Town.lamp(s, CX + side * 11, F + 1, Z0 - 2, side < 0 ? Direction.EAST : Direction.WEST);
            Town.lamp(s, CX + side * 5, F + 1, Z1 + 3, side < 0 ? Direction.EAST : Direction.WEST);
            BlockState shrub = Blocks.AZALEA_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
            for (int dx : new int[] {10, 18}) s.set(CX + side * dx, F + 1, Z0 - 2, shrub);
            for (int dx = 9; dx <= 18; dx++) {
                if (dx == 11 || dx == 15) continue;
                if (s.roll(CX + side * dx, F, Z1 + 2, 4104) < 0.5) s.set(CX + side * dx, F + 1, Z1 + 2, Blocks.FLOWERING_AZALEA);
            }
        }
        // The way to the harbor road: paving, and steps where the land drops.
        for (int x = CX - 2; x <= CX + 2; x++) for (int z = Z1 + 1; z <= Z1 + 3; z++) s.set(x, F, z, Town.PAVING);
        for (int x = CX - 1; x <= CX + 1; x++) for (int z = Z1 + 4; z <= Z1 + 11; z++) {
            int y = s.top(x, z, F, F - 6), up = s.top(x, z - 1, F, F - 6);
            if (y != Integer.MIN_VALUE && up == y + 1) s.set(x, y + 1, z, stairs(Blocks.STONE_BRICK_STAIRS, Direction.NORTH, false));
        }
        // Lawn over the rest of the flat ground.
        for (int x = CX - 20; x <= CX + 20; x++) for (int z = CZ - 11; z <= CZ + 12; z++) {
            BlockState there = s.v.at(x, F, z);
            if (!(Wilds.soil(there) || there.is(Blocks.ROOTED_DIRT)) || !s.v.isAir(x, F + 1, z)) continue;
            s.set(x, F, z, Blocks.GRASS_BLOCK);
            double k = s.roll(x, F, z, 4105);
            if (k < 0.04) Lodge.flower(s, x, F + 1, z);
            else if (k < 0.18) s.set(x, F + 1, z, Blocks.SHORT_GRASS);
        }
    }
}
