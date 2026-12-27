package com.killclaude.rooms.style;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import java.util.function.DoubleUnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.ScaffoldingBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * How buildings look in layer 1's garden (docs/STORY.md §5a): cream walls, birch trim, terracotta roofs with deep
 * eaves, round windows with a birch lattice, pillars with a wide foot and a flared top. The last section is the
 * renovation: what somebody else did to them (§3).
 */
public final class Cottage {
    private Cottage() {}

    // ---- Palette ----------------------------------------------------------------------------

    /** One clean cream. Patches turn to dirt from across the lake. */
    public static final Mix WALL = Mix.of(Blocks.SMOOTH_SANDSTONE);
    /** The course a wall stands on. */
    public static final Mix FOOT = Mix.of(Blocks.CUT_SANDSTONE);
    /** Roof tiles, in courses that follow the height. */
    public static final Mix TILES = (x, y, z, seed, depth) -> (Noise.at(seed + 17, x / 3.0, y / 2.0, z / 3.0) > 0.66 ? Blocks.BRICKS : Blocks.TERRACOTTA).defaultBlockState();
    public static final Mix FLOOR = (x, y, z, seed, depth) -> (Math.floorMod(x + z, 8) == 0 || Math.floorMod(x - z, 8) == 0 ? Blocks.STRIPPED_BIRCH_WOOD : Blocks.BIRCH_PLANKS).defaultBlockState();
    public static final Mix PAVING = Mix.patches(Blocks.SMOOTH_SANDSTONE, 4, Blocks.CUT_SANDSTONE, 2, Blocks.MUD_BRICKS, 1);
    public static final BlockState TRIM = Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState();
    public static final BlockState GLOW = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
    public static final BlockState HANGING = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);

    public static BlockState leaves(Block block) {
        return block.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    // ---- Round walls ------------------------------------------------------------------------

    /** A round wall whose outer radius changes with height, {@code thick} blocks deep, with the inside emptied. */
    public static void drum(Sculpt s, double cx, double cz, int y0, int y1, double maxR, DoubleUnaryOperator radius, double thick, Mix wall) {
        Sdf inner = Sdf.lathe(cx, cz, maxR, y0, y1, y -> radius.applyAsDouble(y) - thick);
        s.fill(Sdf.lathe(cx, cz, maxR, y0, y1, radius).cut(inner), wall);
        s.carve(inner);
    }

    /** A flat ring from r0 to r1 on one layer. */
    public static void ring(Sculpt s, double cx, double cz, double r0, double r1, int y, Mix mix) {
        int n = (int) Math.ceil(r1);
        for (int x = (int) Math.floor(cx - n); x <= cx + n; x++) {
            for (int z = (int) Math.floor(cz - n); z <= cz + n; z++) {
                double d = Math.hypot(x + 0.5 - cx, z + 0.5 - cz);
                if (d >= r0 && d <= r1) s.set(x, y, z, mix);
            }
        }
    }

    /** What {@link #porthole} asks of a wall cell: how far along the wall and how far up from the window's middle. */
    private interface Cell {
        void at(int x, int y, int z, double across, double up);
    }

    private static void unroll(double cx, double cz, double angle, double r0, double r1, double cy, double half, Cell cell) {
        double mid = (r0 + r1) / 2;
        int n = (int) Math.ceil(r1);
        for (int x = (int) Math.floor(cx - n); x <= cx + n; x++) {
            for (int z = (int) Math.floor(cz - n); z <= cz + n; z++) {
                double dx = x + 0.5 - cx, dz = z + 0.5 - cz, d = Math.hypot(dx, dz);
                if (d < r0 || d > r1) continue;
                double a = Math.atan2(dz, dx) - angle;
                a -= Math.PI * 2 * Math.round(a / (Math.PI * 2));
                if (Math.abs(a * mid) > half) continue;
                for (int y = (int) Math.floor(cy - half); y <= cy + half; y++) cell.at(x, y, z, a * mid, y + 0.5 - cy);
            }
        }
    }

    /** A round window in a round wall that lies between r0 and r1 from the middle: birch frame, glass, a birch cross in it. */
    public static void porthole(Sculpt s, double cx, double cz, double angle, double r0, double r1, double cy, double r) {
        unroll(cx, cz, angle, r0, r1, cy, r + 1.4, (x, y, z, across, up) -> {
            double d = Math.hypot(across, up);
            if (d > r + 1.1 || s.v.isAir(x, y, z)) return;
            boolean lattice = r > 1.6 && (Math.abs(across) < 0.5 || Math.abs(up) < 0.5);
            s.set(x, y, z, d > r ? TRIM : lattice ? Blocks.BIRCH_PLANKS.defaultBlockState() : Blocks.WHITE_STAINED_GLASS.defaultBlockState());
        });
    }

    /** An open arch in a round wall: {@code half} wide to each side, straight up to {@code rise}, then round. Birch all along it. */
    public static void archway(Sculpt s, double cx, double cz, double angle, double r0, double r1, int feet, double half, double rise) {
        unroll(cx, cz, angle, r0, r1, feet + rise, Math.max(rise, half) + 2, (x, y, z, across, up) -> {
            if (y < feet) return;
            double d = up <= 0 ? Math.abs(across) : Math.hypot(across, up);
            if (d <= half) s.set(x, y, z, Sculpt.AIR);
            else if (d <= half + 1.1 && !s.v.isAir(x, y, z)) s.set(x, y, z, TRIM);
        });
    }

    // ---- Roofs ------------------------------------------------------------------------------

    /** How high a roof is, by how far in from its eave. */
    public static DoubleUnaryOperator slope(double run, double rise, double curve) {
        return in -> rise * Math.pow(Math.min(1, Math.max(0, in / run)), curve);
    }

    /**
     * A tiled roof over any plan. {@code plan} is negative inside; its sides are read at one height, so pass something
     * upright. Tiles are one layer deep and follow {@code rise} in half steps; the eave hangs on a birch board.
     */
    public static void roof(Sculpt s, Sdf plan, int y0, DoubleUnaryOperator rise) {
        double[] b = plan.bounds();
        double at = (b[1] + b[4]) / 2;
        for (int x = (int) Math.floor(b[0]); x < b[3]; x++) {
            for (int z = (int) Math.floor(b[2]); z < b[5]; z++) {
                double in = -plan.at(x + 0.5, at, z + 0.5);
                if (in < 0) continue;
                double h = y0 + rise.applyAsDouble(in);
                int top = (int) Math.floor(h), low = Math.min(top, (int) Math.floor(y0 + rise.applyAsDouble(Math.max(0, in - 1.45))));
                for (int y = low; y <= top; y++) s.set(x, y, z, TILES);
                if (h - top >= 0.5) s.set(x, top + 1, z, Sculpt.slab(Blocks.BRICK_SLAB, false));
                if (in < 1.3) s.set(x, y0 - 1, z, Sculpt.slab(Blocks.BIRCH_SLAB, true));
            }
        }
    }

    // ---- Pieces -----------------------------------------------------------------------------

    /** The layer's pillar: a wide foot, a slim round shaft, a flared top that carries {@code y + height}. */
    public static void pillar(Sculpt s, int x, int y, int z, int height) {
        s.set(x, y, z, Blocks.CUT_SANDSTONE);
        for (int i = 1; i < height; i++) s.set(x, y + i, z, i == height - 1 ? TRIM : Blocks.STRIPPED_BIRCH_LOG.defaultBlockState());
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int px = x + d.getStepX(), pz = z + d.getStepZ();
            if (s.v.isAir(px, y, pz)) s.set(px, y, pz, Sculpt.stairs(Blocks.SMOOTH_SANDSTONE_STAIRS, d.getOpposite(), false));
            if (s.v.isAir(px, y + height - 1, pz)) s.set(px, y + height - 1, pz, Sculpt.stairs(Blocks.BIRCH_STAIRS, d.getOpposite(), true));
        }
    }

    /** A lantern on {@code chain} links under whatever is above (x, y, z). */
    public static void hang(Sculpt s, int x, int y, int z, int chain) {
        for (int i = 0; i < chain; i++) s.set(x, y - i, z, Blocks.CHAIN);
        s.set(x, y - chain, z, HANGING);
    }

    /** A bench two wide, its back away from where it {@code faces}. */
    public static void bench(Sculpt s, int x, int y, int z, Direction faces) {
        Direction side = faces.getClockWise();
        for (int i = 0; i < 2; i++) s.set(x + side.getStepX() * i, y, z + side.getStepZ() * i, Sculpt.stairs(Blocks.BIRCH_STAIRS, faces.getOpposite(), false));
        for (int i : new int[] {-1, 2}) {
            s.set(x + side.getStepX() * i, y, z + side.getStepZ() * i,
                    Sculpt.facing(Blocks.BIRCH_TRAPDOOR, i < 0 ? side.getOpposite() : side).setValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN, true));
        }
    }

    /** A tidy bed of one flower. The ground block is at {@code y}. */
    public static void bed(Sculpt s, int x0, int y, int z0, int x1, int z1, Block flower) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean rim = x == x0 || x == x1 || z == z0 || z == z1;
                s.set(x, y, z, Blocks.MOSS_BLOCK);
                s.set(x, y + 1, z, rim ? Sculpt.slab(Blocks.SMOOTH_SANDSTONE_SLAB, false) : flower.defaultBlockState());
            }
        }
    }

    /** Turns the bare ground a building left over into the lawn around it: moss and grass, with one kind of flower in drifts. Paths stay. */
    public static void lawn(Sculpt s, int cx, int cz, int r, int y, Block flower) {
        for (int x = cx - r - 1; x <= cx + r + 1; x++) {
            for (int z = cz - r - 1; z <= cz + r + 1; z++) {
                BlockState ground = s.v.at(x, y, z);
                boolean rough = ground.is(Blocks.COARSE_DIRT) || ground.is(Blocks.ROOTED_DIRT) || ground.is(Blocks.MOSS_BLOCK) || ground.is(Blocks.GRASS_BLOCK);
                if (Math.hypot(x - cx, z - cz) > r + 0.5 || !rough || !s.v.isAir(x, y + 1, z)) continue;
                s.set(x, y, z, Garden.GROUND);
                double k = s.roll(x, y, z, 71), drift = Noise.at(s.seed + 72, x / 4.0, 0, z / 4.0);
                if (drift > 0.62 && k < 0.6) s.set(x, y + 1, z, flower);
                else if (k < 0.22) s.set(x, y + 1, z, Blocks.SHORT_GRASS);
                else if (k > 0.97) s.set(x, y + 1, z, Blocks.FERN);
            }
        }
    }

    // ---- The renovation (STORY §3) ----------------------------------------------------------

    /** A flat gray box, darker at its edges and a little unfinished on top: nothing here was gray before. */
    public static void slab(Sculpt s, int x0, int y0, int z0, int x1, int y1, int z1) {
        s.box(x0, y0, z0, x1, y1, z1, (x, y, z, seed, depth) -> {
            int edges = (x == x0 || x == x1 ? 1 : 0) + (y == y0 || y == y1 ? 1 : 0) + (z == z0 || z == z1 ? 1 : 0);
            boolean raw = y == y1 && y1 - y0 > 3 && Mix.unit(Mix.hash(seed ^ 311, x, y, z)) < 0.45;
            return (raw ? Blocks.TUFF_BRICKS : edges >= 2 && y1 - y0 > 3 ? Blocks.GRAY_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE).defaultBlockState();
        });
    }

    /** Scaffolding, a full stack of it, on a block of its own where the ground would not hold it: a slab or leaves let it fall. */
    public static void scaffold(Sculpt s, int x0, int y0, int z0, int x1, int y1, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                if (!s.v.at(x, y0 - 1, z).isFaceSturdy(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.UP)) s.set(x, y0 - 1, z, Blocks.STRIPPED_SPRUCE_LOG);
            }
        }
        s.box(x0, y0, z0, x1, y1, z1, Blocks.SCAFFOLDING.defaultBlockState().setValue(ScaffoldingBlock.DISTANCE, 0));
    }

    /** A work order (ROOM_KIT §4c) in front of the wall behind {@code x, y, z}. */
    public static void workOrder(Sculpt s, int x, int y, int z, Direction faces, String key) {
        s.workOrder(x + faces.getStepX(), y - 1, z + faces.getStepZ(), "killclaude.sign.order." + key);
    }
}
