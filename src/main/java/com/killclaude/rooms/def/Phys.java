package com.killclaude.rooms.def;

import com.killclaude.rooms.kit.Slot;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Ready physics assemblies (ROOM_KIT §5a). Each one places its blocks, the body markers, the joint
 * or path, the sweep volume, and keeps dressing out of the way. Call them from {@code build()},
 * after the floor they stand on is in its final shape.
 *
 * <p>Loose objects look the same in every skin, so a player knows at a glance what can be grabbed
 * or pushed. They are vanilla stand-ins until we have crate and weight blocks of our own.
 * Structural bodies (decks, planks) are built from kit slots.
 */
public final class Phys {
    private Phys() {}

    /** A loose object's stand-in block. */
    public static final BlockState CRATE = Blocks.OAK_PLANKS.defaultBlockState(), WEIGHT = Blocks.IRON_BLOCK.defaultBlockState();
    /** Tool Use lifts a crate (limit 1) and can only drag a weight (limit 3); walking into either pushes it. */
    public static final double CRATE_MASS = 0.5, WEIGHT_MASS = 3.0;
    /** Every driven platform, whatever it is built from: cargo and riders barely nudge it. */
    public static final double PLATFORM_MASS = 100.0;
    /** A driven deck stops this far short of a dock, so it does not rub. Narrow enough to walk across. */
    private static final double GAP = 0.2;

    /** One loose crate. */
    public static Marker crate(RoomBuilder b, int x, int y, int z) {
        b.block(x, y, z, CRATE);
        return b.body(name(b, "crate"), x, y, z, x, y, z).mass(CRATE_MASS);
    }

    /** A stack of loose crates, each its own body. */
    public static void crates(RoomBuilder b, int x, int y, int z, int high) {
        for (int i = 0; i < high; i++) crate(b, x, y + i, z);
    }

    /** One heavy cube: too heavy to lift, light enough to drag or push slowly. */
    public static Marker weight(RoomBuilder b, int x, int y, int z) {
        b.block(x, y, z, WEIGHT);
        return b.body(name(b, "weight"), x, y, z, x, y, z).mass(WEIGHT_MASS);
    }

    /**
     * Loose cover for an arena: up to {@code count} crates, some stacked two high, spread over the
     * floor of a box by the room's shape seed, so every skin gets the same ones. It keeps off
     * everything already marked (spawns, chests, sweep volumes), so call it last.
     *
     * @param y the floor's standing height
     * @return how many spots were filled
     */
    public static int looseCover(RoomBuilder b, int x0, int z0, int x1, int z1, int y, int count) {
        List<int[]> spots = new ArrayList<>();
        // The best-rolling free spots, at least four blocks apart: a draw without replacement that needs no state.
        for (int tries = 0; tries < count * 40 && spots.size() < count; tries++) {
            int x = x0 + (int) (b.shapeRoll(tries, 0, 0, 71) * (x1 - x0 + 1));
            int z = z0 + (int) (b.shapeRoll(tries, 0, 0, 72) * (z1 - z0 + 1));
            if (b.isOpen(x, y - 1, z) || !b.isOpen(x, y, z) || !b.isOpen(x, y + 1, z) || !b.isOpen(x, y + 2, z)) continue;
            if (inKeepClear(b, x, y, z)) continue;
            boolean crowded = false;
            for (int[] spot : spots) crowded |= Math.abs(spot[0] - x) < 4 && Math.abs(spot[1] - z) < 4;
            if (crowded) continue;
            spots.add(new int[] {x, z});
            crates(b, x, y, z, b.shapeRoll(x, y, z, 73) < 0.4 ? 2 : 1);
        }
        return spots.size();
    }

    private static boolean inKeepClear(RoomBuilder b, int x, int y, int z) {
        for (int[] box : b.keepClearBoxes()) {
            if (x >= box[0] && x <= box[3] && y >= box[1] && y <= box[4] && z >= box[2] && z <= box[5]) return true;
        }
        return false;
    }

    /**
     * A lift: a flat deck set into the floor that rises {@code rise} blocks, waits and comes back.
     * The deck replaces the floor blocks under the given standing cells, so walk-on is level. The
     * reachability check is told a rider gets from the deck to {@code rise} above it.
     *
     * @param y    the standing height on the deck at rest (the deck block is one below)
     * @param rise how far up it goes; the standing height at the top is {@code y + rise}
     */
    public static Marker lift(RoomBuilder b, String name, int x0, int z0, int x1, int z1, int y, int rise, double speed, double dwell) {
        b.fill(x0, y - 1, z0, x1, y - 1, z1, Slot.PLATFORM);
        b.set((x0 + x1) / 2, y - 1, (z0 + z1) / 2, Slot.METAL);
        b.clear(x0, y, z0, x1, y + rise + 2, z1);
        // Riders' headroom is part of the sweep: nothing may be built where a head goes.
        Marker body = b.body(name, x0, y - 1, z0, x1, y - 1, z1).kinematic().mass(PLATFORM_MASS)
                .sweep(x0, y - 1, z0, x1, y + rise + 2, z1);
        b.keepClear(x0, y - 1, z0, x1, y + rise + 2, z1);
        // A hair above the floor it left, so the deck's underside never grinds on what is below it.
        b.shuttle(name, 0, 0.05, 0, 0, rise, 0, speed, dwell);
        b.route((x0 + x1) / 2, y, (z0 + z1) / 2, (x0 + x1) / 2, y + rise, (z0 + z1) / 2);
        return body;
    }

    /**
     * A shuttle: a deck that runs {@code travel} blocks in one direction and back. Build the gap or
     * pit it crosses first; the deck is placed at the near dock, one block below {@code y}.
     *
     * @param y the standing height on the deck
     */
    public static Marker shuttle(RoomBuilder b, String name, int x0, int z0, int x1, int z1, int y, Direction dir, int travel, double speed, double dwell) {
        b.fill(x0, y - 1, z0, x1, y - 1, z1, Slot.PLATFORM);
        b.set((x0 + x1) / 2, y - 1, (z0 + z1) / 2, Slot.METAL);
        int ex = dir.getStepX() * travel, ez = dir.getStepZ() * travel;
        Marker body = b.body(name, x0, y - 1, z0, x1, y - 1, z1).kinematic().mass(PLATFORM_MASS)
                .sweep(Math.min(x0, x0 + ex), y - 1, Math.min(z0, z0 + ez), Math.max(x1, x1 + ex), y + 2, Math.max(z1, z1 + ez));
        b.keepClear(Math.min(x0, x0 + ex), y - 1, Math.min(z0, z0 + ez), Math.max(x1, x1 + ex), y + 2, Math.max(z1, z1 + ez));
        b.shuttle(name, dir.getStepX() * GAP, 0, dir.getStepZ() * GAP, dir.getStepX() * (travel - GAP), 0, dir.getStepZ() * (travel - GAP), speed, dwell);
        b.route((x0 + x1) / 2, y, (z0 + z1) / 2, (x0 + x1) / 2 + ex, y, (z0 + z1) / 2 + ez);
        b.route((x0 + x1) / 2 + ex, y, (z0 + z1) / 2 + ez, (x0 + x1) / 2, y, (z0 + z1) / 2);
        return body;
    }

    /**
     * A seesaw: a plank of kit slabs, {@code 2 * half + 1} long, hinged in the middle over a thin pin.
     * The plank is the top half of its blocks, half a block clear of the pin: resting on the pin it
     * cannot tilt at all (roomSim, 2026-12-01). An end that comes down to the floor puts the other
     * end's top about three blocks up.
     *
     * @param y     the floor's standing height; the pin stands here and the plank lies one above
     * @param along the axis the plank lies along (X or Z)
     */
    public static Marker seesaw(RoomBuilder b, String name, int x, int y, int z, Direction.Axis along, int half) {
        int dx = along == Direction.Axis.X ? half : 0, dz = along == Direction.Axis.Z ? half : 0;
        b.block(x, y, z, Blocks.LIGHTNING_ROD.defaultBlockState());
        for (int i = -half; i <= half; i++) b.slab(x + (dx == 0 ? 0 : i), y + 1, z + (dz == 0 ? 0 : i), true);
        // An end comes down to the floor and the other goes up as far: the sweep is the plank's whole arc.
        Marker body = b.body(name, x - dx, y + 1, z - dz, x + dx, y + 1, z + dz).mass((2 * half + 1) * 0.5)
                .sweep(x - dx, y, z - dz, x + dx, y + 4, z + dz).allow(x, y, z);
        b.keepClear(x - dx - (dz == 0 ? 0 : 1), y, z - dz - (dx == 0 ? 0 : 1), x + dx + (dz == 0 ? 0 : 1), y + 4, z + dz + (dx == 0 ? 0 : 1));
        b.hinge(name, x, y + 1, z, along == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
        return body;
    }

    private static String name(RoomBuilder b, String kind) {
        long count = b.markers().stream().filter(m -> m.is(Marker.BODY)).count();
        return kind + "_" + (count + 1);
    }
}
