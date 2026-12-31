package com.killclaude.rooms.style;

import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.block.RoomBlocks;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * The monument: a garden sundial with the colour gone out of it. Three big sockets, each with a flower bed that blooms
 * in the colour of the wool placed there, twelve hour marks that light up, and a sun in a ring that lights up
 * with the second wool ({@code level/WoolShow} plays all of it).
 */
public final class Monument {
    private Monument() {}

    /** Everything stays inside this, from the floor to {@link #HEIGHT} blocks over it. */
    public static final int RADIUS = 9, HEIGHT = 9;

    private static final Mix PAVING = Mix.patches(Blocks.CALCITE, 4, Blocks.SMOOTH_QUARTZ, 3);
    private static final Mix ROAD = Mix.patches(Blocks.PACKED_MUD, 3, Blocks.MUD_BRICKS, 2);
    private static final Mix KERB = Mix.of(Blocks.CUT_SANDSTONE);
    private static final Mix ASH = Mix.uniform(Blocks.DEAD_BRAIN_CORAL_BLOCK, 3, Blocks.DEAD_TUBE_CORAL_BLOCK, 2, Blocks.DEAD_FIRE_CORAL_BLOCK, 1);
    private static final Block[] GRAY_PLANTS = {Blocks.DEAD_BRAIN_CORAL, Blocks.DEAD_TUBE_CORAL, Blocks.DEAD_FIRE_CORAL, Blocks.DEAD_BUBBLE_CORAL};

    private static double r(int dx, int dz) {
        return Math.hypot(dx + 0.5, dz + 0.5);
    }

    private static boolean path(int dx, int dz) {
        return dx >= -2 && dx <= 1 || dz >= -2 && dz <= 1;
    }

    /**
     * Faces south. Its middle is the north-west corner of block (cx, cz), so roads four wide, from -2 to 1, meet it evenly.
     *
     * @param feet the first open block over the floor
     */
    public static void build(Site site, Sculpt s, int cx, int feet, int cz) {
        int floor = feet - 1;
        for (int dx = -RADIUS; dx < RADIUS; dx++) {
            for (int dz = -RADIUS; dz < RADIUS; dz++) {
                double r = r(dx, dz);
                if (r > RADIUS) continue;
                int x = cx + dx, z = cz + dz;
                if (path(dx, dz) && r > 4.3) s.set(x, floor, z, dx == -2 || dx == 1 && Math.abs(dz) > 2 || dz == -2 || dz == 1 && Math.abs(dx) > 2 ? KERB : ROAD);
                else s.set(x, floor, z, PAVING);
                if (bed(dx, dz)) s.set(x, feet, z, ASH);
                // The dial: one step up, with a sloped edge.
                if (r <= 3.3) s.set(x, feet, z, r > 2.3 ? KERB : PAVING);
                else if (r <= 4.3) s.set(x, feet, z, slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
            }
        }

        // Hour marks, flush in the ring outside the beds.
        List<BlockPos> marks = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            // From the south, the way the shadow goes round.
            double a = Math.PI / 2 + (i + 0.5) / 12 * Math.PI * 2;
            BlockPos p = new BlockPos(cx + (int) Math.floor(Math.cos(a) * 8.5), floor, cz + (int) Math.floor(Math.sin(a) * 8.5));
            s.set(p.getX(), p.getY(), p.getZ(), Blocks.GRAY_TERRACOTTA);
            marks.add(p);
        }

        List<Site.Socket> sockets = List.of(
                socket(s, cx, feet, cz, -5, 3, 1, (dx, dz) -> dx < 0 && dz > 0),
                socket(s, cx, feet, cz, -1, 1, 0, (dx, dz) -> dz < 0),
                socket(s, cx, feet, cz, 3, 3, 1, (dx, dz) -> dx > 0 && dz > 0));
        for (Site.Socket socket : sockets) site.monument.add(socket.cells().get(0));

        Map<BlockPos, BlockState> sun = sun(s, cx, feet, cz);
        for (int i = 0; i < 4; i++) lamp(s, cx + (i % 2 == 0 ? -6 : 5), feet, cz + (i < 2 ? -6 : 5));
        s.sign(cx + 2, feet, cz + 8, Direction.SOUTH, "killclaude.sign.monument", 4, "key.attack");
        site.dial = new Site.Dial(new Vec3(cx, feet + 4.5, cz), sockets, List.copyOf(marks), sun);
    }

    private static boolean bed(int dx, int dz) {
        double r = r(dx, dz);
        return r > 4.3 && r <= 8 && !path(dx, dz);
    }

    private interface Part {
        boolean has(int dx, int dz);
    }

    /** Two by two by two, so a placed wool is seen from across the map. */
    private static Site.Socket socket(Sculpt s, int cx, int feet, int cz, int dx, int dz, int up, Part part) {
        List<BlockPos> cells = new ArrayList<>(), bed = new ArrayList<>(), band = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            int x = cx + dx + i % 2, z = cz + dz + i / 2;
            s.set(x, feet, z, Blocks.SMOOTH_QUARTZ);
            if (up > 0) s.set(x, feet + 1, z, Blocks.CHISELED_SANDSTONE);
        }
        for (int i = 0; i < 8; i++) {
            BlockPos p = new BlockPos(cx + dx + i % 2, feet + 1 + up + i / 4, cz + dz + i / 2 % 2);
            s.set(p.getX(), p.getY(), p.getZ(), RoomBlocks.WOOL_SOCKET.get());
            cells.add(p);
        }
        for (int x = -RADIUS; x < RADIUS; x++) {
            for (int z = -RADIUS; z < RADIUS; z++) {
                // The one on the dial has its beds behind it, so the dial's own edge takes its colour too.
                if (up == 0 && r(x, z) > 2.3 && r(x, z) <= 3.3 && s.v.isFull(cx + x, feet, cz + z)) band.add(new BlockPos(cx + x, feet, cz + z));
                if (!bed(x, z) || !part.has(x, z)) continue;
                boolean under = x >= dx && x <= dx + 1 && z >= dz && z <= dz + 1;
                if (under) continue;
                if (lamp(x, z)) continue;
                bed.add(new BlockPos(cx + x, feet, cz + z));
                double k = s.roll(cx + x, feet, cz + z, 201);
                if (k > 0.85) continue;
                BlockState plant = GRAY_PLANTS[(int) (k / 0.85 * GRAY_PLANTS.length)].defaultBlockState();
                if (plant.hasProperty(BlockStateProperties.WATERLOGGED)) plant = plant.setValue(BlockStateProperties.WATERLOGGED, false);
                s.set(cx + x, feet + 1, cz + z, plant);
            }
        }
        Vec3 from = new Vec3(cx + dx + 1, feet + 0.5, cz + dz + 1);
        bed.sort(Comparator.comparingDouble(p -> Vec3.atCenterOf(p).distanceToSqr(from)));
        band.sort(Comparator.comparingDouble(p -> Vec3.atCenterOf(p).distanceToSqr(from)));
        return new Site.Socket(List.copyOf(cells), List.copyOf(bed), List.copyOf(band));
    }

    /** A ring on edge, facing south, with the sun in its middle and the pointer behind. Returns what they look like awake. */
    private static Map<BlockPos, BlockState> sun(Sculpt s, int cx, int feet, int cz) {
        Map<BlockPos, BlockState> awake = new LinkedHashMap<>();
        int z = cz - 2;
        for (int h = 1; h <= 8; h++) {
            for (int dx = -4; dx < 4; dx++) {
                double d = Math.hypot(dx + 0.5, h - 4.5);
                BlockPos p = new BlockPos(cx + dx, feet + h, z);
                boolean ring = d > 2.9 && d < 3.95, sun = d < 1.5, stem = h < 4 && (dx == -1 || dx == 0);
                if (!ring && !sun && !stem) continue;
                boolean gem = sun || ring && (Math.abs(dx + 0.5) < 1 || Math.abs(h - 4.5) < 1);
                s.set(p.getX(), p.getY(), p.getZ(), sun ? Blocks.BLACK_TERRACOTTA : gem ? Blocks.GRAY_CONCRETE : Blocks.POLISHED_ANDESITE);
                awake.put(p, gem ? Blocks.OCHRE_FROGLIGHT.defaultBlockState() : stem ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : Blocks.GOLD_BLOCK.defaultBlockState());
            }
        }
        // The sun stands out on both sides, and the pointer slopes down from it to the north.
        for (int dx = -1; dx <= 0; dx++) {
            for (int h = 1; h <= 5; h++) {
                boolean sun = h >= 4;
                BlockPos back = new BlockPos(cx + dx, feet + h, z - 1);
                s.set(back.getX(), back.getY(), back.getZ(), sun ? h == 5 ? stairs(Blocks.ANDESITE_STAIRS, Direction.SOUTH, false) : Blocks.POLISHED_ANDESITE.defaultBlockState() : Blocks.POLISHED_ANDESITE.defaultBlockState());
                awake.put(back, h == 5 ? stairs(Blocks.QUARTZ_STAIRS, Direction.SOUTH, false) : Blocks.SMOOTH_QUARTZ.defaultBlockState());
            }
            for (int h = 4; h <= 5; h++) {
                BlockPos front = new BlockPos(cx + dx, feet + h, z + 1);
                s.set(front.getX(), front.getY(), front.getZ(), Blocks.BLACK_TERRACOTTA);
                awake.put(front, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
            }
        }
        List<BlockPos> order = new ArrayList<>(awake.keySet());
        order.sort(Comparator.comparingInt(BlockPos::getY));
        Map<BlockPos, BlockState> out = new LinkedHashMap<>();
        order.forEach(p -> out.put(p, awake.get(p)));
        return out;
    }

    private static boolean lamp(int dx, int dz) {
        return (dx == -6 || dx == 5) && (dz == -6 || dz == 5);
    }

    private static void lamp(Sculpt s, int x, int feet, int z) {
        s.set(x, feet, z, KERB);
        s.set(x, feet + 1, z, Blocks.CHISELED_SANDSTONE);
        s.set(x, feet + 2, z, Blocks.BIRCH_FENCE);
        s.set(x, feet + 3, z, Blocks.BIRCH_FENCE);
        s.set(x, feet + 4, z, Blocks.LANTERN);
    }
}
