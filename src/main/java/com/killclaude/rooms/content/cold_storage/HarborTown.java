package com.killclaude.rooms.content.cold_storage;

import com.killclaude.physics.rope.RopeLook;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Colonial;
import com.killclaude.rooms.style.Colonial.House;
import com.killclaude.rooms.style.Colonial.Paint;
import com.killclaude.rooms.style.Colonial.Roof;
import com.killclaude.rooms.style.Frost;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What stands on {@link HarborLand}: streets of houses, the meeting house, wharves, the lighthouse and a whaler in the ice. */
final class HarborTown {
    private HarborTown() {}

    private static final Paint[] PAINTS = {Colonial.WHITE, Colonial.SHINGLE, Colonial.RED, Colonial.OCHRE, Colonial.SLATE, Colonial.WHITE, Colonial.GRAY, Colonial.BRICK};
    /** Where houses stand: x0, z0, x1, z1. */
    private static final List<int[]> TAKEN = new ArrayList<>();

    static synchronized void build(Sculpt s, Land land) {
        TAKEN.clear();
        TAKEN.add(new int[] {-88, 88, -44, 112});
        TAKEN.addAll(ColdFinds.rooms());
        TAKEN.add(ColdPlaces.PRINT_LOT);
        water(s, land);
        whaler(s);
        rigging(s);
        wharf(s, -5, 44, 5, 84);
        wharf(s, 48, 26, 56, 62);
        wharf(s, -78, 2, -46, 10);
        int y = land.top(-52, 100);
        Colonial.church(s, -52, y, 100, Direction.EAST);
        for (int side = -1; side <= 1; side += 2) for (int z = 124; z >= 92; z -= 1) lot(s, land, side * 9, z, side < 0 ? Direction.EAST : Direction.WEST);
        street(s, land, HarborLand.FRONT, 8);
        street(s, land, HarborLand.HIGH, 7);
        trees(s, land);
        lamps(s, land);
    }

    // ---- Houses

    private static void street(Sculpt s, Land land, double[][] road, int off) {
        for (int i = 0; i + 1 < road.length; i++) for (double t = 0; t < 1; t += 0.12) for (int side = -1; side <= 1; side += 2) {
            double dx = road[i + 1][0] - road[i][0], dz = road[i + 1][1] - road[i][1], len = Math.hypot(dx, dz), nx = -dz / len * side, nz = dx / len * side;
            int x = (int) Math.round(road[i][0] + dx * t + nx * off), z = (int) Math.round(road[i][1] + dz * t + nz * off);
            lot(s, land, x, z, Direction.getNearest(-nx, 0, -nz));
        }
    }

    /** A house here if there is room for one: off the roads, off everything reserved, not into another one. */
    private static void lot(Sculpt s, Land land, int x, int z, Direction front) {
        for (int small = 0; small < 3; small++) if (lot(s, land, x, z, front, small)) return;
    }

    private static boolean lot(Sculpt s, Land land, int x, int z, Direction front, int small) {
        double pick = s.roll(x, 3, z, 11), kind = s.roll(x, 4, z, 12);
        boolean sea = Math.hypot(x, z) < 84;
        if (sea) return false;
        int half = 4 + (int) (pick * 3.4), deep = 9 + (int) (kind * 4), floors = kind > 0.3 ? 2 : 1;
        Roof roof = pick < 0.3 ? Roof.SALTBOX : pick < 0.55 ? Roof.GABLE : pick < 0.75 ? Roof.GAMBREL : pick < 0.88 ? Roof.HIP : Roof.FRONT_GABLE;
        if (roof == Roof.HIP) {
            half = 7;
            deep = 12;
            floors = 2;
        }
        half = Math.max(4, half - small);
        deep = Math.max(7, deep - small * 2);
        if (small > 0 && roof == Roof.HIP) return false;
        int top = land.top(x, z);
        if (top == Land.NONE) return false;
        House h = new House(x, top, z, front, half, deep, floors, roof, PAINTS[(int) (s.roll(x, 5, z, 13) * PAINTS.length)]);
        int x0 = Math.min(h.wx(-half, 0), h.wx(half, deep)) - 1, x1 = Math.max(h.wx(-half, 0), h.wx(half, deep)) + 1;
        int z0 = Math.min(h.wz(-half, 0), h.wz(half, deep)) - 1, z1 = Math.max(h.wz(-half, 0), h.wz(half, deep)) + 1;
        for (int[] other : TAKEN) if (x0 <= other[2] && x1 >= other[0] && z0 <= other[3] && z1 >= other[1]) return false;
        int low = 999, high = 0;
        for (int px = x0; px <= x1; px++) for (int pz = z0; pz <= z1; pz++) {
            if (!land.inside(px, pz) || land.paved(px, pz) || land.onPlot(px, pz) || Math.hypot(px, pz) > 140 || Math.hypot(px, pz) < 80) return false;
            int t = land.top(px, pz);
            low = Math.min(low, t);
            high = Math.max(high, t);
        }
        if (high - low > 9) return false;
        TAKEN.add(new int[] {x0, z0, x1, z1});
        for (int px = x0 + 1; px <= x1 - 1; px++) for (int pz = z0 + 1; pz <= z1 - 1; pz++) s.clear(px, top + 1, pz, px, top + 24, pz);
        Colonial.house(s, h, true);
        return true;
    }

    private static boolean taken(int x, int z, int by) {
        for (int[] t : TAKEN) if (x >= t[0] - by && x <= t[2] + by && z >= t[1] - by && z <= t[3] + by) return true;
        return false;
    }

    // ---- The harbor

    private static void water(Sculpt s, Land land) {
        int h = ColdStorage.HALF;
        for (int x = -h; x <= h; x++) for (int z = -h; z <= h; z++) {
            int top = land.top(x, z);
            if (top < ColdStorage.LAKE - 2) {
                for (int y = top + 1; y < ColdStorage.LAKE; y++) s.set(x, y, z, Blocks.WATER);
                if (Noise.fbm(41, x / 7.0, z / 7.0, 2) > 0.62) s.set(x, ColdStorage.LAKE - 1, z, Blocks.PACKED_ICE);
            }
        }
    }

    private static void wharf(Sculpt s, int x0, int z0, int x1, int z1) {
        int y = HarborLand.QUAY;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            if (!s.v.isAir(x, y + 1, z)) s.set(x, y + 1, z, Sculpt.AIR);
            s.set(x, y, z, s.roll(x, y, z, 5) < 0.22 ? Blocks.SNOW_BLOCK : Blocks.SPRUCE_PLANKS);
            s.set(x, y - 1, z, Sculpt.AIR);
            boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
            if (edge && Math.floorMod(x + z, 6) == 0) s.box(x, y - 2, z, x, y + 1, z, Blocks.SPRUCE_LOG);
            else if (Math.floorMod(x, 5) == 0 && Math.floorMod(z, 5) == 0) s.box(x, y - 2, z, x, y - 1, z, Blocks.SPRUCE_LOG);
        }
        for (int[] at : new int[][] {{x0, z0}, {x1, z0}, {x0, z1}, {x1, z1}}) Frost.lamp(s, at[0], y + 1, at[1]);
        // Barrels and crates.
        for (int i = 0; i < 9; i++) {
            int x = x0 + 1 + (int) (s.roll(i, x0, z0, 21) * (x1 - x0 - 1)), z = z0 + 2 + (int) (s.roll(i, x0, z0, 22) * (z1 - z0 - 3));
            if (Math.abs(x - (x0 + x1) / 2) <= 2 && x1 - x0 < 14) continue;
            s.set(x, y + 1, z, Blocks.BARREL);
            if (i % 3 == 0) s.set(x, y + 2, z, Blocks.BARREL);
        }
    }

    /** A three masted whaler, frozen in, a little on its side. Its hull has the lines of the icebreaker that was here before it. */
    private static void whaler(Sculpt s) {
        double roll = Math.toRadians(6), pitch = Math.toRadians(2);
        for (int x = -66; x <= 50; x++) for (int z = -84; z <= -36; z++) for (int y = ColdStorage.LAKE - 1; y <= ColdStorage.LAKE + 62; y++) {
            double dx = x + 0.5, dy = y + 0.5 - ColdStorage.LAKE, dz = z + 60.5;
            double lx = dx * Math.cos(pitch) - dy * Math.sin(pitch), ty = dx * Math.sin(pitch) + dy * Math.cos(pitch);
            BlockState put = whalerBlock(lx, ty * Math.cos(roll) + dz * Math.sin(roll), -ty * Math.sin(roll) + dz * Math.cos(roll));
            if (put != null) s.set(x, y, z, put);
        }
    }

    /** A point on the whaler, along it, up from its waterline and across, where it lies in the land. */
    private static Vec3 aboard(double lx, double ly, double lz) {
        double roll = Math.toRadians(6), pitch = Math.toRadians(2), ty = ly * Math.cos(roll) - lz * Math.sin(roll), dz = ly * Math.sin(roll) + lz * Math.cos(roll);
        return new Vec3(lx * Math.cos(pitch) + ty * Math.sin(pitch), ColdStorage.LAKE - lx * Math.sin(pitch) + ty * Math.cos(pitch), dz - 60);
    }

    /** Shrouds to both sides of each mast, stays from one to the next and to the bowsprit, and two lines that hold her to the ice. */
    private static void rigging(Sculpt s) {
        for (double[] mast : MASTS) for (int side = -1; side <= 1; side += 2) for (int k = -1; k <= 1; k++) {
            double x = mast[0] + k * 3.2, half = ColdMassing.shipHalfBeam(x) * 0.72 - 0.6;
            s.rope(aboard(mast[0], mast[1] * 0.86, side * 0.8), aboard(x, 9.8, side * half), 0, RopeLook.ROPE);
        }
        s.rope(aboard(MASTS[0][0], MASTS[0][1] - 1, 0), aboard(-61, 20.5, 0), 1, RopeLook.ROPE);
        s.rope(aboard(MASTS[1][0], MASTS[1][1] - 1, 0), aboard(MASTS[0][0], MASTS[0][1] * 0.7, 0), 1, RopeLook.ROPE);
        s.rope(aboard(MASTS[2][0], MASTS[2][1] - 1, 0), aboard(MASTS[1][0], MASTS[1][1] * 0.62, 0), 1, RopeLook.ROPE);
        for (int[] post : new int[][] {{-46, -38}, {47, -36}}) {
            s.box(post[0], ColdStorage.LAKE, post[1], post[0], ColdStorage.LAKE + 2, post[1], Blocks.SPRUCE_LOG);
            s.rope(new Vec3(post[0] + 0.5, ColdStorage.LAKE + 2.5, post[1] + 0.5), aboard(post[0] < 0 ? -36 : 37, 9.5, 4), 2.5, RopeLook.ROPE);
        }
    }

    private static final double[][] MASTS = {{-24, 50}, {0, 56}, {23, 44}};

    private static BlockState whalerBlock(double lx, double ly, double lz) {
        double half = ColdMassing.shipHalfBeam(lx) * 0.72, az = Math.abs(lz);
        // The deck rises to both ends.
        double deck = 8 + 3.2 * Math.pow(Math.abs(lx) / 43, 2.4) + (lx > 27 ? 2.6 : 0);
        if (half > 0 && ly >= -3 && ly <= deck + 1.6) {
            double beam = half * (0.72 + 0.28 * Math.min(1, (ly + 3) / 8));
            if (az <= beam) {
                boolean shell = az > beam - 1.2 || Math.abs(lx) > 42;
                if (ly > deck) return shell ? (ly > deck + 0.9 ? Blocks.SNOW_BLOCK : Blocks.SPRUCE_PLANKS).defaultBlockState() : null;
                if (!shell && ly > deck - 1.1) return Blocks.SPRUCE_PLANKS.defaultBlockState();
                if (lx > 40.5 && ly > deck - 5 && ly < deck - 2 && Math.floorMod((int) Math.floor(lz), 3) != 0) return Blocks.OCHRE_FROGLIGHT.defaultBlockState();
                if (ly > deck - 3.2 && ly < deck - 1.6) return Math.floorMod((int) Math.floor(lx), 6) == 0 && shell ? Blocks.OCHRE_FROGLIGHT.defaultBlockState() : Blocks.WHITE_TERRACOTTA.defaultBlockState();
                return (ly < 2.4 ? Blocks.OXIDIZED_COPPER : Blocks.DARK_OAK_PLANKS).defaultBlockState();
            }
        }
        // Bowsprit.
        if (lx < -40 && lx > -62 && Math.hypot(lz, ly - (11 + (-40 - lx) * 0.42)) < 0.9) return Blocks.SPRUCE_LOG.defaultBlockState();
        // The brick try-works and the cabin.
        if (lx > -14 && lx < -8 && az < 2.6 && ly > 8 && ly < 11.5) return Blocks.BRICKS.defaultBlockState();
        if (lx > 29 && lx < 38 && az < 4 && ly > 10 && ly < 15) return (ly > 14 ? Blocks.SNOW_BLOCK : ly > 12 && ly < 13.6 && Math.floorMod((int) lx, 3) == 0 ? Blocks.OCHRE_FROGLIGHT : Blocks.WHITE_TERRACOTTA).defaultBlockState();
        for (double[] mast : MASTS) {
            double high = mast[1], d = Math.hypot(lx - mast[0], lz);
            if (ly > 7 && ly < high && d < (ly < high * 0.6 ? 1.15 : 0.75)) return Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
            // Yards with sails tied up under them, white with snow.
            for (int k = 0; k < 3; k++) {
                double at = high * (0.45 + 0.2 * k), arm = 13 - 3.2 * k;
                if (az > arm) continue;
                double r = Math.hypot(lx - mast[0] + 0.8, ly - at);
                if (r < 0.75) return Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
                if (az < arm - 1 && Math.hypot(lx - mast[0] + 0.8, ly - at + 1.2) < 1.0 + 0.3 * Math.cos(lz * 1.4)) return Blocks.WHITE_WOOL.defaultBlockState();
            }
        }
        return null;
    }

    // ---- Trees and light

    private static void trees(Sculpt s, Land land) {
        List<int[]> trees = new ArrayList<>();
        for (int x = -150; x <= 150; x += 3) for (int z = -150; z <= 150; z += 3) {
            int y = land.top(x, z);
            double r = Math.hypot(x, z);
            if (y < 66 || r < 100 || z > 40 && r < 128 && s.roll(x, 1, z, 68) < 0.6 || land.kept(x, z) != 0 || taken(x, z, 3) || land.relief(x, z, 1) > 3) continue;
            boolean wood = r > 134 || x < -100 && z < 40;
            if (Math.hypot(x - HarborLand.HEAD_X, z - HarborLand.HEAD_Z) < 64 || s.roll(x, y, z, 67) > (wood ? 0.42 : 0.05)) continue;
            boolean near = false;
            for (int[] t : trees) near |= Math.hypot(t[0] - x, t[1] - z) < 5.5;
            if (near) continue;
            trees.add(new int[] {x, z});
            Frost.spruce(s, x, y + 1, z, 8 + (int) (s.roll(x, y, z, 71) * 7));
        }
    }

    private static void lamps(Sculpt s, Land land) {
        for (double[][] road : new double[][][] {HarborLand.MAIN, HarborLand.FRONT, HarborLand.HIGH, HarborLand.WEST_LANE, HarborLand.EAST_LANE, HarborLand.HOTEL_LANE}) {
            double carry = 4;
            int side = 1;
            for (int i = 0; i + 1 < road.length; i++) {
                double dx = road[i + 1][0] - road[i][0], dz = road[i + 1][1] - road[i][1], len = Math.hypot(dx, dz), d = carry;
                for (; d < len; d += 9, side = -side) {
                    int x = (int) Math.round(road[i][0] + dx * d / len - dz / len * 4.4 * side), z = (int) Math.round(road[i][1] + dz * d / len + dx / len * 4.4 * side), y = land.top(x, z);
                    if (y == Land.NONE || taken(x, z, -1) || !s.v.isAir(x, y + 1, z)) continue;
                    s.set(x, y + 1, z, Blocks.COBBLESTONE_WALL);
                    s.set(x, y + 2, z, Blocks.DARK_OAK_FENCE);
                    s.set(x, y + 3, z, Blocks.DARK_OAK_FENCE);
                    s.set(x, y + 4, z, Blocks.LANTERN);
                }
                carry = d - len;
            }
        }
    }
}
