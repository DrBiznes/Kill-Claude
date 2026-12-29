package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;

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
 * The storage hall (docs/HUB.md §2, docs/UNLOCKS.md): one big room with barrels up its walls. The items that hang in front of them are
 * drawn by each player's own game (meta/unlock/client/Collection), because everybody has unlocked something else. The walls here say
 * where they hang.
 *
 * <p>In the wrong version one barrel of the top row has its lid to the wall.
 */
public final class HubStorage {
    private HubStorage() {}

    private static final Plot PLOT = Homestead.plot("storage");
    /** The block you walk on, and the room's middle. */
    private static final int F = PLOT.y(), CX = PLOT.x(), CZ = PLOT.z();
    private static final int X0 = CX - 8, X1 = CX + 8, Z0 = CZ - 6, Z1 = CZ + 6, EAVE = F + 6;
    /** Rows of barrels, from the floor. */
    private static final int ROWS = 3;
    /** How big a thing on a wall may be, in blocks: the first one that has room for all of them. */
    private static final double[] CELLS = {1, 2 / 3.0, 0.5};

    public static final Vec3 MIDDLE = new Vec3(CX + 0.5, F + 1, CZ + 0.5);
    /** Just inside the door, looking in. */
    /** Where the storekeeper keeps the ledger. His screen shuts when you walk off from here. */
    public static final Vec3 DESK = new Vec3(CX + 5.5, F + 1, CZ + 4.5);
    public static final Vec3 ARRIVE = new Vec3(CX + 0.5, F + 1, CZ + 4.5);
    public static final float ARRIVE_YAW = 180;
    /** Over the way in, outside. */
    public static final Vec3 NAME = new Vec3(CX + 0.5, F + 4.4, Z1 + 3.6);

    /** A wall that things hang on. Its middle is on the front of the lowest barrel, {@code wide} is in blocks. */
    public enum Wall {
        WEST(new Vec3(X0 + 2, F + 1.5, CZ + 0.5), Direction.EAST, 9),
        NORTH(new Vec3(CX + 0.5, F + 1.5, Z0 + 2), Direction.SOUTH, 13),
        EAST(new Vec3(X1 - 1, F + 1.5, CZ + 0.5), Direction.WEST, 9);

        public final Vec3 middle;
        public final Direction faces;
        public final int wide;

        Wall(Vec3 middle, Direction faces, int wide) {
            this.middle = middle;
            this.faces = faces;
            this.wide = wide;
        }

        /** How many things it has room for, at their smallest. */
        public int room() {
            return room(CELLS[CELLS.length - 1]);
        }

        private int room(double cell) {
            return across(cell) * down(cell);
        }

        private int across(double cell) {
            return (int) Math.floor((wide - 1) / cell + 1e-6) + 1;
        }

        private static int down(double cell) {
            return (int) Math.floor((ROWS - 1) / cell + 1e-6) + 1;
        }

        /** How much of a barrel's front each of {@code n} things gets: all of it, and less once there are more things than barrels. */
        public double cell(int n) {
            for (double cell : CELLS) if (n <= room(cell)) return cell;
            throw new IllegalArgumentException(n + " things on the " + this + " wall, which has room for " + room());
        }

        /** Where {@code n} things hang, from the top left: with a barrel between two as long as there is room, and eye level first. */
        public List<Vec3> slots(int n) {
            double cell = cell(n);
            if (cell < 1) return small(n, cell);
            int step = n <= ROWS * ((wide + 1) / 2) ? 2 : 1, most = (wide - 1) / step + 1, rows = Math.max(1, (n + most - 1) / most);
            int each = (n + rows - 1) / rows, top = rows == 1 ? 1 : ROWS - 1;
            Direction right = faces.getCounterClockWise();
            List<Vec3> out = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                int row = i / each, inRow = Math.min(each, n - row * each);
                // On whole blocks, or it hangs between two barrels.
                double along = (i % each) * step - Math.floor((inRow - 1) * step / 2.0);
                out.add(middle.add(right.getStepX() * along, top - row, right.getStepZ() * along));
            }
            return out;
        }

        /** Rows as full as they go, from the top, each in the middle of the wall. */
        private List<Vec3> small(int n, double cell) {
            int each = across(cell);
            Direction right = faces.getCounterClockWise();
            List<Vec3> out = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                int row = i / each, inRow = Math.min(each, n - row * each);
                double along = (i % each - (inRow - 1) / 2.0) * cell;
                out.add(middle.add(right.getStepX() * along, ROWS - 1 - row * cell, right.getStepZ() * along));
            }
            return out;
        }
    }

    static void build(Site site, boolean before) {
        Sculpt s = site.sculpt;
        List<Lodge.Wing> wings = List.of(
                Lodge.wing(X0, Z0, X1, Z1, EAVE, true),
                new Lodge.Wing(CX - 3, Z1, CX + 3, Z1 + 2, F + 5, false, true, -5));
        Mix floor = (x, y, z, seed, depth) -> (Math.floorMod(x - CX, 4) == 2 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.SPRUCE_PLANKS).defaultBlockState();
        Lodge.house(s, F, wings, Lodge.FILL, floor, Lodge.SPRUCE);
        Lodge.doorway(s, CX, F, Z1, Direction.SOUTH, 1, 3);
        shelves(s, before);
        gables(s);
        room(s);
        outside(s);
        Lodge.path(s, CX + 0.5, Z1 + 3, CX + 0.5, PLOT.approach().getZ() + 3, F, 2.2);
        // The way in stays trodden.
        Lodge.lawn(s, PLOT, (x, z) -> z > Z1 && Math.abs(x - CX) <= 2);
        // Behind the counter, looking at whoever comes in.
        site.labels.put("storekeeper", Site.mid(CX + 5, F + 1, CZ + 4));
        site.camera("storage_front", CX + 0.5, F + 2.7, CZ + 17, CX + 0.5, F + 3.4, CZ + 5).camera("storage_out", CX + 12, F + 6, CZ + 21, CX, F + 4, CZ + 2).camera("storage_back", CX - 17, F + 11, CZ - 17, CX, F + 4, CZ)
                .camera("storage_in", CX + 0.5, F + 2.7, CZ + 5, CX + 0.5, F + 2.6, CZ - 5).camera("storage_west", CX + 0.5, F + 2.9, CZ + 1.5, CX - 7, F + 2.4, CZ - 0.5)
                .camera("storage_east", CX - 4, F + 2.9, CZ + 1.5, CX + 7, F + 2.6, CZ + 1);
    }

    private static BlockState barrel(Direction lid) {
        return Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, lid);
    }

    private static void shelves(Sculpt s, boolean before) {
        for (int y = F + 1; y <= F + ROWS; y++) {
            for (int x = X0 + 1; x < X1; x++) {
                // Nobody needs a window behind a shelf.
                s.set(x, y, Z0, y == F + 1 ? Lodge.FOOT : s.v.at(x, y, Z0).is(Blocks.GLASS_PANE) ? Lodge.FILL : Mix.of(s.v.at(x, y, Z0)));
                s.set(x, y, Z0 + 1, barrel(Direction.SOUTH));
            }
            for (int z = Z0 + 2; z <= CZ + 4; z++) {
                for (int x : new int[] {X0, X1}) if (s.v.at(x, y, z).is(Blocks.GLASS_PANE)) s.set(x, y, z, Lodge.FILL);
                s.set(X0 + 1, y, z, barrel(Direction.EAST));
                s.set(X1 - 1, y, z, barrel(Direction.WEST));
            }
        }
        if (before) s.set(X1 - 1, F + ROWS, CZ + 3, barrel(Direction.EAST));
        // On top: a board, and what didn't fit.
        int top = F + ROWS + 1;
        for (int x = X0 + 1; x < X1; x++) s.set(x, top, Z0 + 1, slab(Blocks.SPRUCE_SLAB, false));
        for (int z = Z0 + 2; z <= CZ + 4; z++) for (int x : new int[] {X0 + 1, X1 - 1}) s.set(x, top, z, slab(Blocks.SPRUCE_SLAB, false));
        for (int x : new int[] {X0 + 1, X1 - 1}) s.set(x, top, Z0 + 1, Blocks.BARREL);
        s.set(X0 + 1, top + 1, Z0 + 1, Blocks.LANTERN);
        s.set(X1 - 1, top + 1, Z0 + 1, Blocks.LANTERN);
        s.set(X0 + 1, top, CZ + 4, Blocks.HAY_BLOCK);
        s.set(X1 - 1, top, CZ + 4, Blocks.CRAFTING_TABLE);
    }

    /** Glass under the roof at both ends, so that it is a bright room although its walls are full. */
    private static void gables(Sculpt s) {
        for (int x : new int[] {X0, X1}) {
            for (int y = EAVE + 1; y <= EAVE + 4; y++) {
                for (int z = CZ - 3; z <= CZ + 3; z++) {
                    if (Math.abs(z - CZ) > EAVE + 5 - y) continue;
                    s.set(x, y, z, z == CZ ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.GLASS_PANE);
                }
            }
        }
    }

    private static void room(Sculpt s) {
        for (int x : new int[] {CX - 4, CX + 4}) {
            for (int z = Z0 + 1; z < Z1; z++) s.set(x, EAVE, z, Lodge.POST.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
            for (int z : new int[] {CZ - 2, CZ + 2}) Lodge.hang(s, x, EAVE - 1, z, 0);
        }
        for (int x = CX - 5; x <= CX + 5; x++) for (int z = CZ - 3; z <= CZ + 2; z++) {
            boolean edge = Math.abs(x - CX) == 5 || z == CZ - 3 || z == CZ + 2;
            s.set(x, F + 1, z, edge ? Blocks.BROWN_CARPET : Blocks.ORANGE_CARPET);
        }
        // Low, or it stands before the wall that counts.
        for (int x : new int[] {CX - 1, CX}) {
            BlockState chest = facing(Blocks.CHEST, Direction.SOUTH).setValue(BlockStateProperties.CHEST_TYPE, x == CX ? ChestType.LEFT : ChestType.RIGHT);
            s.set(x, F + 1, CZ, chest);
        }
        s.set(CX + 1, F + 1, CZ, barrel(Direction.UP));
        // The storekeeper's counter and list.
        for (int z = CZ + 3; z <= CZ + 4; z++) s.set(CX + 3, F + 1, z, slab(Blocks.SPRUCE_SLAB, true));
        s.set(CX + 3, F + 2, CZ + 3, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        s.set(CX + 3, F + 1, CZ + 5, facing(Blocks.LECTERN, Direction.WEST));
        Lodge.clutter(s, CX - 4, F + 1, Z1 - 1, Direction.NORTH);
    }

    private static void outside(Sculpt s) {
        for (int x : new int[] {CX - 2, CX + 2}) s.set(x, F + 4, Z1 + 1, Lodge.HANGING);
        Lodge.clutter(s, CX - 5, F + 1, Z1 + 2, Direction.SOUTH);
        s.set(CX + 5, F + 1, Z1 + 2, barrel(Direction.UP));
        s.set(CX + 6, F + 1, Z1 + 2, facing(Blocks.CHEST, Direction.SOUTH));
    }
}
