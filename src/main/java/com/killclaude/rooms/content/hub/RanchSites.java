package com.killclaude.rooms.content.hub;

import com.killclaude.ranch.Building;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Who builds where at the ranch (docs/RANCH.md §8), in level coordinates. What stands on a {@link Spot} at each level is painted by
 * {@code ranch/RanchLook}, and only its own blocks can be painted. Everything else on the meadow has its place in {@link HubRanch}.
 */
public final class RanchSites {
    private RanchSites() {}

    private static final int CX = RanchLand.CX, CZ = RanchLand.CZ, G = RanchLand.G, F = G + 1;
    /** How high something on the meadow may be, over the ground block. */
    private static final int HIGH = 16;

    /**
     * The belt inside the fence is the railway's, three blocks wide: everything else ends before these offsets from the middle.
     * On the east side it runs before the barn.
     */
    private static final int BELT = 19, BELT_CORNER = 27, BELT_EAST = 15, BARN_SIDE = 11;

    /** Which blocks of a spot's box are its own. */
    @FunctionalInterface
    public interface Shape {
        boolean has(int x, int y, int z);
    }

    /**
     * @param box   the blocks it may change, both ends included. On the meadow the lowest are ground: a pool may be dug
     * @param feet  the height one stands at there
     * @param front the side people look at it from
     */
    public record Spot(String id, BoundingBox box, int feet, Direction front, Shape shape) {
        /** Whether that block is its to change. */
        public boolean has(int x, int y, int z) {
            return box.isInside(x, y, z) && shape.has(x, y, z);
        }

        /** The middle of its floor. */
        public Vec3 middle() {
            return new Vec3((box.minX() + box.maxX() + 1) / 2.0, feet, (box.minZ() + box.maxZ() + 1) / 2.0);
        }

        /** Before its front, this far from it. */
        public Vec3 before(double far) {
            double half = (front.getAxis() == Direction.Axis.X ? box.getXSpan() : box.getZSpan()) / 2.0;
            return middle().add(front.getStepX() * (half + far), 0, front.getStepZ() * (half + far));
        }

        private AABB above() {
            return new AABB(box.minX(), feet, box.minZ(), box.maxX() + 1, box.maxY() + 1, box.maxZ() + 1);
        }
    }

    private static final Shape ALL = (x, y, z) -> true;
    private static final Map<Building, Spot> SPOTS = new EnumMap<>(Building.class);
    /** The railway's first level: an oval in the south of the meadow. */
    private static final AABB OVAL = new AABB(CX - 9, F, CZ + 15, CX + 10, F + 3, CZ + 20);

    /** Dye flowers, between the meadow and the pond, beside the way down to the dock. */
    public static final Spot FLOWER_BED = new Spot("flower_bed", new BoundingBox(CX + 1, G, CZ + 23, CX + 7, F + 3, CZ + 26), F, Direction.EAST, ALL);

    static {
        yard(Building.TRAMPOLINE, -12, -14, -3, -8, 0, Direction.SOUTH);
        yard(Building.SPARRING_STAGE, 0, -14, 10, -5, 0, Direction.SOUTH);
        yard(Building.SWIMMING_POOL, -14, 4, -6, 12, 3, Direction.NORTH);
        put(Building.RAILWAY, new BoundingBox(CX - 21, G, CZ - 21, CX + 21, F + 6, CZ + 21), F, Direction.NORTH, (x, y, z) -> belt(x - CX, z - CZ) || OVAL.contains(x + 0.5, F + 0.5, z + 0.5));
        int x0 = RanchHouse.X0, z0 = RanchHouse.Z0, h = RanchHouse.H, up = RanchHouse.UP;
        // Neither may touch the stair between them.
        put(Building.KITCHEN, new BoundingBox(x0 + 1, h + 1, z0 + 1, x0 + 6, up - 1, RanchHouse.RIDGE + 2), h + 1, Direction.EAST, (x, y, z) -> x < x0 + 5 || z > z0 + 2);
        put(Building.SEWING_ROOM, new BoundingBox(x0 + 1, up + 1, z0 + 1, x0 + 7, RanchHouse.EAVE + 4, RanchHouse.Z1 - 1), up + 1, Direction.EAST,
                (x, y, z) -> y < RanchHouse.roofY(z) - 1 && (x < x0 + 5 || z > z0 + 3));
    }

    /** What stands there whatever is built. */
    private static final List<AABB> FIXED = fixed();

    private static void yard(Building what, int x0, int z0, int x1, int z1, int deep, Direction front) {
        put(what, new BoundingBox(CX + x0, G - deep, CZ + z0, CX + x1, G + HIGH, CZ + z1), F, front, ALL);
    }

    private static void put(Building what, BoundingBox box, int feet, Direction front, Shape shape) {
        SPOTS.put(what, new Spot(what.id(), box, feet, front, shape));
    }

    public static Spot of(Building building) {
        return SPOTS.get(building);
    }

    /** Whether this is the railway's belt, from the middle of the meadow. */
    public static boolean belt(int dx, int dz) {
        int ax = Math.abs(dx), az = Math.abs(dz);
        // Neither the barn nor the gate's piers.
        if (!HubRanch.meadow(dx + CX, dz + CZ, 0) || dx >= RanchBarn.X0 - CX - 1 && az <= BARN_SIDE || dx <= -HubRanch.FENCE && az <= 5) return false;
        // The tailor's bench stands in the belt until it moves into the house. The railway can't run round before that: take this line out then.
        if (Math.abs(dx + CX - HubRanch.BENCH.getX()) <= 3 && dz + CZ <= HubRanch.BENCH.getZ() + 1) return false;
        return Math.max(ax, az) >= BELT || ax + az >= BELT_CORNER || dx >= BELT_EAST && az <= BARN_SIDE;
    }

    /**
     * Where nobody runs on the meadow, seen from above. A play thing's spot counts once something stands on it.
     *
     * @param levels which level of each stands there: {@code Building::first} for the empty meadow
     */
    public static List<AABB> taken(ToIntFunction<Building> levels) {
        List<AABB> out = new ArrayList<>(FIXED);
        for (Building one : Building.values()) {
            // The rooms are in the house.
            int level = one.boost() == null ? 0 : levels.applyAsInt(one);
            if (level <= 0) continue;
            if (one != Building.RAILWAY) out.add(of(one).above());
            else if (level == 1) out.add(OVAL);
            // The rest of the belt lies outside where they run.
            else out.add(new AABB(CX + BELT_EAST, F, CZ - BARN_SIDE, CX + BELT_EAST + 3, F + 3, CZ + BARN_SIDE + 1));
        }
        return out;
    }

    private static List<AABB> fixed() {
        BlockPos book = HubRanch.BOOK, bench = HubRanch.BENCH, fire = HubRanch.FIRE;
        Vec3 dummy = HubRanch.DUMMY;
        List<AABB> out = new ArrayList<>(List.of(
                new AABB(RanchBarn.X0 - 2, F, CZ - 10, RanchBarn.X1 + 2, F + 16, CZ + 11),
                new AABB(book.getX() - 2, F, book.getZ() - 1, book.getX() + 3, F + 5, book.getZ() + 2),
                new AABB(bench.getX() - 3, F, bench.getZ() - 2, bench.getX() + 4, F + 6, bench.getZ() + 2),
                new AABB(fire.getX() - 1, F, fire.getZ() - 1, fire.getX() + 2, F + 3, fire.getZ() + 2),
                new AABB(dummy.x - 2, F, dummy.z - 2, dummy.x + 2, F + 3, dummy.z + 2)));
        // The four flag posts round the training yard.
        for (int dx : new int[] {-4, 4}) for (int dz : new int[] {-4, 4}) {
            int x = (int) Math.floor(dummy.x) + dx, z = (int) Math.floor(dummy.z) + dz;
            out.add(new AABB(x - 0.2, F, z - 0.2, x + 1.2, F + 4, z + 1.2));
        }
        return List.copyOf(out);
    }
}
