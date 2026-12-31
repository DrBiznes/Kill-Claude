package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.world.miniature.MiniWorld;
import com.killclaude.world.miniature.WorldTableBlock;
import com.killclaude.world.miniature.WorldTables;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The workshop (docs/HUB.md §2f, §4a): Claude's drawing office for the worlds, a round observatory. Under a low dome, three gold
 * rings stand round the mail tube, which runs through them. Inside, worktables stand against flat bays round the wall, on two
 * floors with a shaft between them, and he has not finished digging. On the wall behind a table hangs the wool of that world's
 * branches, which each player's own game draws ({@code world/miniature/client}).
 *
 * <p>A place is a table for whoever has that world, and a cluttered bench for everybody else, so nobody can count the worlds.
 * In the wrong version one of the rings has a piece missing.
 */
public final class HubWorlds {
    private HubWorlds() {}

    private static final Plot PLOT = Homestead.plot("world_workshop");
    private static final int G = PLOT.y(), F = G + 1, CX = PLOT.x(), CZ = PLOT.z();
    /** The lower floor's block, and the course of the cornice the dome sits on. */
    private static final int LOW = G - 6, EAVE = F + 5;
    /** How far out the room reaches, the wall, and the shaft. */
    private static final double ROOM = 10.5, WALL = 11.5, SHAFT = 4.5;
    /** The middle of the rings: on the line of the mail tube, which passes here ({@code Homestead.TUBES}). */
    private static final double RING_X = CX + 0.5, RING_Y = 137.2, RING_Z = CZ + 0.5, RING = 8;
    /** The course of the deck at the dome's top, and how far out the skylight in it reaches. */
    private static final int DECK = EAVE + 4;
    private static final double SKYLIGHT = 3.5;
    /** The radius of each course of the dome, from the eave to the deck: a quarter of an ellipse. */
    private static final double[] COURSES = {11.5, 11.1, 9.8, 7.2};

    /**
     * A place for a worktable.
     *
     * @param table the block the table stands on the floor with. The wall is two blocks behind it
     * @param faces the way its front looks, into the room
     */
    public record Place(BlockPos table, Direction faces) {}

    /**
     * The ground floor first, from the two that face the way in, then the floor below. {@link MiniWorld#place} says which world
     * has which; one without a world is a bench until a world needs it.
     */
    public static final List<Place> PLACES = places();

    /** Out before the west porch, looking in. The height is the ground's. */
    public static final Vec3 BEFORE_THEM = new Vec3(CX - 13.5, F, CZ + 0.5);

    private static List<Place> places() {
        List<Place> out = new ArrayList<>();
        for (int y : new int[] {F, LOW + 1}) {
            out.add(place(7, y, -4, Direction.WEST));
            out.add(place(7, y, 4, Direction.WEST));
            if (y < G) out.add(place(7, y, 0, Direction.WEST));
            out.add(place(2, y, -8, Direction.SOUTH));
            out.add(place(2, y, 8, Direction.NORTH));
            out.add(place(-2, y, -8, Direction.SOUTH));
            out.add(place(-2, y, 8, Direction.NORTH));
            out.add(place(-7, y, -4, Direction.EAST));
            out.add(place(-7, y, 4, Direction.EAST));
        }
        return List.copyOf(out);
    }

    private static Place place(int dx, int y, int dz, Direction faces) {
        return new Place(new BlockPos(CX + dx, y, CZ + dz), faces);
    }

    /** The place of a world's table. */
    public static Place of(int world) {
        return PLACES.get(MiniWorld.ALL.get(world).place());
    }

    /** The block a world's table stands on the floor with. */
    public static BlockPos at(int world) {
        return of(world).table();
    }

    static void build(Site site, boolean before) {
        Sculpt s = site.sculpt;
        shell(s);
        walls(s);
        floors(s);
        stair(s);
        bays(s);
        dome(s);
        lamps(s);
        telescope(s);
        rings(s, before);
        furnish(s);
        dig(s);
        for (int i = 0; i < PLACES.size(); i++) {
            Place place = PLACES.get(i);
            int world = -1;
            for (int w = 0; w < MiniWorld.ALL.size(); w++) if (MiniWorld.ALL.get(w).place() == i) world = w;
            // A number past the last world: a bench for everybody.
            s.set(place.table().getX(), place.table().getY(), place.table().getZ(), WorldTables.BLOCK.get().defaultBlockState()
                    .setValue(WorldTableBlock.WORLD, world < 0 ? WorldTableBlock.NO_WORLD : world).setValue(WorldTableBlock.FACING, place.faces()));
        }
        Lodge.path(s, PLOT.approach().getX() - 3, CZ + 0.5, CX - 13, CZ + 0.5, G, 2.3);
        Lodge.lawn(s, PLOT);
        s.chat(CX - 13, F, CZ + 5, "killclaude.hub.sign.worlds");
        site.camera("shop_front", CX - 25, F + 4, CZ + 9, CX, F + 7, CZ).camera("shop_in", CX - 9.3, F + 2.6, CZ + 0.5, CX + 9, F, CZ + 0.5)
                .camera("shop_north", CX + 2, F + 2.4, CZ + 6.5, CX - 2, F + 1.5, CZ - 9).camera("shop_south", CX + 2, F + 2.4, CZ - 5.5, CX - 2, F + 1.5, CZ + 9)
                .camera("shop_roof", CX - 24, F + 24, CZ + 24, CX, F + 9, CZ).camera("shop_rings", CX - 7, F + 13, CZ + 30, CX + 0.5, F + 13, CZ)
                .camera("shop_square", CX + 27, F + 3, CZ + 6, CX, F + 9, CZ).camera("shop_down", CX - 6.5, F + 3.4, CZ - 2.5, CX + 5, LOW, CZ + 2)
                .camera("shop_tube", RING_X, RING_Y, CZ + 19, RING_X, RING_Y - 0.6, CZ).camera("shop_light", CX + 24, F + 9, CZ + 27, CX, F + 9, CZ).camera("shop_far", CX - 40, F + 9, CZ + 10, CX, F + 10, CZ)
                .camera("shop_door", CX - 20, F + 1.7, CZ + 4, CX - 10, F + 4, CZ).camera("shop_dig", CX - 4.5, LOW + 3.4, CZ + 5, CX - 7.5, LOW + 1.6, CZ - 0.5).camera("shop_below", CX + 2.5, LOW + 3.6, CZ + 6, CX - 5, LOW + 1.5, CZ - 3);
    }

    // ---- The drum ------------------------------------------------------------------------------

    private static double far(int x, int z) {
        return Math.hypot(x - CX, z - CZ);
    }

    private interface Column {
        void at(int x, int z, double d);
    }

    private static void columns(double r, Column column) {
        int n = (int) Math.ceil(r);
        for (int x = CX - n; x <= CX + n; x++) for (int z = CZ - n; z <= CZ + n; z++) if (far(x, z) <= r) column.at(x, z, far(x, z));
    }

    /** Dug out of the earth: a bed for the water to run off, the floor below, its wall, and air up to the dome. */
    private static void shell(Sculpt s) {
        columns(WALL, (x, z, d) -> {
            s.box(x, LOW - 2, z, x, LOW - 1, z, d > ROOM ? Lodge.FOOT : Mix.patches(Blocks.GRAVEL, 2, Blocks.STONE, 1));
            s.set(x, LOW, z, d > ROOM ? Lodge.FOOT : Lodge.BRICK);
            if (d > ROOM) s.box(x, LOW + 1, z, x, G, z, Mix.patches(Blocks.DEEPSLATE_BRICKS, 3, Blocks.TUFF_BRICKS, 2, Blocks.STONE_BRICKS, 1));
            else s.clear(x, LOW + 1, z, x, G, z);
        });
        columns(12.5, (x, z, d) -> s.clear(x, F, z, x, F + 14, z));
        // The drain.
        s.set(CX + 3, LOW - 1, CZ, Blocks.WATER);
        s.set(CX + 3, LOW, CZ, Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HALF, Half.TOP));
    }

    /** The field of the wall. Foot, piers and cornice are stone brick. */
    private static final Mix WALLING = Mix.of(Blocks.TUFF_BRICKS);

    private static void walls(Sculpt s) {
        columns(WALL, (x, z, d) -> {
            if (d <= ROOM) return;
            s.box(x, F, z, x, F, z, Mix.of(Blocks.STONE_BRICKS));
            s.box(x, F + 1, z, x, EAVE - 1, z, WALLING);
            s.set(x, EAVE, z, Blocks.STONE_BRICKS);
        });
        // The cornice stands out over the wall.
        columns(12.5, (x, z, d) -> {
            if (d > WALL) s.set(x, EAVE, z, slab(Blocks.STONE_BRICK_SLAB, true));
        });
        // Eight piers, and between each two a window or a door.
        for (int sx : new int[] {-1, 1}) {
            for (int sz : new int[] {-1, 1}) {
                for (int[] p : new int[][] {{11, 5}, {5, 11}}) {
                    int x = CX + sx * p[0], z = CZ + sz * p[1];
                    s.box(x, G, z, x, EAVE, z, Mix.of(Blocks.STONE_BRICKS));
                    s.set(x, EAVE + 1, z, slab(Blocks.STONE_BRICK_SLAB, false));
                }
                window(s, new int[][] {{9, 7}, {8, 7}, {8, 8}, {7, 8}, {7, 9}}, new int[][] {{9, 8}, {8, 9}}, sx, sz);
            }
            window(s, new int[][] {{-2, 11}, {-1, 11}, {0, 11}, {1, 11}, {2, 11}}, new int[][] {{-1, 12}, {0, 12}, {1, 12}}, 1, sx);
        }
        door(s, -1);
        door(s, 1);
    }

    /** Three panes wide and three high between two dark jambs, with a lintel and a sill. All of them alike. */
    private static void window(Sculpt s, int[][] panes, int[][] sill, int sx, int sz) {
        for (int i = 0; i < panes.length; i++) {
            int x = CX + sx * panes[i][0], z = CZ + sz * panes[i][1];
            if (i == 0 || i == panes.length - 1) s.box(x, F + 1, z, x, EAVE - 1, z, Town.TRIM);
            else {
                s.box(x, F + 2, z, x, EAVE - 1, z, Mix.of(Blocks.GLASS_PANE));
                s.set(x, EAVE, z, Blocks.DARK_OAK_PLANKS);
            }
        }
        for (int[] p : sill) s.set(CX + sx * p[0], F + 1, CZ + sz * p[1], slab(Blocks.STONE_BRICK_SLAB, true));
    }

    /**
     * West and east: a porch of two arches, the outer one wider than the door behind it, a lantern in each of its corners, and
     * on top the sign of the trade, a small gold ring.
     */
    private static void door(Sculpt s, int side) {
        int x = CX + side * 11, out = x + side;
        for (int dz = -3; dz <= 3; dz++) {
            int z = CZ + dz, far = Math.abs(dz);
            Direction outwards = dz < 0 ? Direction.NORTH : Direction.SOUTH;
            if (far <= 1) {
                for (int at : new int[] {x - side, x, out}) s.clear(at, F, z, at, F + 2, z);
                s.set(x, G, z, Town.TRIM_BOARDS);
                if (far == 0) s.clear(x, F + 3, z, x, F + 3, z);
                else s.set(x, F + 3, z, stairs(Blocks.DARK_OAK_STAIRS, outwards, true));
                s.clear(out, F + 3, z, out, F + 3, z);
            } else if (far == 2) {
                s.box(x, F, z, x, F + 3, z, Mix.of(Town.TRIM));
                s.clear(out, F, z, out, F + 2, z);
                s.set(out, F + 2, z, Lodge.HANGING);
                s.set(out, F + 3, z, stairs(Blocks.STONE_BRICK_STAIRS, outwards, true));
            } else s.box(out, F, z, out, F + 3, z, Mix.of(Blocks.STONE_BRICKS));
            if (far < 3) s.set(x, F + 4, z, Blocks.STONE_BRICKS);
            s.set(out, F + 4, z, far == 3 ? stairs(Blocks.DEEPSLATE_TILE_STAIRS, outwards.getOpposite(), false) : Blocks.DEEPSLATE_TILES.defaultBlockState());
        }
        for (int dz = -2; dz <= 2; dz++) {
            s.set(out, G, CZ + dz, Town.PAVING);
            s.set(out + side, G, CZ + dz, Town.PAVING);
        }
        for (int[] p : new int[][] {{5, 0}, {6, -1}, {6, 1}, {7, 0}}) s.set(out, F + p[0], CZ + p[1], Blocks.GOLD_BLOCK);
    }

    // ---- Floors and the shaft ------------------------------------------------------------------

    private static boolean open(int x, int z) {
        return far(x, z) <= SHAFT;
    }

    private static boolean stairHead(int x, int z) {
        return x == CX - 5 && Math.abs(z - CZ) <= 1;
    }

    private static void floors(Sculpt s) {
        columns(ROOM, (x, z, d) -> {
            if (!open(x, z)) s.set(x, G, z, d > 8.5 ? Mix.of(Blocks.DARK_OAK_PLANKS) : d <= 5.5 ? Mix.of(Blocks.POLISHED_ANDESITE) : Mix.of(Blocks.SPRUCE_PLANKS));
            // Below: stone, with a ring of boards where one stands at the tables.
            if (d > 5.5 && d <= 8.5) s.set(x, LOW, z, Blocks.SPRUCE_PLANKS);
            if (d > SHAFT && d <= SHAFT + 1) s.set(x, LOW, z, Blocks.POLISHED_ANDESITE);
        });
        columns(SHAFT + 1.5, (x, z, d) -> {
            if (open(x, z) || stairHead(x, z)) return;
            boolean edge = false;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) edge |= open(x + dx, z + dz);
            if (!edge) return;
            s.set(x, F, z, Blocks.DARK_OAK_FENCE);
            if (Math.abs(x - CX) == 4 && Math.abs(z - CZ) == 3 || Math.abs(x - CX) == 5 && Math.abs(z - CZ) == 2) s.set(x, F + 1, z, Blocks.LANTERN);
        });
        // Posts and lanterns under the ground floor.
        columns(ROOM, (x, z, d) -> {
            int ax = Math.abs(x - CX), az = Math.abs(z - CZ);
            if (ax == 5 && az == 6 || ax == 6 && az == 2 || ax == 0 && az == 6) s.set(x, G - 1, z, Lodge.HANGING);
            if (ax == 7 && az == 7 || ax == 5 && az == 8) s.box(x, LOW + 1, z, x, G - 1, z, Town.TRIM);
        });
    }

    /** Three wide, down from the west door's side. */
    private static void stair(Sculpt s) {
        for (int i = 0; i < 6; i++) {
            int x = CX - 4 + i, y = G - i;
            for (int z = CZ - 1; z <= CZ + 1; z++) {
                // Plans are kept under it.
                for (int under = LOW + 1; under < y; under++) {
                    if (z != CZ && s.roll(x, under, z, 1702) < 0.6) s.set(x, under, z, Sculpt.facing(Blocks.BARREL, z < CZ ? Direction.NORTH : Direction.SOUTH));
                    else s.set(x, under, z, Lodge.BOARDS);
                }
                s.set(x, y, z, stairs(Blocks.DARK_OAK_STAIRS, Direction.WEST, false));
                s.clear(x, y + 1, z, x, Math.max(y + 1, G), z);
            }
        }
    }

    // ---- The bays ------------------------------------------------------------------------------

    /** The flat wall two blocks behind every table, three wide, in a dark frame. What the curve leaves behind it is filled. */
    private static void bays(Sculpt s) {
        for (Place place : PLACES) {
            BlockPos t = place.table();
            Direction back = place.faces().getOpposite(), along = place.faces().getClockWise();
            int top = t.getY() > G ? t.getY() + 4 : G - 1;
            for (int i = -2; i <= 2; i++) {
                for (int deep = 2; deep <= 4; deep++) {
                    int x = t.getX() + back.getStepX() * deep + along.getStepX() * i, z = t.getZ() + back.getStepZ() * deep + along.getStepZ() * i;
                    if (far(x, z) > ROOM) continue;
                    if (Math.abs(i) == 2) s.box(x, t.getY(), z, x, top, z, deep == 2 ? Mix.of(Town.TRIM) : WALLING);
                    else if (deep == 2) {
                        s.box(x, t.getY(), z, x, top, z, Lodge.BOARDS);
                        if (t.getY() > G) s.set(x, top + 1, z, slab(Blocks.DARK_OAK_SLAB, false));
                    } else s.box(x, t.getY(), z, x, top, z, WALLING);
                }
            }
        }
    }

    // ---- The dome ------------------------------------------------------------------------------

    /** Courses of deepslate tile, stepped with stairs and slabs, on eight straight ribs, and a flat deck on top. */
    private static void dome(Sculpt s) {
        for (int k = 0; k < COURSES.length; k++) {
            int y = EAVE + 1 + k;
            double r = COURSES[k], above = k + 1 < COURSES.length ? COURSES[k + 1] : 0;
            columns(r, (x, z, d) -> {
                int dx = x - CX, dz = z - CZ;
                boolean rib = dx == 0 || dz == 0 || Math.abs(dx) == Math.abs(dz);
                if (y == DECK) {
                    if (d <= SKYLIGHT) s.set(x, y, z, dx == 0 || dz == 0 ? Blocks.DARK_OAK_PLANKS : Blocks.GLASS);
                    else s.set(x, y, z, d > r - 1.2 ? Blocks.STONE_BRICKS : Blocks.POLISHED_DEEPSLATE);
                    return;
                }
                if (d <= above - 1.3) return;
                Block full = rib ? Blocks.DARK_PRISMARINE : Blocks.DEEPSLATE_TILES;
                Block step = rib ? Blocks.DARK_PRISMARINE_STAIRS : Blocks.DEEPSLATE_TILE_STAIRS;
                Block cap = rib ? Blocks.DARK_PRISMARINE_SLAB : Blocks.DEEPSLATE_TILE_SLAB;
                BlockState rim = rim(step, dx, dz, r);
                if (d <= above) s.set(x, y, z, full.defaultBlockState());
                else {
                    s.set(x, y, z, rim == null ? full.defaultBlockState() : rim);
                    // Where a step is wide, half a step more against the course above.
                    if (rim == null && d <= above + 1.2) s.set(x, y + 1, z, slab(cap, false));
                }
            });
        }
        ceiling(s);
    }

    /** From inside the dome is boarded: what is covered above is planks, and what is not has a board hung under it. */
    private static void ceiling(Sculpt s) {
        columns(ROOM, (x, z, d) -> {
            if (d <= SKYLIGHT) return;
            int y = EAVE + 1;
            while (y <= DECK && s.v.isAir(x, y, z)) y++;
            if (y > DECK) return;
            int dx = x - CX, dz = z - CZ;
            boolean rib = dx == 0 || dz == 0 || Math.abs(dx) == Math.abs(dz);
            if (s.v.isFull(x, y, z) && s.v.isFull(x, y + 1, z)) s.set(x, y, z, rib ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS);
            else if (y > EAVE + 1) s.set(x, y - 1, z, slab(rib ? Blocks.DARK_OAK_SLAB : Blocks.SPRUCE_SLAB, true));
        });
    }

    /** The stair for a block on the edge of its course, its low side out, or null for one that is not on the edge. */
    private static @Nullable BlockState rim(Block stair, int dx, int dz, double r) {
        Direction first = null, second = null;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (Math.hypot(dx + dir.getStepX(), dz + dir.getStepZ()) <= r) continue;
            if (first == null) first = dir;
            else second = dir;
        }
        if (first == null) return null;
        BlockState state = stairs(stair, first.getOpposite(), false);
        if (second == null) return state;
        return state.setValue(BlockStateProperties.STAIRS_SHAPE, second.getOpposite() == first.getOpposite().getCounterClockWise() ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT);
    }

    /** Eight ways round the dome's inside, a lantern on a chain. */
    private static void lamps(Sculpt s) {
        for (int[] p : new int[][] {{6, 3}, {3, 6}}) {
            for (int sx : new int[] {-1, 1}) {
                for (int sz : new int[] {-1, 1}) {
                    int x = CX + sx * p[0], z = CZ + sz * p[1], y = EAVE + 1;
                    while (y < DECK && s.v.isAir(x, y, z)) y++;
                    Lodge.hang(s, x, y - 1, z, y - 1 - (F + 4));
                }
            }
        }
    }

    /** On its beam over the east door, its end out through the dome. */
    private static void telescope(Sculpt s) {
        for (int x = CX + 6; x <= CX + 10; x++) s.set(x, EAVE, CZ, Town.TRIM.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        int[][] tube = {{5, 1}, {6, 1}, {6, 2}, {7, 2}, {8, 2}, {8, 3}, {9, 3}, {9, 4}, {10, 4}, {10, 5}, {11, 5}, {11, 6}};
        for (int i = 0; i < tube.length; i++) {
            s.set(CX + tube[i][0], EAVE + tube[i][1], CZ, i == tube.length - 3 ? Blocks.GOLD_BLOCK : Blocks.POLISHED_BLACKSTONE);
        }
        s.set(CX + 12, EAVE + 6, CZ, Blocks.TINTED_GLASS);
    }

    // ---- The rings -----------------------------------------------------------------------------

    /**
     * One armillary sphere round the tube: three great rings about one middle, each in a plane of its own, and four arms that
     * rise from the deck to cradle them.
     */
    private static void rings(Sculpt s, boolean before) {
        // Each is told by the way it faces: across the tube, turned from it, and tipped as well. None leans further from the tube.
        ring(s, new Vec3(0, 0, 1), 0, 0);
        ring(s, new Vec3(1, 0, 1), before ? 62 : 0, before ? 86 : 0);
        ring(s, new Vec3(-0.45, 0.52, 0.72), 0, 0);
        int top = (int) Math.floor(RING_Y + RING);
        clear(s, new BlockPos(CX, top + 1, CZ), Blocks.GOLD_BLOCK.defaultBlockState());
        clear(s, new BlockPos(CX, top + 2, CZ), Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState());
        for (int turn : new int[] {45, 135, 225, 315}) {
            double x = Math.cos(Math.toRadians(turn)), z = Math.sin(Math.toRadians(turn));
            List<Vec3> arm = new ArrayList<>();
            // A quarter round, a block outside the rings.
            for (double y = DECK + 1.5; y <= 134.6; y += 0.1) {
                double r = Math.sqrt(81 - (RING_Y - y) * (RING_Y - y));
                arm.add(new Vec3(RING_X + x * r, y, RING_Z + z * r));
            }
            List<BlockPos> run = curve(arm);
            for (int i = 0; i < run.size(); i++) clear(s, run.get(i), (i == run.size() - 1 ? Blocks.GOLD_BLOCK : Blocks.POLISHED_BLACKSTONE).defaultBlockState());
            // Its foot on the deck.
            BlockPos foot = run.getFirst();
            s.set(foot.getX(), DECK + 1, foot.getZ(), Blocks.CHISELED_POLISHED_BLACKSTONE);
        }
    }

    /**
     * A ring about the middle of the sphere, seen face on from {@code facing}. From {@code from} to {@code to} degrees of the
     * way round it, counted from level over the top, it is missing. What would be under the deck is not there.
     */
    private static void ring(Sculpt s, Vec3 facing, int from, int to) {
        Vec3 n = facing.normalize(), u = new Vec3(0, 1, 0).cross(n).normalize(), v = n.cross(u);
        List<Vec3> way = new ArrayList<>();
        for (int i = 0; i <= 2880; i++) {
            double t = Math.toRadians(i / 8.0);
            way.add(new Vec3(RING_X, RING_Y, RING_Z).add(u.scale(RING * Math.cos(t))).add(v.scale(RING * Math.sin(t))));
        }
        for (BlockPos p : curve(way)) {
            Vec3 out = Vec3.atCenterOf(p).subtract(RING_X, RING_Y, RING_Z);
            double round = (Math.toDegrees(Math.atan2(out.dot(v), out.dot(u))) + 360) % 360;
            if (p.getY() <= DECK || round >= from && round < to) continue;
            // A dark joint every eighth of the way.
            boolean joint = Math.abs((round + 22.5) % 45 - 22.5) < 2.5;
            clear(s, p, (joint ? Blocks.POLISHED_BLACKSTONE : Blocks.GOLD_BLOCK).defaultBlockState());
        }
    }

    /** The blocks along a way, one thick: where two touch by an edge anyway, the corner between them is left out. */
    private static List<BlockPos> curve(List<Vec3> way) {
        List<BlockPos> run = new ArrayList<>();
        for (Vec3 at : way) {
            BlockPos p = BlockPos.containing(at);
            if (!run.isEmpty() && run.getLast().equals(p)) continue;
            if (run.size() > 1 && run.get(run.size() - 2).distSqr(p) <= 2) run.removeLast();
            run.add(p);
        }
        return run;
    }

    /** A block of the sphere, which has to leave the mail tube four blocks round its line. */
    private static void clear(Sculpt s, BlockPos p, BlockState state) {
        Vec3 a = Homestead.TUBES.getFirst().get(1), b = Homestead.TUBES.getFirst().get(2);
        double line = a.y + (b.y - a.y) * (p.getZ() + 0.5 - a.z - 0.5) / (b.z - a.z);
        double dx = Math.max(0, Math.max(p.getX() - RING_X, RING_X - p.getX() - 1)), dy = Math.max(0, Math.max(p.getY() - line, line - p.getY() - 1));
        if (Math.hypot(dx, dy) < 4) throw new IllegalStateException("A ring of the workshop is in the mail's way at " + p.toShortString());
        if (s.v.isAir(p.getX(), p.getY(), p.getZ())) s.set(p.getX(), p.getY(), p.getZ(), state);
    }

    // ---- What is in it -------------------------------------------------------------------------

    /** The four slanting sides, under their windows: what a drawing office has in its corners. */
    private static void furnish(Sculpt s) {
        BlockState up = Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP);
        // A globe in the north-east, on a stand.
        int gx = CX + 6, gz = CZ - 7;
        s.set(gx, F, gz, Blocks.DARK_OAK_FENCE);
        s.set(gx, F + 1, gz, Blocks.LAPIS_BLOCK);
        s.set(gx, F + 2, gz, Blocks.MOSS_CARPET);
        s.set(gx - 1, F, gz - 1, Blocks.BOOKSHELF);
        s.set(gx - 1, F + 1, gz - 1, Blocks.LANTERN);
        // The map table in the south-east, with plans rolled up beside it.
        s.set(CX + 5, F, CZ + 7, Blocks.CARTOGRAPHY_TABLE);
        s.set(CX + 6, F, CZ + 7, Blocks.CARTOGRAPHY_TABLE);
        s.set(CX + 5, F, CZ + 8, up);
        s.set(CX + 6, F, CZ + 8, Blocks.STRIPPED_BIRCH_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        s.set(CX + 6, F + 1, CZ + 8, Blocks.LANTERN);
        // Shelves and the lectern in the north-west.
        s.box(CX - 6, F, CZ - 8, CX - 5, F + 1, CZ - 8, Blocks.BOOKSHELF);
        s.set(CX - 5, F + 2, CZ - 8, Blocks.LANTERN);
        s.set(CX - 6, F, CZ - 7, Sculpt.facing(Blocks.LECTERN, Direction.EAST));
        // And a workbench in the south-west.
        s.set(CX - 5, F, CZ + 8, Blocks.CRAFTING_TABLE);
        s.set(CX - 6, F, CZ + 8, Blocks.SMITHING_TABLE);
        s.set(CX - 6, F, CZ + 7, up);
        s.set(CX - 6, F + 1, CZ + 7, Blocks.LANTERN);
        s.set(CX - 5, F + 1, CZ + 8, Blocks.FLOWER_POT);
        // Below: rolled plans and spare timber in the corners.
        int y = LOW + 1;
        Lodge.clutter(s, CX + 6, y, CZ - 7, Direction.SOUTH);
        Lodge.clutter(s, CX - 6, y, CZ + 7, Direction.NORTH);
        for (int dx = 5; dx <= 6; dx++) s.set(CX + dx, y, CZ + 7, Blocks.STRIPPED_BIRCH_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        s.set(CX - 5, y, CZ - 8, Blocks.CARTOGRAPHY_TABLE);
        s.set(CX - 6, y, CZ - 7, up);
        s.set(CX - 6, y + 1, CZ - 7, Blocks.LANTERN);
    }

    /** Further down: a shut hatch with a hoist over it and a chain round it. */
    private static void dig(Sculpt s) {
        int y = LOW + 1, cx = CX - 7;
        for (int x = cx - 1; x <= cx + 1; x++) {
            for (int z = CZ - 1; z <= CZ + 1; z++) {
                s.set(x, LOW, z, Blocks.COARSE_DIRT);
                // The frame of it, and what has come out so far.
                if (x == cx && z == CZ) s.set(x, y, z, Blocks.IRON_TRAPDOOR.defaultBlockState());
                if (x != cx || z != CZ) s.set(x, y, z, Blocks.DARK_OAK_TRAPDOOR.defaultBlockState());
            }
        }
        BlockState post = Blocks.SPRUCE_FENCE.defaultBlockState();
        for (int z : new int[] {CZ - 2, CZ + 2}) {
            s.box(cx, y, z, cx, y + 3, z, post);
            s.set(cx + 2, y, z, post);
            s.set(cx + 1, y, z, Blocks.CHAIN.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        }
        for (int z = CZ - 1; z <= CZ + 1; z++) {
            s.set(cx, y + 3, z, Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
            s.set(cx + 2, y, z, Blocks.CHAIN.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        }
        s.set(cx, y + 2, CZ, Blocks.CHAIN);
        s.set(cx, y + 1, CZ, Lodge.HANGING);
        s.set(cx - 2, y, CZ - 1, Blocks.COBBLED_DEEPSLATE);
        s.set(cx - 1, y, CZ - 3, Blocks.GRAVEL);
        s.set(cx, y, CZ - 3, Blocks.COARSE_DIRT);
        s.set(cx - 1, y + 1, CZ - 3, slab(Blocks.COBBLED_DEEPSLATE_SLAB, false));
        s.set(cx - 2, y, CZ, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        s.set(cx - 2, y + 1, CZ, Blocks.LANTERN);
    }
}
