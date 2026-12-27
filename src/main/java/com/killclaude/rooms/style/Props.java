package com.killclaude.rooms.style;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** Small hand-made things for the branches of Onboarding (STORY §5e). None of them does anything, and none looks as if it might. */
public final class Props {
    private Props() {}

    /** The colours toys are painted: soft yellow, green, soft pink. */
    public static final Block[] PAINT = {Blocks.BAMBOO_PLANKS, Blocks.LIME_CONCRETE, Blocks.CHERRY_PLANKS};

    private static BlockState log(Block block, Direction.Axis axis) {
        return block.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    // ---- Anywhere ---------------------------------------------------------------------------------

    /** A lamp on a wooden post with a little roof. */
    public static void lampPost(Sculpt s, int x, int y, int z, int height) {
        s.set(x, y, z, s.look.foot);
        for (int i = 1; i < height; i++) s.set(x, y + i, z, Blocks.SPRUCE_FENCE);
        s.set(x, y + height, z, s.look.light);
        s.set(x, y + height + 1, z, slab(s.look.slab, false));
    }

    /** A lantern on a chain, where the ceiling is above. */
    public static void lantern(Sculpt s, int x, int y, int z) {
        s.set(x, y, z, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        for (int up = y + 1; up < y + 40 && s.v.isAir(x, up, z); up++) s.set(x, up, z, Blocks.CHAIN);
    }

    /** A seat for {@code width}, its back to {@code faces}' other side. */
    public static void bench(Sculpt s, int x, int y, int z, Direction faces, int width) {
        Direction right = faces.getCounterClockWise();
        for (int w = 0; w < width; w++) {
            s.set(x + right.getStepX() * w, y, z + right.getStepZ() * w, stairs(s.look.step, faces.getOpposite(), false));
        }
    }

    /** A bed of flowers in one or two colours, with a low rim. */
    public static void flowerBed(Sculpt s, int x0, int y, int z0, int x1, int z1, Block a, Block b) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean rim = x == x0 || x == x1 || z == z0 || z == z1;
                s.set(x, y, z, rim ? s.look.frame : Blocks.MOSS_BLOCK.defaultBlockState());
                if (!rim) s.set(x, y + 1, z, s.roll(x, y, z, 62) < 0.7 ? a : b);
            }
        }
    }

    /** Little flags on a line between two points. */
    public static void bunting(Sculpt s, Vec3 a, Vec3 b, double sag) {
        Block[] flags = {Blocks.YELLOW_WOOL, Blocks.WHITE_WOOL, Blocks.PINK_WOOL, Blocks.WHITE_WOOL, Blocks.LIME_WOOL, Blocks.WHITE_WOOL};
        int steps = (int) (a.distanceTo(b));
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            int x = (int) Math.floor(a.x + (b.x - a.x) * t), y = (int) Math.floor(a.y + (b.y - a.y) * t - sag * 4 * t * (1 - t)), z = (int) Math.floor(a.z + (b.z - a.z) * t);
            if (s.v.isAir(x, y, z)) s.set(x, y, z, i % 2 == 0 ? flags[i / 2 % 6].defaultBlockState() : slab(Blocks.BIRCH_SLAB, true));
        }
    }

    /**
     * A trace of the renovation (STORY §3): scaffolding up a wall, a gray slab over what was there, one cold lamp, and a
     * work order pinned to it.
     */
    public static void renovation(Sculpt s, int x, int y, int z, Direction faces, String order) {
        Direction right = faces.getCounterClockWise(), in = faces.getOpposite();
        for (int w = 0; w < 4; w++) {
            for (int h = 0; h < 5; h++) {
                int px = x + right.getStepX() * w, pz = z + right.getStepZ() * w;
                // The wall behind, painted over with a hard edge.
                if (s.v.isFull(px + in.getStepX(), y + h, pz + in.getStepZ())) s.set(px + in.getStepX(), y + h, pz + in.getStepZ(), Blocks.GRAY_CONCRETE);
                if (w == 3 && h < 4) s.set(px, y + h, pz, Blocks.SCAFFOLDING.defaultBlockState().setValue(BlockStateProperties.STABILITY_DISTANCE, 0));
            }
        }
        s.set(x + right.getStepX() + in.getStepX(), y + 3, z + right.getStepZ() + in.getStepZ(), Blocks.SEA_LANTERN);
        s.workOrder(x + right.getStepX() + faces.getStepX(), y, z + right.getStepZ() + faces.getStepZ(), order);
    }

    // ---- Moving Parts -----------------------------------------------------------------------------

    /** A round clock flat in a wall, seen from {@code faces}. */
    public static void clock(Sculpt s, int x, int y, int z, Direction faces, int r) {
        Direction right = faces.getCounterClockWise();
        for (int w = -r; w <= r; w++) {
            for (int h = -r; h <= r; h++) {
                double d = Math.hypot(w, h);
                if (d > r + 0.4) continue;
                BlockState state = d > r - 0.7 ? s.look.rim.at(x, y, z, s.seed, 0) : Blocks.WHITE_CONCRETE.defaultBlockState();
                if (w == 0 && h == 0) state = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
                // Nine o'clock, a good time to start.
                else if (h == 0 && w < 0 && -w <= r / 2 || w == 0 && h > 0 && h < r - 1) state = Blocks.BLACK_CONCRETE.defaultBlockState();
                else if (d <= r - 0.7 && (w == 0 || h == 0) && Math.abs(d - r + 1) < 0.5) state = s.look.light;
                s.set(x + right.getStepX() * w, y + h, z + right.getStepZ() * w, state);
            }
        }
    }

    /** A signal with a lamp and an arm. */
    public static void signal(Sculpt s, int x, int y, int z, Direction arm, int height) {
        s.set(x, y, z, s.look.foot);
        for (int i = 1; i < height; i++) s.set(x, y + i, z, Blocks.DARK_OAK_FENCE);
        s.set(x, y + height, z, s.look.light);
        s.set(x, y + height + 1, z, slab(Blocks.SPRUCE_SLAB, false));
        for (int i = 1; i <= 3; i++) {
            s.set(x + arm.getStepX() * i, y + height - 1, z + arm.getStepZ() * i, i == 2 ? Blocks.WHITE_CONCRETE : Blocks.YELLOW_CONCRETE);
        }
    }

    /** A brick viaduct along z with a track on it, its deck at {@code y}. {@code gone} is where it has fallen in. */
    public static void viaduct(Sculpt s, int x, int y, int z0, int z1, int bottom, int gone) {
        for (int z = z0; z <= z1; z++) {
            if (Math.abs(z - gone) < 3 + s.roll(x, 0, z, 63) * 2) continue;
            int u = Math.floorMod(z - z0, 10) - 5;
            for (int w = -2; w <= 2; w++) {
                s.set(x + w, y, z, Math.abs(w) == 2 ? Blocks.BRICKS : Blocks.COBBLESTONE);
                s.set(x + w, y - 1, z, Blocks.BRICKS);
                int arch = (int) Math.round(Math.sqrt(Math.max(0, 16 - u * u)));
                for (int d = y - 2; d >= bottom; d--) if (Math.abs(u) >= 4 || d > y - 7 + arch) s.set(x + w, d, z, Blocks.BRICKS);
            }
            s.set(x, y, z, Blocks.SPRUCE_PLANKS);
            s.set(x, y + 1, z, Blocks.RAIL);
        }
    }

    /** Trunks and cases, left by someone who will be back. */
    public static void luggage(Sculpt s, int x, int y, int z) {
        s.set(x, y, z, log(Blocks.STRIPPED_JUNGLE_WOOD, Direction.Axis.X));
        s.set(x + 1, y, z, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        s.set(x, y + 1, z, slab(Blocks.JUNGLE_SLAB, false));
        s.set(x + 1, y, z + 1, slab(Blocks.DARK_OAK_SLAB, false));
    }

    /** A small tank engine, side on, its nose towards {@code nose}. Seven long. */
    public static void engine(Sculpt s, int x, int y, int z, Direction nose) {
        Direction side = nose.getClockWise();
        for (int l = -3; l <= 3; l++) {
            for (int w = -1; w <= 1; w++) {
                int px = x + nose.getStepX() * l + side.getStepX() * w, pz = z + nose.getStepZ() * l + side.getStepZ() * w;
                s.set(px, y, pz, w == 0 ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : l % 2 == 0 ? Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, side.getAxis()) : slab(Blocks.POLISHED_DEEPSLATE_SLAB, true));
                if (l <= -1) {
                    boolean open = l == -2 && w != 0;
                    s.set(px, y + 1, pz, Blocks.TERRACOTTA);
                    s.set(px, y + 2, pz, open ? Sculpt.AIR : w == 0 && l == -2 ? Sculpt.AIR : Blocks.TERRACOTTA.defaultBlockState());
                    s.set(px, y + 3, pz, open ? Sculpt.AIR : w == 0 && l == -2 ? Sculpt.AIR : Blocks.SMOOTH_SANDSTONE.defaultBlockState());
                    s.set(px, y + 4, pz, slab(Blocks.BIRCH_SLAB, false));
                } else {
                    s.set(px, y + 1, pz, l == 3 && w == 0 ? s.look.light : Blocks.SMOOTH_SANDSTONE.defaultBlockState());
                    s.set(px, y + 2, pz, w == 0 ? Blocks.SMOOTH_SANDSTONE.defaultBlockState() : slab(Blocks.SMOOTH_SANDSTONE_SLAB, false));
                }
            }
        }
        s.box(x + nose.getStepX() * 2, y + 3, z + nose.getStepZ() * 2, x + nose.getStepX() * 2, y + 4, z + nose.getStepZ() * 2, Blocks.WAXED_COPPER_BLOCK);
        s.set(x + nose.getStepX(), y + 3, z + nose.getStepZ(), slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
    }

    // ---- Containment ------------------------------------------------------------------------------

    /** A cube of a toy block, {@code size} on a side: wooden edges, painted faces. */
    public static void toyBlock(Sculpt s, int x, int y, int z, int size, Block paint) {
        int n = size - 1;
        for (int i = 0; i <= n; i++) for (int j = 0; j <= n; j++) for (int k = 0; k <= n; k++) {
            int edges = (i == 0 || i == n ? 1 : 0) + (j == 0 || j == n ? 1 : 0) + (k == 0 || k == n ? 1 : 0);
            s.set(x + i, y + j, z + k, size > 2 && edges >= 2 ? Blocks.BIRCH_PLANKS : paint);
        }
    }

    /** A free-standing tower of toy blocks, two by two: something heavy runs into these. */
    public static void toyPost(Sculpt s, int x, int y, int z, int height, int first) {
        for (int h = 0; h < height; h++) {
            s.box(x, y + h, z, x + 1, y + h, z + 1, h % 3 == 2 ? Blocks.WHITE_CONCRETE : PAINT[first % 3]);
        }
        s.box(x, y + height, z, x + 1, y + height, z + 1, slab(Blocks.BIRCH_SLAB, false));
    }

    /** Numbered squares nobody has worn out yet, going along {@code way}. */
    public static void hopscotch(Sculpt s, int x, int y, int z, Direction way) {
        Direction right = way.getClockWise();
        for (int i = 0; i < 8; i++) {
            boolean two = i % 3 == 2;
            for (int w = two ? -1 : 0; w <= (two ? 1 : 0); w += 2) {
                s.set(x + way.getStepX() * i + right.getStepX() * w, y, z + way.getStepZ() * i + right.getStepZ() * w, i % 2 == 0 ? Blocks.YELLOW_TERRACOTTA : Blocks.PINK_TERRACOTTA);
            }
        }
    }

    // ---- Load Test --------------------------------------------------------------------------------

    /** Barrels stacked against something, never crate-shaped: crates are what you push. */
    public static void barrels(Sculpt s, int x, int y, int z, Direction along) {
        for (int i = 0; i < 3; i++) {
            int px = x + along.getStepX() * i, pz = z + along.getStepZ() * i;
            s.set(px, y, pz, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
            if (i == 1) s.set(px, y + 1, pz, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, along.getClockWise()));
        }
    }

    /** One roof truss across x: a tie, a king post and two struts, under a gable with its eaves at {@code y}. */
    public static void truss(Sculpt s, int x0, int x1, int y, int ridge, int z) {
        BlockState tie = log(Blocks.STRIPPED_SPRUCE_WOOD, Direction.Axis.X);
        int c = (x0 + x1) / 2;
        for (int x = x0; x <= x1; x++) if (s.v.isAir(x, y, z)) s.set(x, y, z, tie);
        for (int up = y + 1; up <= ridge && s.v.isAir(c, up, z); up++) s.set(c, up, z, Blocks.STRIPPED_SPRUCE_WOOD);
        for (int i = 1; i < 6; i++) {
            for (int side = -1; side <= 1; side += 2) if (s.v.isAir(c + side * i, y + i, z)) s.set(c + side * i, y + i, z, Blocks.STRIPPED_SPRUCE_WOOD);
        }
        s.set(c, y - 1, z, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
    }

    /** A net of sacks hanging on a rope. */
    public static void slungLoad(Sculpt s, int x, int y, int z) {
        s.box(x, y, z, x + 1, y + 1, z + 1, Blocks.HAY_BLOCK);
        s.set(x, y + 2, z, Blocks.SPRUCE_FENCE);
        for (int up = y + 3; up < y + 40 && s.v.isAir(x, up, z); up++) s.set(x, up, z, Blocks.CHAIN);
    }

    // ---- Line of Sight ----------------------------------------------------------------------------

    /** A brass telescope on a tripod, tilted up and pointing along {@code to}. */
    public static void telescope(Sculpt s, int x, int y, int z, Direction to) {
        s.set(x, y, z, Blocks.DARK_OAK_FENCE);
        s.set(x, y + 1, z, Blocks.DARK_OAK_FENCE);
        for (int i = -1; i <= 3; i++) {
            int px = x + to.getStepX() * i, pz = z + to.getStepZ() * i, h = y + 2 + (i + 1) / 2;
            s.set(px, h, pz, i == 3 ? s.look.light : i == -1 ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : Blocks.WAXED_COPPER_BLOCK.defaultBlockState());
        }
    }

    /** Rings round a glowing middle, hanging or standing. */
    public static void armillary(Sculpt s, double cx, double cy, double cz, double r) {
        Mix brass = Mix.of(Blocks.WAXED_COPPER_BLOCK);
        s.fillAir(Sdf.torus(cx, cy, cz, r, 0.55), brass);
        s.fillAir(Sdf.of(new double[] {cx - r - 1, cy - r - 1, cz - r - 1, cx + r + 1, cy + r + 1, cz + r + 1},
                (x, y, z) -> Math.hypot(Math.hypot(x - cx, y - cy) - r, z - cz) - 0.55), Mix.of(Blocks.STRIPPED_DARK_OAK_WOOD));
        s.fillAir(Sdf.of(new double[] {cx - r - 1, cy - r - 1, cz - r - 1, cx + r + 1, cy + r + 1, cz + r + 1},
                (x, y, z) -> Math.hypot(Math.hypot(z - cz, y - cy) - r, x - cx) - 0.55), brass);
        s.fillAir(Sdf.sphere(cx, cy, cz, Math.max(0.9, r * 0.35)), Mix.of(s.look.light));
    }

    /** Cloud lying in the bottom of a drop: white glass over light, in slow swells. */
    public static void cloud(Sculpt s, Sdf hall, int bottom) {
        double[] b = hall.bounds();
        double mid = (b[1] + b[4]) / 2;
        for (int x = (int) Math.floor(b[0]); x <= b[3]; x++) {
            for (int z = (int) Math.floor(b[2]); z <= b[5]; z++) {
                if (hall.at(x + 0.5, mid, z + 0.5) > 1) continue;
                double swell = 2.5 + Space.wave(s.seed + 13, x, 0, z, 8) * 2.4 + Space.wave(s.seed + 14, x, 0, z, 3.5);
                int top = bottom + Math.max(0, (int) Math.round(swell));
                for (int y = bottom; y <= top; y++) {
                    if (hall.at(x + 0.5, mid, z + 0.5) <= 0 || s.v.isAir(x, y, z)) {
                        s.set(x, y, z, y == top && y > bottom ? Blocks.WHITE_STAINED_GLASS : s.roll(x, y, z, 91) < 0.12 ? Blocks.OCHRE_FROGLIGHT : Blocks.WHITE_WOOL);
                    }
                }
            }
        }
    }

    // ---- Buildings ----------------------------------------------------------------

    /** A striped awning sloping out from a wall. {@code width} to each side of (x, y, z), {@code out} blocks deep. */
    public static void awning(Sculpt s, int x, int y, int z, Direction faces, int width, int out, Block stripe) {
        Direction right = faces.getCounterClockWise();
        for (int w = -width; w <= width; w++) {
            Block colour = Math.floorMod(w, 4) < 2 ? stripe : Blocks.WHITE_CONCRETE;
            for (int d = 0; d < out; d++) {
                s.set(x + right.getStepX() * w + faces.getStepX() * d, y - d / 2, z + right.getStepZ() * w + faces.getStepZ() * d, colour);
            }
            // The scalloped hem.
            if (Math.floorMod(w, 2) == 0) s.set(x + right.getStepX() * w + faces.getStepX() * (out - 1), y - (out - 1) / 2 - 1, z + right.getStepZ() * w + faces.getStepZ() * (out - 1), colour);
        }
    }

    /** The crown of a flower the size of a house: petals you can stand in. {@code top} is where you stand. */
    public static void flowerCrown(Sculpt s, int x, int z, int top, double r, Block petal, Block inner) {
        double cx = x + 0.5, cz = z + 0.5;
        // Eight petals: narrow at the heart, wide at the middle, curling up at the tips.
        for (int px = (int) (x - r - 2); px <= x + r + 2; px++) {
            for (int pz = (int) (z - r - 2); pz <= z + r + 2; pz++) {
                double dx = px + 0.5 - cx, dz = pz + 0.5 - cz, d = Math.hypot(dx, dz), a = Math.atan2(dz, dx) / (Math.PI * 2) * 8;
                double off = Math.abs(a - Math.round(a)) * 2, reach = r * (1 - 0.32 * Math.pow(off, 3));
                if (d > reach) continue;
                int lift = (int) Math.round(Math.max(0, d - r * 0.62) * 0.75);
                Block block = d < 2.6 ? Blocks.OCHRE_FROGLIGHT : d < 4 ? Blocks.YELLOW_CONCRETE : off < 0.16 || d < r * 0.55 ? inner : petal;
                s.set(px, top - 1 + lift, pz, block);
                if (lift > 0) s.set(px, top - 2 + lift, pz, block);
            }
        }
    }

    /** A leaf to stand on, growing out from a stem at an angle. */
    public static void leaf(Sculpt s, double cx, double cz, double degrees, double from, double length, int feet) {
        leaf(s, cx, cz, degrees, from, length, feet, 1.9, Blocks.MOSS_BLOCK);
        leafRib(s, cx, cz, degrees, from, length, feet, Blocks.LIME_TERRACOTTA);
    }

    /** Only the line down its middle. */
    public static void leafRib(Sculpt s, double cx, double cz, double degrees, double from, double length, int feet, Block block) {
        leaf(s, cx, cz, degrees, from, length, feet, 0.6, block);
    }

    private static void leaf(Sculpt s, double cx, double cz, double degrees, double from, double length, int feet, double wide, Block block) {
        double a = Math.toRadians(degrees), ux = Math.cos(a), uz = Math.sin(a);
        for (int x = (int) (cx - from - length - 1); x <= cx + from + length + 1; x++) {
            for (int z = (int) (cz - from - length - 1); z <= cz + from + length + 1; z++) {
                double dx = x + 0.5 - cx, dz = z + 0.5 - cz, along = dx * ux + dz * uz - from, side = Math.abs(dz * ux - dx * uz);
                double edge = 1.9 * Math.sqrt(Math.max(0, Math.sin(Math.PI * Math.min(1, (along + 0.6) / (length + 0.6)))));
                if (along < 0 || along > length || side > edge || side >= wide) continue;
                s.set(x, feet - 1, z, block);
            }
        }
    }
}
