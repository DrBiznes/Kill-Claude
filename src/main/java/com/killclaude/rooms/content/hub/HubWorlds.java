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
import net.minecraft.world.phys.Vec3;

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
    private static final int LOW = G - 6, EAVE = F + 6;
    /** How far out the room reaches, the wall, and the shaft. */
    private static final double ROOM = 10.5, WALL = 11.5, SHAFT = 4.5;
    /** The middle of the rings: on the line of the mail tube, which passes here ({@code Homestead.TUBES}). */
    private static final double RING_X = CX + 0.5, RING_Y = 137.2, RING_Z = CZ + 0.5, RING = 8;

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

    /** Outside the west door, looking in. The height is the ground's. */
    public static final Vec3 BEFORE_THEM = new Vec3(CX - 11.5, F, CZ + 0.5);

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
        Lodge.path(s, PLOT.approach().getX() - 3, CZ + 0.5, CX - 12, CZ + 0.5, G, 2.3);
        Lodge.lawn(s, PLOT);
        s.chat(CX - 13, F, CZ + 4, "killclaude.hub.sign.worlds");
        site.camera("shop_front", CX - 25, F + 4, CZ + 9, CX, F + 7, CZ).camera("shop_in", CX - 9.3, F + 2.6, CZ + 0.5, CX + 9, F, CZ + 0.5)
                .camera("shop_north", CX + 2, F + 2.4, CZ + 6.5, CX - 2, F + 1.5, CZ - 9).camera("shop_south", CX + 2, F + 2.4, CZ - 5.5, CX - 2, F + 1.5, CZ + 9)
                .camera("shop_roof", CX - 24, F + 24, CZ + 24, CX, F + 9, CZ).camera("shop_rings", CX - 7, F + 13, CZ + 30, CX + 0.5, F + 13, CZ)
                .camera("shop_square", CX + 27, F + 3, CZ + 6, CX, F + 9, CZ).camera("shop_down", CX - 6.5, F + 3.4, CZ - 2.5, CX + 5, LOW, CZ + 2)
                .camera("shop_tube", RING_X, RING_Y, CZ + 19, RING_X, RING_Y - 0.6, CZ).camera("shop_dig", CX - 4.5, LOW + 3.4, CZ + 5, CX - 7.5, LOW + 1.6, CZ - 0.5).camera("shop_below", CX + 2.5, LOW + 3.6, CZ + 6, CX - 5, LOW + 1.5, CZ - 3);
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

    private static final Mix WALLING = Mix.patches(Blocks.TUFF_BRICKS, 7, Blocks.POLISHED_TUFF, 1);

    private static void walls(Sculpt s) {
        columns(WALL, (x, z, d) -> {
            if (d <= ROOM) return;
            s.box(x, F, z, x, F + 1, z, Lodge.FOOT);
            s.box(x, F + 2, z, x, EAVE - 1, z, WALLING);
            s.set(x, EAVE, z, Blocks.DARK_OAK_PLANKS);
        });
        // The cornice stands out over the wall.
        columns(12.5, (x, z, d) -> {
            if (d > WALL) s.set(x, EAVE, z, slab(Blocks.POLISHED_ANDESITE_SLAB, true));
        });
        // Eight piers, a bay between each two.
        for (int sx : new int[] {-1, 1}) {
            for (int sz : new int[] {-1, 1}) {
                for (int[] p : new int[][] {{11, 5}, {5, 11}}) {
                    int x = CX + sx * p[0], z = CZ + sz * p[1];
                    s.box(x, G, z, x, F + 1, z, Lodge.FOOT);
                    s.box(x, F + 2, z, x, EAVE, z, Mix.of(Blocks.DEEPSLATE_BRICKS));
                    s.set(x, F + 2, z, Blocks.POLISHED_DEEPSLATE);
                    s.set(x, EAVE + 1, z, slab(Blocks.DEEPSLATE_BRICK_SLAB, false));
                }
                window(s, sx, sz);
            }
        }
        // High and small over the tables on the north and south sides.
        for (int sz : new int[] {-1, 1}) {
            for (int dx = -2; dx <= 2; dx++) {
                if (dx == 0) continue;
                s.set(CX + dx, EAVE - 1, CZ + sz * 11, Blocks.GLASS_PANE);
                s.set(CX + dx, EAVE - 2, CZ + sz * 12, slab(Blocks.DARK_OAK_SLAB, true));
            }
            s.box(CX, F + 2, CZ + sz * 11, CX, EAVE - 1, CZ + sz * 11, Town.TRIM);
        }
        door(s, -1);
        door(s, 1);
    }

    /** A tall window in the middle of a slanting side, with a dark frame and a sill. */
    private static void window(Sculpt s, int sx, int sz) {
        int[][] panes = {{9, 7}, {8, 7}, {8, 8}, {7, 8}, {7, 9}};
        for (int i = 0; i < panes.length; i++) {
            int x = CX + sx * panes[i][0], z = CZ + sz * panes[i][1];
            if (i == 0 || i == panes.length - 1) s.box(x, F + 2, z, x, EAVE - 1, z, Town.TRIM);
            else {
                s.box(x, F + 2, z, x, EAVE - 2, z, Mix.of(Blocks.GLASS_PANE));
                s.set(x, EAVE - 1, z, Blocks.DARK_OAK_PLANKS);
            }
        }
        for (int[] p : new int[][] {{9, 8}, {8, 9}}) s.set(CX + sx * p[0], F + 1, CZ + sz * p[1], slab(Blocks.DARK_OAK_SLAB, true));
    }

    /** West and east: three wide, a dark frame and a small hood with a lantern on each side. */
    private static void door(Sculpt s, int side) {
        int x = CX + side * 11, out = x + side;
        Direction in = side < 0 ? Direction.EAST : Direction.WEST;
        for (int dz = -2; dz <= 2; dz++) {
            int z = CZ + dz;
            if (Math.abs(dz) == 2) {
                s.box(x, F, z, x, F + 2, z, Town.TRIM);
                s.box(out, F, z, out, F + 2, z, Mix.of(Blocks.DARK_OAK_FENCE));
                s.set(out, F, z, Blocks.STONE_BRICK_WALL);
            } else {
                s.clear(x, F, z, x, F + 2, z);
                // Inwards too, past what the curve leaves in the way.
                s.clear(x - side, F, z, x - side, F + 2, z);
                s.set(x, G, z, Town.TRIM_BOARDS);
            }
            s.set(x, F + 3, z, Town.TRIM.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
            s.set(out, F + 3, z, stairs(Blocks.DEEPSLATE_TILE_STAIRS, in, false));
            s.set(x, F + 4, z, Math.abs(dz) < 2 ? Blocks.GLASS_PANE.defaultBlockState() : Town.TRIM);
            if (Math.abs(dz) < 2) s.set(x, F + 5, z, dz == 0 ? Blocks.GLASS_PANE.defaultBlockState() : Town.TRIM);
        }
        for (int dz = -2; dz <= 2; dz++) {
            s.set(out, G, CZ + dz, Town.PAVING);
            s.set(x + side * 2, G, CZ + dz, Town.PAVING);
        }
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

    /** The height of the dome's surface over a column, in half blocks. The eave's where there is none. */
    private static double crown(int x, int z) {
        double d = far(x, z);
        if (d > WALL) return EAVE + 1;
        return Math.floor((EAVE + 1 + 5.9 * Math.sqrt(1 - d * d / (11.8 * 11.8))) * 2 + 0.5) / 2;
    }

    /** The telescope's slit, to the east. */
    private static boolean slit(int x, int z) {
        return x - CX >= 4 && Math.abs(z - CZ) <= 1;
    }

    private static void dome(Sculpt s) {
        columns(WALL, (x, z, d) -> {
            double h = crown(x, z);
            int top = (int) Math.ceil(h) - 1;
            boolean half = h != Math.floor(h);
            if (slit(x, z)) return;
            int low = top;
            for (Direction dir : Direction.Plane.HORIZONTAL) low = Math.min(low, (int) Math.ceil(crown(x + dir.getStepX(), z + dir.getStepZ())) - 1);
            // Eight ribs, over the piers.
            double turn = Math.atan2(z - CZ, x - CX) / (Math.PI / 4) - 0.5;
            boolean rib = Math.abs(turn - Math.rint(turn)) * Math.PI / 4 * d < 0.6 && d > 4;
            if (d <= 3.2) {
                s.set(x, F + 12, z, x == CX || z == CZ ? Blocks.DARK_OAK_PLANKS : Blocks.GLASS);
                return;
            }
            Block full = rib ? Blocks.DARK_PRISMARINE : Blocks.DEEPSLATE_TILES, cut = rib ? Blocks.DARK_PRISMARINE_SLAB : Blocks.DEEPSLATE_TILE_SLAB;
            for (int y = Math.max(EAVE + 1, Math.min(top - 1, low)); y <= top; y++) {
                boolean lining = y < top && y < low;
                if (y == top && half) s.set(x, y, z, slab(cut, false));
                else s.set(x, y, z, lining ? rib ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS : d <= 4.3 ? Blocks.POLISHED_DEEPSLATE : full);
            }
        });
        // The slit's two edges.
        for (int x = CX + 4; x <= CX + 11; x++) {
            for (int z : new int[] {CZ - 2, CZ + 2}) {
                if (far(x, z) > WALL) continue;
                int top = (int) Math.ceil(crown(x, z)) - 1;
                s.box(x, top - 1, z, x, top, z, Mix.of(Blocks.POLISHED_DEEPSLATE));
            }
        }
        for (int[] p : new int[][] {{6, 3}, {3, 6}}) {
            for (int sx : new int[] {-1, 1}) {
                for (int sz : new int[] {-1, 1}) {
                    int x = CX + sx * p[0], z = CZ + sz * p[1], y = EAVE + 1;
                    while (y < F + 13 && s.v.isAir(x, y, z)) y++;
                    Lodge.hang(s, x, y - 1, z, y - 1 - (F + 4));
                }
            }
        }
    }

    /** On its beam over the east door, looking out through the slit. */
    private static void telescope(Sculpt s) {
        for (int x = CX + 6; x <= CX + 10; x++) s.set(x, EAVE, CZ, Town.TRIM.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        s.set(CX + 7, EAVE + 1, CZ, Blocks.POLISHED_BLACKSTONE_WALL);
        int[][] tube = {{5, 1}, {6, 1}, {6, 2}, {7, 2}, {8, 2}, {8, 3}, {9, 3}, {10, 3}, {10, 4}, {11, 4}, {11, 5}};
        for (int i = 0; i < tube.length; i++) {
            s.set(CX + tube[i][0], EAVE + tube[i][1], CZ, i == 4 || i == tube.length - 3 ? Blocks.GOLD_BLOCK : Blocks.POLISHED_BLACKSTONE);
        }
        s.set(CX + 12, EAVE + 5, CZ, Blocks.TINTED_GLASS);
    }

    // ---- The rings -----------------------------------------------------------------------------

    /**
     * Three meridians of one sphere round the tube, joined at the top and run down into the dome: one faces along the tube, the
     * other two are turned to either side of it. A claw from the rim holds each foot of those two.
     */
    private static void rings(Sculpt s, boolean before) {
        ring(s, 0, Mix.of(Blocks.GOLD_BLOCK), 0, 0);
        ring(s, 50, Mix.of(Blocks.RAW_GOLD_BLOCK), before ? 30 : 0, before ? 58 : 0);
        ring(s, -50, Mix.of(Blocks.RAW_GOLD_BLOCK), 0, 0);
        // The horizon band, on either side of the tube only.
        for (int side : new int[] {0, 180}) {
            BlockPos last = null;
            for (int i = -200; i <= 200; i++) {
                double t = Math.toRadians(side + i / 4.0);
                BlockPos p = BlockPos.containing(RING_X + RING * Math.cos(t), RING_Y, RING_Z + RING * Math.sin(t));
                if (last != null && p.getX() != last.getX() && p.getZ() != last.getZ()) put(s, p.getX(), p.getY(), last.getZ(), Blocks.POLISHED_BLACKSTONE_SLAB);
                put(s, p.getX(), p.getY(), p.getZ(), Blocks.POLISHED_BLACKSTONE_SLAB);
                last = p;
            }
        }
        int top = (int) Math.floor(RING_Y + RING);
        s.set(CX, top, CZ, Blocks.CHISELED_POLISHED_BLACKSTONE);
        s.set(CX, top + 1, CZ, Blocks.GOLD_BLOCK);
        s.set(CX, top + 2, CZ, Blocks.POLISHED_BLACKSTONE_WALL);
        for (int turn : new int[] {50, -50, 130, -130}) {
            double x = Math.cos(Math.toRadians(turn)), z = Math.sin(Math.toRadians(turn));
            double foot = crown((int) Math.floor(RING_X + x * 10), (int) Math.floor(RING_Z + z * 10));
            Vec3 rim = new Vec3(RING_X + x * 10, foot - 0.5, RING_Z + z * 10), knee = new Vec3(RING_X + x * 9.6, 133.5, RING_Z + z * 9.6);
            line(s, rim, knee, Blocks.POLISHED_BLACKSTONE);
            line(s, knee, new Vec3(RING_X + x * 7.4, 135.2, RING_Z + z * 7.4), Blocks.POLISHED_BLACKSTONE);
        }
    }

    /** A line of blocks that touch by their faces, only where there is air. */
    private static void line(Sculpt s, Vec3 from, Vec3 to, Block block) {
        BlockPos last = BlockPos.containing(from);
        for (int i = 0; i <= 80; i++) {
            BlockPos p = BlockPos.containing(from.lerp(to, i / 80.0));
            if (p.getY() != last.getY() && (p.getX() != last.getX() || p.getZ() != last.getZ())) put(s, last.getX(), p.getY(), last.getZ(), block);
            if (p.getX() != last.getX() && p.getZ() != last.getZ()) put(s, p.getX(), p.getY(), last.getZ(), block);
            put(s, p.getX(), p.getY(), p.getZ(), block);
            last = p;
        }
    }

    private static void put(Sculpt s, int x, int y, int z, Block block) {
        if (s.v.isAir(x, y, z)) s.set(x, y, z, block);
    }

    /**
     * A ring that faces along the tube, turned by {@code turn} degrees about the upright line. From {@code from} to {@code to}
     * degrees, counted from the east over the top, it is missing.
     */
    private static void ring(Sculpt s, double turn, Mix gold, int from, int to) {
        double b = Math.toRadians(turn);
        BlockPos last = null;
        for (int i = 0; i <= 1440; i++) {
            double t = Math.toRadians(i / 4.0), x = RING * Math.cos(t);
            BlockPos p = BlockPos.containing(RING_X + x * Math.cos(b), RING_Y + RING * Math.sin(t), RING_Z + x * Math.sin(b));
            if (p.equals(last)) continue;
            last = p;
            if (i / 4 >= from && i / 4 < to || p.getY() < Math.floor(crown(p.getX(), p.getZ()))) continue;
            if (!s.v.isAir(p.getX(), p.getY(), p.getZ()) && !s.v.at(p.getX(), p.getY(), p.getZ()).is(Blocks.DEEPSLATE_TILE_SLAB)) continue;
            // A dark joint where the band crosses.
            if (p.getY() == (int) Math.floor(RING_Y)) s.set(p.getX(), p.getY(), p.getZ(), Blocks.CHISELED_POLISHED_BLACKSTONE);
            else s.set(p.getX(), p.getY(), p.getZ(), gold);
        }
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
