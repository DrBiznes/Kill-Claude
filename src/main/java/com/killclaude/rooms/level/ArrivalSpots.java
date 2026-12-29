package com.killclaude.rooms.level;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Where a party stands when it comes to an {@link Site.Arrival}: the first one on the spot itself, the others two blocks
 * apart beside and behind, on the same floor, with open ground between them and the first. Where there is no room for
 * that, they stand as close as they used to.
 */
public final class ArrivalSpots {
    private ArrivalSpots() {}

    /** Blocks between two who arrive together. */
    public static final int APART = 2;

    /** To the side and to the back, in the order the places are given out: beside first, then the row behind, then wider. */
    private static final int[][] PLACES = {{1, 0}, {-1, 0}, {0, 1}, {1, 1}, {-1, 1}, {2, 0}, {-2, 0}, {0, 2}, {1, 2}, {-1, 2}, {2, 1}, {-2, 1}, {0, -1}, {1, -1}, {-1, -1}};

    /** The place of the {@code index}th to arrive, in the level's own coordinates. */
    public static Vec3 of(Site site, Site.Arrival at, int index) {
        List<Vec3> all = of(site, at);
        if (index < all.size()) return all.get(index);
        // No room: nearly on top of each other, which is better than in a wall.
        int i = index - all.size() + 1;
        return at.pos().add((i % 2) * 0.8, 0, (i / 2) * 0.8);
    }

    /** Every place there is room for, the arrival itself first. */
    public static List<Vec3> of(Site site, Site.Arrival at) {
        List<Vec3> out = new ArrayList<>(List.of(at.pos()));
        if (!stands(site, at.pos())) return out;
        double yaw = Math.toRadians(at.yaw());
        // The way they look, and their right.
        double fx = -Math.sin(yaw), fz = Math.cos(yaw), rx = -fz, rz = fx;
        List<BlockPos> taken = new ArrayList<>(List.of(BlockPos.containing(at.pos())));
        for (int[] place : PLACES) {
            double x = at.pos().x + (rx * place[0] - fx * place[1]) * APART, z = at.pos().z + (rz * place[0] - fz * place[1]) * APART;
            // The middle of a block, so that nobody stands half in the next one.
            Vec3 spot = new Vec3(Math.floor(x) + 0.5, at.pos().y, Math.floor(z) + 0.5);
            BlockPos cell = BlockPos.containing(spot);
            if (taken.stream().anyMatch(t -> Math.max(Math.abs(t.getX() - cell.getX()), Math.abs(t.getZ() - cell.getZ())) < APART)) continue;
            if (!like(site, at.pos(), spot) || !walkable(site, at.pos(), spot)) continue;
            taken.add(cell);
            out.add(spot);
        }
        return out;
    }

    /** Floor under the feet and room for a body. */
    private static boolean stands(Site site, Vec3 feet) {
        BlockPos at = BlockPos.containing(feet.add(0, 0.1, 0)), below = BlockPos.containing(feet.subtract(0, 0.2, 0));
        return site.volume.isOpen(at.getX(), at.getY(), at.getZ()) && site.volume.isOpen(at.getX(), at.getY() + 1, at.getZ())
                && site.volume.isFull(below.getX(), below.getY(), below.getZ()) && site.volume.at(at.getX(), at.getY(), at.getZ()).getFluidState().isEmpty();
    }

    /** Level ground all the way from the arrival, so no wall, drop or fence is between them. */
    private static boolean walkable(Site site, Vec3 from, Vec3 to) {
        int steps = (int) Math.ceil(from.distanceTo(to) * 4);
        for (int i = 1; i <= steps; i++) if (!stands(site, from.lerp(to, i / (double) steps))) return false;
        return true;
    }

    /** Nothing happens to somebody here that would not happen at the arrival: no door, portal, fight, plate, pit or moving floor. */
    private static boolean like(Site site, Vec3 arrival, Vec3 spot) {
        Vec3 a = arrival.add(0, 0.1, 0), s = spot.add(0, 0.1, 0);
        List<AABB> boxes = new ArrayList<>(site.pits);
        site.portals.forEach(p -> boxes.add(p.volume().inflate(1)));
        site.buildings.values().forEach(b -> boxes.add(b.door().inflate(1.5)));
        site.fights.forEach(f -> boxes.add(f.trigger()));
        site.sensors.forEach(sensor -> boxes.add(sensor.box()));
        site.bodies.values().forEach(b -> boxes.add(AABB.encapsulatingFullBlocks(b.from(), b.to()).inflate(0, 1, 0)));
        for (AABB box : boxes) if (box.contains(a) != box.contains(s)) return false;
        return true;
    }
}
