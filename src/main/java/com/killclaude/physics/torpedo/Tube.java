package com.killclaude.physics.torpedo;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * One torpedo tube: where it stands, and the way through the air to where it lets you off. The way is worked out once and is the
 * same for every shot, so whoever climbs in knows where they come down.
 *
 * @param seat  where the torpedo lies before it is fired, {@link #UP} over the floor it stands on
 * @param land  where the rider's feet touch down
 * @param speed at the start, in blocks a tick
 * @param ticks how long the flight takes
 */
public record Tube(String id, Vec3 seat, Vec3 land, Vec3 speed, int ticks) {
    /** Blocks a tick, each tick. Half of what a falling player has: a long way through the air should look like flying. */
    public static final double FALL = 0.04;
    /** From the floor to the middle of the tube, its hollow, its outside, and how long it is. */
    public static final double UP = 1.6, HOLLOW = 2.4, OUTSIDE = 3.4, LONG = 11;
    /** Behind this much of the tube there is no roof: that is where you get in. */
    private static final double OPEN = 3.5;
    /** From the middle of the torpedo up to the rider. */
    public static final double SADDLE = 0.45;

    /**
     * @param floor the block the tube stands on: its back end lies over it
     * @param land  feet, where the rider gets off. Leave {@link Spent#ROOM} level blocks behind it for the torpedo
     * @param over  how far the highest point of the way is above the higher end
     */
    public static Tube of(String id, BlockPos floor, Vec3 land, double over) {
        Vec3 seat = new Vec3(floor.getX() + 0.5, floor.getY() + 1 + UP, floor.getZ() + 0.5);
        double up = Math.max(seat.y, land.y) + over - seat.y, down = seat.y + up - land.y;
        int ticks = (int) Math.round(Math.sqrt(2 * up / FALL) + Math.sqrt(2 * down / FALL));
        // Whole ticks, and it still comes down exactly there.
        Vec3 way = land.subtract(seat);
        return new Tube(id, seat, land, new Vec3(way.x / ticks, (way.y + FALL * ticks * ticks / 2) / ticks, way.z / ticks), ticks);
    }

    public Tube moved(Vec3 by) {
        return new Tube(id, seat.add(by), land.add(by), speed, ticks);
    }

    public Vec3 at(double t) {
        return at(seat, speed, Math.min(t, ticks));
    }

    static Vec3 at(Vec3 seat, Vec3 speed, double t) {
        return t <= 0 ? seat : seat.add(speed.scale(t)).subtract(0, FALL * t * t / 2, 0);
    }

    static Vec3 way(Vec3 speed, double t) {
        return speed.subtract(0, FALL * Math.max(0, t), 0);
    }

    public float yaw() {
        return (float) Math.toDegrees(Math.atan2(-speed.x, speed.z));
    }

    /** Standing in here, you are in. */
    AABB cradle() {
        return new AABB(seat.x - 1.5, seat.y - UP - 0.2, seat.z - 1.5, seat.x + 1.5, seat.y + 1.4, seat.z + 1.5);
    }

    /** Where to stand before climbing in, on the floor behind it. */
    public Vec3 behind() {
        Vec3 flat = new Vec3(speed.x, 0, speed.z).normalize();
        return seat.subtract(flat.scale(4.5)).subtract(0, UP, 0);
    }

    // ---- Its blocks ------------------------------------------------------------------------------

    /** Copper rings round a dark hollow, open at the back, on two posts. Everything in the hollow becomes air. */
    public void build(BiConsumer<BlockPos, BlockState> set) {
        Vec3 axis = speed.normalize(), flat = new Vec3(speed.x, 0, speed.z).normalize();
        double floor = seat.y - UP;
        BlockPos from = BlockPos.containing(seat), to = BlockPos.containing(seat.add(axis.scale(LONG)));
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(Math.min(from.getX(), to.getX()) - 5, floor, Math.min(from.getZ(), to.getZ()) - 5),
                new BlockPos(Math.max(from.getX(), to.getX()) + 5, to.getY() + 5, Math.max(from.getZ(), to.getZ()) + 5))) {
            Vec3 off = pos.getCenter().subtract(seat);
            double along = off.dot(axis);
            // Round the torpedo and its rider, not round the torpedo alone.
            // The tube bends down with the way, or a flat shot would scrape along its lower lip.
            double t = Math.max(0, along) / speed.length();
            Vec3 aside = off.subtract(0, 0.6 - FALL * t * t / 2, 0);
            double out = aside.subtract(axis.scale(aside.dot(axis))).length();
            // The cradle at the back is level and as wide as the hollow, with walls to the height of a hand.
            double ahead = off.dot(flat), side = Math.abs(off.x * flat.z - off.z * flat.x);
            if (ahead > -2.6 && along < OPEN && off.y > -UP) {
                if (side <= HOLLOW && ahead <= HOLLOW + 0.6) {
                    set.accept(pos.immutable(), Blocks.AIR.defaultBlockState());
                    continue;
                }
                if (side <= OUTSIDE && off.y < 0.2 && ahead <= HOLLOW + 1.6) {
                    set.accept(pos.immutable(), Blocks.WAXED_CUT_COPPER.defaultBlockState());
                    continue;
                }
            }
            if (along < OPEN && off.y > 0.2 || along < -1 || along > LONG) continue;
            if (out <= HOLLOW) set.accept(pos.immutable(), Blocks.AIR.defaultBlockState());
            else if (out <= OUTSIDE) {
                boolean ring = along > LONG - 1.2 || Math.floorMod((int) Math.floor(along), 4) == 0;
                set.accept(pos.immutable(), (ring ? Blocks.WAXED_COPPER_BLOCK : Blocks.WAXED_WEATHERED_CUT_COPPER).defaultBlockState());
            }
        }
        for (double along : new double[] {7, 10}) {
            Vec3 foot = seat.add(axis.scale(along));
            for (double y = foot.y - OUTSIDE / Math.max(0.5, flat.dot(axis)); y > floor - 0.5; y--) {
                for (int side = -1; side <= 1; side += 2) set.accept(BlockPos.containing(foot.x + flat.z * 1.2 * side, y, foot.z - flat.x * 1.2 * side), Blocks.DARK_OAK_LOG.defaultBlockState());
            }
        }
        // A lamp on either side of the way in.
        for (int side = -1; side <= 1; side += 2) {
            BlockPos post = BlockPos.containing(seat.subtract(flat.scale(2.6)).add(flat.z * 3 * side, 0.1 - UP, -flat.x * 3 * side));
            set.accept(post, Blocks.DARK_OAK_FENCE.defaultBlockState());
            set.accept(post.above(), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
        }
    }

    /** A ring in the floor where it lets you off, so that you can see from far away where a tube goes. */
    public void mark(BiConsumer<BlockPos, BlockState> set) {
        BlockPos middle = BlockPos.containing(land).below();
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            double r = Math.hypot(dx, dz);
            if (r < 3.4 && r > 2.3) set.accept(middle.offset(dx, 0, dz), Blocks.WAXED_CUT_COPPER.defaultBlockState());
            else if (r < 1) set.accept(middle, Blocks.WAXED_COPPER_BLOCK.defaultBlockState());
        }
    }

    /** What a rider would hit on the way. Empty if it is free. */
    public List<String> inTheWay(BlockGetter level) {
        Set<String> out = new LinkedHashSet<>();
        for (double t = 0; t < ticks - 0.5 && out.size() < 12; t += 0.15) {
            Vec3 at = at(t);
            AABB room = new AABB(at.x - 0.6, at.y - 0.4, at.z - 0.6, at.x + 0.6, at.y + SADDLE + 1.5, at.z + 0.6);
            for (BlockPos pos : BlockPos.betweenClosed(Mth.floor(room.minX), Mth.floor(room.minY), Mth.floor(room.minZ), Mth.floor(room.maxX), Mth.floor(room.maxY), Mth.floor(room.maxZ))) {
                BlockState state = level.getBlockState(pos);
                if (!state.getCollisionShape(level, pos).isEmpty()) out.add(pos.toShortString() + " " + state.getBlock().getDescriptionId() + " at " + Math.round(t));
            }
        }
        // And level ground to get off on.
        BlockPos under = BlockPos.containing(land).below();
        if (level.getBlockState(under).getCollisionShape(level, under).isEmpty()) out.add("nothing to land on at " + under.toShortString());
        return new ArrayList<>(out);
    }

}
