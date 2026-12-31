package com.killclaude.rooms.style;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.lift.Lift;
import com.killclaude.rooms.lift.LiftPath;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** What stands round a chairlift on layer 1: the way cleared for it, two stations under a roof, and towers. In that order. */
public final class LiftStation {
    private LiftStation() {}

    /** Half the width of a station's floor, and of its roof. */
    private static final double FLOOR = 5, ROOF = 4.1;
    /** Free to each side of a chair's middle. */
    private static final double ROOM = 2.2;

    /** Everything for one lift. Supports belong on block centres, or the tower stands in the chairs' way. */
    public static void build(Sculpt s, Lift lift, BiConsumer<Integer, Integer> bared) {
        way(s, lift, bared);
        station(s, lift, false);
        station(s, lift, true);
        for (Vec3 support : lift.supports()) tower(s, lift, support);
    }

    /** Cuts back whatever the chairs would run into. {@code bared} gets every column that lost its top. */
    private static void way(Sculpt s, Lift lift, BiConsumer<Integer, Integer> bared) {
        LiftPath path = new LiftPath(lift);
        for (double at = 0; at < path.length; at += 0.5) {
            Vec3 seat = path.seat(at);
            int y0 = (int) Math.floor(seat.y - 0.55), y1 = (int) Math.floor(seat.y + Lift.HANG + 0.6);
            for (int x = (int) Math.floor(seat.x - ROOM); x < seat.x + ROOM; x++) for (int z = (int) Math.floor(seat.z - ROOM); z < seat.z + ROOM; z++) {
                boolean cut = false;
                for (int y = y0; y <= y1; y++) {
                    if (s.v.isAir(x, y, z)) continue;
                    s.set(x, y, z, Sculpt.AIR);
                    cut = true;
                }
                if (cut) bared.accept(x, z);
            }
        }
    }

    private static void station(Sculpt s, Lift lift, boolean high) {
        LiftPath path = new LiftPath(lift);
        Vec3 out = high ? lift.along().reverse() : lift.along(), wheel = high ? lift.high() : lift.low();
        int f = (int) Math.round(wheel.y - Lift.ROPE), g = f - 1;
        Vec3 end = wheel.add(out.scale(Lift.STATION));

        // Floor, on a footing wherever the ground falls away.
        s.carve(ending(strip(wheel, end, FLOOR, f, f + 9), wheel, out, -0.6));
        s.fill(ending(strip(wheel, end, FLOOR, g - 1, g), wheel, out, -0.6), Mix.of(Blocks.CUT_SANDSTONE));
        s.fill(ending(strip(wheel, end, FLOOR - 1, g, g), wheel, out, -0.6), Cottage.PAVING);
        Sdf plan = ending(strip(wheel, end, FLOOR, g, g), wheel, out, -0.6);
        double[] b = plan.bounds();
        for (int x = (int) Math.floor(b[0]); x < b[3]; x++) for (int z = (int) Math.floor(b[2]); z < b[5]; z++) {
            // Narrower the further down it goes, so that it grows out of the cliff.
            double in = -plan.at(x + 0.5, g + 0.5, z + 0.5);
            for (int y = g - 2; in >= (g - 2 - y) * 0.6 && s.v.isOpen(x, y, z); y--) s.set(x, y, z, Blocks.SMOOTH_SANDSTONE);
        }
        // Where to wait: striped like the cushions.
        BlockPos mat = BlockPos.containing(path.boarding(high));
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) mat(s, mat.getX() + dx, g, mat.getZ() + dz, dx);

        Cottage.roof(s, ending(strip(wheel, end, ROOF, f, f + 9), wheel, out, 0.8), f + 6, Cottage.slope(4, 3, 1.3));
        post(s, wheel, f, f + 6);
        post(s, end, f, f + 5);
        arm(s, lift, end, f + 5, 2);
        BlockPos lamp = BlockPos.containing(wheel.add(out.scale(Lift.STATION / 2)));
        s.set(lamp.getX(), f + 5, lamp.getZ(), Cottage.TRIM);
        s.set(lamp.getX(), f + 4, lamp.getZ(), Cottage.HANGING);

        // Beside the mat, read by whoever comes up to it.
        Vec3 side = lift.right().scale(high ? -2.3 : 2.3);
        BlockPos sign = BlockPos.containing(path.boarding(high).add(side));
        s.sign(sign.getX(), f, sign.getZ(), Direction.getNearest(-out.x, 0, -out.z), "killclaude.sign.lift", 4, "key.jump", "key.sneak");
    }

    private static void mat(Sculpt s, int x, int y, int z, int stripe) {
        s.set(x, y, z, stripe == 0 ? Blocks.WHITE_TERRACOTTA : Blocks.TERRACOTTA);
    }

    private static void post(Sculpt s, Vec3 at, int y0, int y1) {
        BlockPos p = BlockPos.containing(at);
        s.set(p.getX(), y0, p.getZ(), Blocks.CUT_SANDSTONE);
        s.box(p.getX(), y0 + 1, p.getZ(), p.getX(), y1, p.getZ(), Blocks.STRIPPED_BIRCH_LOG);
    }

    /** The beam the sheaves hang from, a block above the rope. */
    private static void arm(Sculpt s, Lift lift, Vec3 middle, int y, int half) {
        for (double w = -half; w <= half; w += 0.5) {
            BlockPos p = BlockPos.containing(middle.add(lift.right().scale(w)));
            s.set(p.getX(), y, p.getZ(), Cottage.TRIM);
        }
    }

    private static void tower(Sculpt s, Lift lift, Vec3 support) {
        BlockPos p = BlockPos.containing(support);
        int x = p.getX(), z = p.getZ(), arm = (int) Math.floor(support.y + 1);
        int ground = s.top(x, z, arm - 1, arm - 60);
        if (ground == Integer.MIN_VALUE) throw new IllegalStateException("Nothing under the tower at " + p.toShortString() + " of lift " + lift.id());
        // A foot of stone up to where the chairs come by, then timber.
        int stone = Math.max(ground + 2, Math.min(arm - 7, ground + (arm - ground) / 2));
        for (int y = ground - 1; y <= arm; y++) s.set(x, y, z, y <= stone ? Blocks.CUT_SANDSTONE : (Block) Blocks.STRIPPED_BIRCH_LOG);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int px = x + d.getStepX(), pz = z + d.getStepZ();
            for (int y = ground - 2; y < stone - 1; y++) if (s.v.isOpen(px, y, pz)) s.set(px, y, pz, Blocks.SMOOTH_SANDSTONE);
            s.set(px, stone - 1, pz, Sculpt.stairs(Blocks.SMOOTH_SANDSTONE_STAIRS, d.getOpposite(), false));
        }
        arm(s, lift, support, arm, 3);
        for (double w = -3; w <= 3; w += 0.5) {
            BlockPos q = BlockPos.containing(support.add(lift.right().scale(w)));
            s.set(q.getX(), arm + 1, q.getZ(), Sculpt.slab(Blocks.BRICK_SLAB, false));
        }
        for (int side = -1; side <= 1; side += 2) {
            BlockPos q = BlockPos.containing(support.add(lift.right().scale(side * 3)));
            s.set(q.getX(), arm - 1, q.getZ(), Cottage.HANGING);
        }
    }

    /** Cut off where the rope leaves the station and starts to climb or fall, but for {@code more} blocks. */
    private static Sdf ending(Sdf shape, Vec3 wheel, Vec3 out, double more) {
        return Sdf.of(shape.bounds(), (x, y, z) -> Math.max(shape.at(x, y, z), (x - wheel.x) * out.x + (z - wheel.z) * out.z - Lift.STATION - more));
    }

    /** An upright shape with round ends along a line, from block y0 to block y1. */
    private static Sdf strip(Vec3 a, Vec3 b, double r, int y0, int y1) {
        double[] box = {Math.min(a.x, b.x) - r, y0, Math.min(a.z, b.z) - r, Math.max(a.x, b.x) + r, y1 + 1, Math.max(a.z, b.z) + r};
        Vec3 way = new Vec3(b.x - a.x, 0, b.z - a.z);
        return Sdf.of(box, (x, y, z) -> {
            double t = Math.max(0, Math.min(1, ((x - a.x) * way.x + (z - a.z) * way.z) / way.lengthSqr()));
            return Math.max(Math.hypot(x - a.x - way.x * t, z - a.z - way.z * t) - r, Math.max(y0 - y, y - y1 - 1));
        });
    }
}
