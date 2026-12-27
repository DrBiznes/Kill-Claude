package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Sonnet 3.7's shed in the Old Town (docs/HUB.md §6), and the fourteen rooms he added to it. You walk through them in the order he
 * thought of them, up and up, each with a sign that says what it is for. The fifteenth is a frame and half a floor.
 */
public final class HubShed {
    private HubShed() {}

    /** From one room's middle to the next. They share their walls and their ceilings. */
    private static final int PITCH = 4;

    /** @param i east, {@code j} south, {@code k} up, counted in rooms */
    private record Room(int i, int j, int k, Block wall) {}

    /** The shed first. Each has a door to the next, or a ladder where it lies above. */
    private static final List<Room> ROOMS = List.of(
            new Room(1, 0, 0, Blocks.OAK_PLANKS),
            new Room(0, 0, 0, Blocks.COBBLESTONE),
            new Room(0, 1, 0, Blocks.OAK_PLANKS),
            new Room(1, 1, 0, Blocks.DIRT),
            new Room(1, 1, 1, Blocks.COBBLESTONE),
            new Room(0, 1, 1, Blocks.DIRT),
            new Room(-1, 1, 1, Blocks.OAK_PLANKS),
            new Room(-1, 0, 1, Blocks.COBBLESTONE),
            new Room(0, 0, 1, Blocks.OAK_PLANKS),
            new Room(0, -1, 1, Blocks.DIRT),
            new Room(0, -1, 2, Blocks.OAK_PLANKS),
            new Room(0, 0, 2, Blocks.COBBLESTONE),
            new Room(-1, 0, 2, Blocks.DIRT),
            new Room(-1, 0, 3, Blocks.OAK_PLANKS),
            new Room(0, 0, 3, Blocks.COBBLESTONE));
    private static final Room NEXT = new Room(1, 0, 3, Blocks.OAK_PLANKS);

    private static final Plot PLOT = Homestead.plot("sonnet_37");
    private static final int CX = PLOT.x(), CZ = PLOT.z(), G = PLOT.y();
    private static final BlockState LOG = Blocks.OAK_LOG.defaultBlockState();

    /** Where somebody stands in each room, the shed first and the unfinished one last, for the test that walks them. */
    public static List<BlockPos> feet() {
        List<BlockPos> out = new ArrayList<>();
        for (Room r : ROOMS) out.add(new BlockPos(x(r), y(r) + 1, z(r)));
        out.add(new BlockPos(x(NEXT) - 1, y(NEXT) + 1, z(NEXT)));
        return out;
    }

    private static int x(Room r) {
        return CX + r.i * PITCH;
    }

    private static int y(Room r) {
        return G + r.k * PITCH;
    }

    private static int z(Room r) {
        return CZ + r.j * PITCH;
    }

    private static boolean taken(int i, int j, int k) {
        return ROOMS.stream().anyMatch(r -> r.i == i && r.j == j && r.k == k);
    }

    static void build(Site site) {
        Sculpt s = site.sculpt;
        for (Room r : ROOMS) shell(s, r);
        for (Room r : ROOMS) s.clear(x(r) - 1, y(r) + 1, z(r) - 1, x(r) + 1, y(r) + 3, z(r) + 1);
        for (Room r : ROOMS) windows(s, r);
        stilts(s);
        shed(s);
        for (int n = 1; n < ROOMS.size(); n++) join(s, ROOMS.get(n - 1), ROOMS.get(n));
        for (int n = 1; n < ROOMS.size(); n++) furnish(s, n, ROOMS.get(n));
        roofs(s);
        next(s);
        site.labels.put("sonnet_37", Site.mid(CX + 8, G + 1, CZ + 2));
        site.arrival("shed", CX + 9.5, G + 1, CZ + 0.5, 90);
        Lodge.lawn(s, PLOT);
        site.camera("old_sonnet_37", CX + 15, G + 6, CZ + 9, CX, G + 8, CZ).camera("old_sonnet_37_back", CX - 9, G + 9, CZ - 12, CX, G + 9, CZ).camera("old_sonnet_37_in", CX + 5.8, G + 2.7, CZ + 1.6, CX, G + 1.6, CZ)
                .camera("old_sonnet_37_top", CX - 0.6, G + 14.7, CZ + 0.5, CX + 6, G + 13.4, CZ + 0.5);
    }

    private static void shell(Sculpt s, Room r) {
        int x = x(r), y = y(r), z = z(r);
        s.box(x - 2, y, z - 2, x + 2, y + PITCH, z + 2, r.wall);
        s.box(x - 1, y, z - 1, x + 1, y, z + 1, Blocks.OAK_PLANKS);
        if (r.wall == Blocks.COBBLESTONE) return;
        for (int dx : new int[] {-2, 2}) for (int dz : new int[] {-2, 2}) s.box(x + dx, y, z + dz, x + dx, y + PITCH, z + dz, LOG);
    }

    /** One to each side. Whether it looks out or into another room was not part of the request. */
    private static void windows(Sculpt s, Room r) {
        for (Direction d : Direction.Plane.HORIZONTAL) s.set(x(r) + d.getStepX() * 2, y(r) + 2, z(r) + d.getStepZ() * 2, Blocks.GLASS_PANE);
    }

    /** The rooms that found nothing under them stand on legs. */
    private static void stilts(Sculpt s) {
        for (Room r : ROOMS) {
            if (r.k == 0 || taken(r.i, r.j, r.k - 1)) continue;
            for (int dx : new int[] {-2, 2}) for (int dz : new int[] {-2, 2}) {
                for (int y = y(r) - 1; y > G && s.v.isOpen(x(r) + dx, y, z(r) + dz); y--) s.set(x(r) + dx, y, z(r) + dz, LOG);
            }
        }
        // What was left over.
        s.box(CX - 5, G + 1, CZ - 1, CX - 4, G + 1, CZ + 1, Blocks.OAK_PLANKS);
        s.box(CX - 5, G + 2, CZ, CX - 5, G + 2, CZ + 1, Blocks.OAK_PLANKS);
        s.box(CX - 1, G + 1, CZ - 5, CX, G + 1, CZ - 4, Blocks.COBBLESTONE);
    }

    /** What was asked for. */
    private static void shed(Sculpt s) {
        Room r = ROOMS.getFirst();
        int x = x(r), y = G, z = CZ;
        s.clear(x - 1, y + PITCH, z - 1, x + 2, y + PITCH, z + 1);
        for (int i = 0; i < 2; i++) {
            for (int dx = -1; dx <= 3; dx++) {
                s.set(x + dx, y + PITCH + i, z - 2 + i, stairs(Blocks.OAK_STAIRS, Direction.SOUTH, false));
                s.set(x + dx, y + PITCH + i, z + 2 - i, stairs(Blocks.OAK_STAIRS, Direction.NORTH, false));
            }
            s.box(x + 2, y + PITCH + i, z - 1 + i, x + 2, y + PITCH + i, z + 1 - i, Blocks.OAK_PLANKS);
        }
        s.box(x - 1, y + PITCH + 2, z, x + 3, y + PITCH + 2, z, slab(Blocks.OAK_SLAB, false));
        s.box(x - 1, y + PITCH + 1, z, x + 1, y + PITCH + 1, z, Blocks.OAK_PLANKS);
        HubOldTown.door(s, x + 2, y + 1, z, Direction.EAST, true);
        for (int dz : new int[] {-1, 1}) s.set(x + 2, y + 2, z + dz, Blocks.OAK_PLANKS);
        s.set(x - 1, y + 1, z - 1, Blocks.CRAFTING_TABLE);
        s.set(x, y + 1, z - 1, facing(Blocks.CHEST, Direction.SOUTH));
        s.set(x + 1, y + 3, z - 1, HubOldTown.wallTorch(Direction.SOUTH));
        s.set(x + 3, y + 3, z, HubOldTown.wallTorch(Direction.EAST));
        s.sign(x + 3, y + 1, z - 2, Direction.EAST, HubOldTown.SIGN + "sonnet_37", 4);
    }

    /** A doorway, or a ladder through the ceiling on a wall without one. */
    private static void join(Sculpt s, Room a, Room b) {
        if (a.k == b.k) {
            int x = (x(a) + x(b)) / 2, z = (z(a) + z(b)) / 2;
            s.clear(x, y(a) + 1, z, x, y(a) + 2, z);
            s.set(x, y(a), z, Blocks.OAK_PLANKS);
            return;
        }
        Direction wall = ladder(a);
        int x = x(a) + wall.getStepX(), z = z(a) + wall.getStepZ();
        for (int y = y(a) + 1; y <= y(b); y++) {
            s.set(x, y, z, facing(Blocks.LADDER, wall.getOpposite()));
            // No window behind it: a ladder wants a wall.
            if (y > y(a)) s.set(x + wall.getStepX(), y, z + wall.getStepZ(), a.wall);
        }
    }

    /** The side of a room its ladder is on: away from its door and from the one above. */
    private static Direction ladder(Room a) {
        return a.j == 1 ? Direction.SOUTH : a.j == -1 ? Direction.NORTH : Direction.WEST;
    }

    private static void furnish(Sculpt s, int n, Room r) {
        int x = x(r), f = y(r) + 1, z = z(r);
        // A sign on a wall without a door, beside the window. Every room has one.
        Direction side = free(s, r);
        Direction along = side.getClockWise();
        int sx = x + side.getStepX() + along.getStepX(), sz = z + side.getStepZ() + along.getStepZ();
        s.wallSign(sx, f + 1, sz, side.getOpposite(), HubOldTown.SIGN + "sonnet_37.room" + n, 4);
        s.set(sx - 2 * along.getStepX(), f + 1, sz - 2 * along.getStepZ(), HubOldTown.wallTorch(side.getOpposite()));
        int cx = sx - 2 * along.getStepX(), cz = sz - 2 * along.getStepZ();
        switch (n) {
            case 2, 12 -> s.set(cx, f, cz, Blocks.OAK_PRESSURE_PLATE);
            case 4 -> s.set(cx, f, cz, facing(Blocks.CHEST, side.getOpposite()));
            case 5 -> {
                // Tests: one lever for each room so far, and all of them are on.
                for (int i = -1; i <= 1; i += 2) s.set(x + side.getStepX() + along.getStepX() * i, f, z + side.getStepZ() + along.getStepZ() * i,
                        Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL).setValue(BlockStateProperties.HORIZONTAL_FACING, side.getOpposite()).setValue(BlockStateProperties.POWERED, true));
            }
            case 6 -> s.box(x - 1, f, z - 1, x + 1, f, z + 1, Blocks.WHITE_CARPET);
            case 7 -> s.set(cx, f, cz, Blocks.CRAFTING_TABLE);
            case 8 -> {
                s.set(cx, f, cz, Blocks.CRAFTING_TABLE);
                s.set(sx, f, sz, Blocks.CRAFTING_TABLE);
            }
            case 10 -> s.set(cx, f, cz, facing(Blocks.LECTERN, side.getOpposite()));
            case 11 -> s.set(cx, f, cz, facing(Blocks.FURNACE, side.getOpposite()));
            case 13 -> HubOldTown.bed(s, cx, f, cz, along, Blocks.WHITE_BED);
            case 14 -> s.set(cx, f, cz, facing(Blocks.CHEST, side.getOpposite()));
            default -> {}
        }
    }

    /** A side of a room with nothing in it: no doorway and no ladder. */
    private static Direction free(Sculpt s, Room r) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int x = x(r) + d.getStepX(), z = z(r) + d.getStepZ(), f = y(r) + 1;
            boolean wall = !s.v.isAir(x + d.getStepX(), f, z + d.getStepZ()), clear = s.v.isAir(x, f, z) && s.v.isAir(x, f + 2, z);
            // The room after the last one will have its door to the east.
            if (wall && clear && !(r == ROOMS.getLast() && d == Direction.EAST)) return d;
        }
        throw new IllegalStateException("No wall left in " + r);
    }

    /** Whatever ended up on top got a lid. */
    private static void roofs(Sculpt s) {
        for (Room r : ROOMS) {
            if (r.k == 0 && r.i == 1 && r.j == 0 || taken(r.i, r.j, r.k + 1)) continue;
            int x = x(r), y = y(r) + PITCH + 1, z = z(r);
            BlockState lid = slab(r.wall == Blocks.OAK_PLANKS ? Blocks.COBBLESTONE_SLAB : Blocks.OAK_SLAB, false);
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) if (s.v.isAir(x + dx, y, z + dz)) s.set(x + dx, y, z + dz, lid);
        }
        // Two chimneys. There is one furnace.
        for (int[] at : new int[][] {{CX - 5, CZ - 1}, {CX - 5, CZ + 5}}) {
            int y = s.top(at[0], at[1], G + 40, G);
            s.box(at[0], y, at[1], at[0], y + 3, at[1], Blocks.COBBLESTONE);
        }
    }

    /** Room fifteen: corner posts, a ring beam and the first boards. Out over the shed, where there was still air. */
    private static void next(Sculpt s) {
        int x = x(NEXT), y = y(NEXT), z = z(NEXT);
        s.clear(x - 2, y + 1, z, x - 2, y + 2, z);
        for (int dz : new int[] {-2, 2}) {
            s.box(x - 1, y, z + dz, x + 2, y, z + dz, LOG.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            s.box(x - 1, y + PITCH, z + dz, x + 2, y + PITCH, z + dz, LOG.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            s.box(x + 2, y, z + dz, x + 2, y + PITCH, z + dz, LOG);
        }
        s.box(x + 2, y, z - 1, x + 2, y, z + 1, LOG.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        s.box(x - 1, y, z - 1, x - 1, y, z + 1, Blocks.OAK_PLANKS);
        s.box(x, y, z - 1, x, y, z, Blocks.OAK_PLANKS);
        s.set(x + 1, y, z - 1, Blocks.OAK_PLANKS);
        s.box(x - 1, y + 1, z - 2, x + 1, y + 1, z - 2, Blocks.OAK_PLANKS);
        s.set(x - 1, y + 2, z - 2, Blocks.OAK_PLANKS);
        s.set(x - 1, y + 1, z - 1, Blocks.CRAFTING_TABLE);
        s.sign(x, y + 1, z - 1, Direction.WEST, HubOldTown.SIGN + "sonnet_37.room15", 4);
        s.set(x - 1, y + 1, z + 1, Blocks.TORCH);
    }
}
