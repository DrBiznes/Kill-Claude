package com.killclaude.rooms.style;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PinkPetalsBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

/**
 * The outdoor look of layer 1, "somewhere nice for a first day" (docs/STORY.md §5a): moss lawns, warm pale
 * cliffs, packed paths with birch steps, cherry and birch. Every block choice for the land is in this
 * file, so another theme is an edit here and not in the level.
 */
public final class Garden {
    private Garden() {}

    // ---- Palette ----------------------------------------------------------------------------

    public static final Mix GROUND = Mix.patches(Blocks.MOSS_BLOCK, 5, Blocks.GRASS_BLOCK, 5, Blocks.MOSS_BLOCK, 3);
    public static final Mix SOIL = Mix.patches(Blocks.ROOTED_DIRT, 3, Blocks.PACKED_MUD, 1);
    public static final Mix LEDGE = Mix.patches(Blocks.MOSS_BLOCK, 5, Blocks.GRASS_BLOCK, 2);
    public static final Mix SHORE = Mix.patches(Blocks.SMOOTH_SANDSTONE, 3, Blocks.CALCITE, 2, Blocks.MOSS_BLOCK, 2);
    public static final Mix STREAM_BED = Mix.patches(Blocks.CALCITE, 3, Blocks.SMOOTH_SANDSTONE, 3, Blocks.CLAY, 1, Blocks.MOSS_BLOCK, 1);
    public static final Mix PATH = Mix.patches(Blocks.PACKED_MUD, 5, Blocks.MUD_BRICKS, 3, Blocks.PACKED_MUD, 3);
    /** A pale kerb, overgrown here and there: a road has to show from the next shelf up. */
    public static final Mix PATH_EDGE = Mix.patches(Blocks.SMOOTH_SANDSTONE, 4, Blocks.CUT_SANDSTONE, 3, Blocks.MOSS_BLOCK, 1);
    /** Bare ground where a building will stand, so it is plain in the world what is still free. */
    public static final Mix PLOT = Mix.patches(Blocks.MOSS_BLOCK, 4, Blocks.COARSE_DIRT, 1, Blocks.GRASS_BLOCK, 4, Blocks.ROOTED_DIRT, 1);

    /**
     * Pale rock in wide level beds that dip across the island, with a thin warm seam between them, going darker
     * down by the clouds. The beds are clean; nothing is sprinkled in, which reads as dirt from afar.
     */
    public static final Mix ROCK = (x, y, z, seed, depth) -> {
        double w = y + (Noise.at(701, x / 30.0, 0, z / 30.0) - 0.5) * 10 + (Noise.at(702, x / 7.0, y / 5.0, z / 7.0) - 0.5) * 1.6;
        double low = Noise.step(34, 6, y + (Noise.at(703, x / 9.0, y / 9.0, z / 9.0) - 0.5) * 16);
        double fade = Mix.unit(Mix.hash(seed, x, y, z)) * 0.25 + low;
        if (fade > 1) return Blocks.TUFF.defaultBlockState();
        double bed = Math.floorMod((long) Math.floor(w), 34);
        Block b = bed < 12 ? Blocks.CALCITE : bed < 13 ? Blocks.TERRACOTTA : bed < 19 ? Blocks.WHITE_TERRACOTTA : bed < 29 ? Blocks.CALCITE
                : bed < 32 ? Blocks.SMOOTH_SANDSTONE : Blocks.WHITE_TERRACOTTA;
        if (fade > 0.72) b = b == Blocks.CALCITE ? Blocks.WHITE_TERRACOTTA : b == Blocks.WHITE_TERRACOTTA ? Blocks.DRIPSTONE_BLOCK : b;
        return b.defaultBlockState();
    };

    public static final Land.Skin SKIN = new Land.Skin(GROUND, SOIL, ROCK, LEDGE, SHORE, STREAM_BED, PATH, PATH_EDGE,
            Sculpt.slab(Blocks.BIRCH_SLAB, false), Mix.of(Blocks.BIRCH_PLANKS));

    private static BlockState leaves(Block block) {
        return block.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    private static final BlockState CHERRY = leaves(Blocks.CHERRY_LEAVES), BIRCH = leaves(Blocks.BIRCH_LEAVES), AZALEA = leaves(Blocks.AZALEA_LEAVES),
            BLOOM = leaves(Blocks.FLOWERING_AZALEA_LEAVES);

    /** Flowers come in drifts of one kind. */
    private static final BlockState[] DRIFTS = {Blocks.OXEYE_DAISY.defaultBlockState(), petals(4), Blocks.WHITE_TULIP.defaultBlockState(), Blocks.PINK_TULIP.defaultBlockState(),
            Blocks.DANDELION.defaultBlockState(), Blocks.LILY_OF_THE_VALLEY.defaultBlockState(), Blocks.ALLIUM.defaultBlockState(), Blocks.CORNFLOWER.defaultBlockState()};

    private static BlockState petals(int n) {
        return Blocks.PINK_PETALS.defaultBlockState().setValue(PinkPetalsBlock.AMOUNT, n);
    }

    // ---- Trees ------------------------------------------------------------------------------

    private static BlockState log(Block block, double dx, double dy, double dz) {
        double ax = Math.abs(dx), ay = Math.abs(dy), az = Math.abs(dz);
        return block.defaultBlockState().setValue(RotatedPillarBlock.AXIS, ay >= ax && ay >= az ? Direction.Axis.Y : ax > az ? Direction.Axis.X : Direction.Axis.Z);
    }

    private static Vec3 limb(Sculpt s, Block wood, Vec3 a, Vec3 b, double sag) {
        int steps = (int) Math.ceil(a.distanceTo(b) * 2);
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            Vec3 p = a.lerp(b, t).subtract(0, sag * 4 * t * (1 - t), 0);
            s.set((int) Math.floor(p.x), (int) Math.floor(p.y), (int) Math.floor(p.z), log(wood, b.x - a.x, b.y - a.y, b.z - a.z));
        }
        return b;
    }

    /** A cushion of leaves: domed on top, nearly flat below, with a ragged hem that hangs. */
    private static void cushion(Sculpt s, double cx, double cy, double cz, double r, double h, BlockState main, BlockState other, double mixed, double hem) {
        for (int x = (int) Math.floor(cx - r - 1); x <= cx + r + 1; x++) {
            for (int z = (int) Math.floor(cz - r - 1); z <= cz + r + 1; z++) {
                double d = Math.hypot(x + 0.5 - cx, z + 0.5 - cz) / r + (Noise.at(s.seed + 11, x / 2.6, cy / 3, z / 2.6) - 0.5) * 0.5;
                if (d > 1) continue;
                int up = (int) Math.round(cy + h * Math.sqrt(1 - d * d)), down = (int) Math.round(cy - h * 0.25 * (1 - d));
                if (d > 0.55 && s.roll(x, (int) cy, z, 12) < hem) down -= 1 + (int) (s.roll(x, (int) cy, z, 13) * 2.4);
                for (int y = down; y <= up; y++) if (s.v.isAir(x, y, z)) s.set(x, y, z, s.roll(x, y, z, 14) < mixed ? other : main);
            }
        }
    }

    /** Cherry: a short leaning trunk that forks into wide arms, each holding its own cloud. */
    public static void cherry(Sculpt s, int x, int y, int z, int height, double spread) {
        double lean = s.roll(x, y, z, 21) * Math.PI * 2;
        Vec3 foot = new Vec3(x + 0.5, y - 1, z + 0.5), fork = new Vec3(x + 0.5 + Math.cos(lean) * height * 0.16, y + height * 0.45, z + 0.5 + Math.sin(lean) * height * 0.16);
        boolean big = height > 11;
        limb(s, Blocks.CHERRY_LOG, foot, fork, 0);
        if (big) {
            // Old ones have a real trunk and feet.
            s.fill(Sdf.capsule(foot, fork, height > 16 ? 2.3 : 1.4), Mix.of(Blocks.CHERRY_WOOD));
            for (int i = 0; i < 5; i++) {
                double a = lean + i * 1.257, far = height > 16 ? 5 : 3;
                limb(s, Blocks.CHERRY_WOOD, new Vec3(x + 0.5, y + 1.5, z + 0.5), new Vec3(x + 0.5 + Math.cos(a) * far, y - 0.6, z + 0.5 + Math.sin(a) * far), 0);
            }
        }
        int arms = big ? 6 : 3 + (int) (s.roll(x, y, z, 22) * 2);
        for (int i = 0; i < arms; i++) {
            double a = lean + 0.6 + i * Math.PI * 2 / arms + (s.roll(x, i, z, 23) - 0.5) * 0.7, far = spread * (0.5 + s.roll(x, i, z, 24) * 0.22);
            Vec3 tip = fork.add(Math.cos(a) * far, height * (0.32 + s.roll(x, i, z, 25) * 0.24), Math.sin(a) * far);
            limb(s, Blocks.CHERRY_LOG, fork, tip, height * 0.05);
            double w = spread * (0.42 + s.roll(x, i, z, 26) * 0.14);
            cushion(s, tip.x, tip.y, tip.z, w, w * 0.5, CHERRY, CHERRY, 0, 0.3);
        }
        cushion(s, fork.x, fork.y + height * 0.62, fork.z, spread * 0.55, spread * 0.3, CHERRY, CHERRY, 0, 0.15);
    }

    /** Birch: straight, slim and light, with leaves in loose tiers. */
    public static void birch(Sculpt s, int x, int y, int z, int height) {
        double lean = s.roll(x, y, z, 31) * Math.PI * 2, off = s.roll(x, y, z, 32) * 1.6;
        Vec3 top = new Vec3(x + 0.5 + Math.cos(lean) * off, y + height - 1, z + 0.5 + Math.sin(lean) * off);
        limb(s, Blocks.BIRCH_LOG, new Vec3(x + 0.5, y, z + 0.5), top, 0);
        int tiers = Math.max(2, height / 4);
        for (int i = 0; i <= tiers; i++) {
            double t = i / (double) tiers, r = 1.5 + height * 0.17 * Math.sin(Math.PI * (0.25 + 0.68 * (1 - t))), a = lean + i * 2.4;
            double cy = y + height * (0.42 + 0.6 * t);
            cushion(s, top.x + Math.cos(a) * r * 0.35, cy, top.z + Math.sin(a) * r * 0.35, r, 1.7, BIRCH, BIRCH, 0, 0.35);
        }
    }

    /** A low round bush, some in flower. */
    public static void bush(Sculpt s, int x, int y, int z, double r) {
        boolean bloom = s.roll(x, y, z, 41) < 0.45;
        cushion(s, x + 0.5, y, z + 0.5, r, r * 0.75, AZALEA, BLOOM, bloom ? 0.4 : 0.06, 0);
    }

    /** A pale rock with moss on its shoulders. */
    public static void boulder(Sculpt s, int x, int y, int z, double r) {
        s.fill(Sdf.ellipsoid(x + 0.5, y + r * 0.2, z + 0.5, r * 1.25, r, r * 1.05).rough(s.seed + x * 31L + z, 2.8, r * 0.28), Mix.patches(Blocks.CALCITE, 3, Blocks.WHITE_TERRACOTTA, 2));
        int n = (int) Math.ceil(r * 1.6);
        s.paintTops(x - n, y - 1, z - n, x + n, y + n + 1, z + n, 0.55, x + z, Mix.of(Blocks.MOSS_BLOCK));
    }

    // ---- Undergrowth ------------------------------------------------------------------------

    /**
     * Grass, flowers in drifts, petals under the cherries.
     */
    public static void undergrowth(Sculpt s, Land land) {
        for (int x = -land.half; x <= land.half; x++) {
            for (int z = -land.half; z <= land.half; z++) {
                int y = land.top(x, z);
                if (y == Land.NONE || land.onPlot(x, z) || land.paved(x, z) || land.water(x, z) != Land.NONE) continue;
                BlockState under = s.v.at(x, y, z);
                if (!under.is(Blocks.MOSS_BLOCK) && !under.is(Blocks.GRASS_BLOCK) || !s.v.isAir(x, y + 1, z)) continue;
                double r = s.roll(x, y, z, 51), drift = Noise.at(s.seed + 52, x / 9.0, 0, z / 9.0), by = land.toRoad(x, z);
                int kind = (int) (Noise.at(s.seed + 53, x / 34.0, 0, z / 34.0) * 1.6 * DRIFTS.length) % DRIFTS.length;
                boolean shade = canopy(s, x, y, z, Blocks.CHERRY_LEAVES);
                // Beds line the roads; elsewhere they come where the noise says.
                boolean bed = drift > 0.66 || by < 6.5 && drift > 0.5;
                if (shade && r < 0.6) s.set(x, y + 1, z, petals(1 + (int) (s.roll(x, y, z, 54) * 4)));
                else if (bed && r < 0.62) s.set(x, y + 1, z, DRIFTS[kind]);
                else if (r < 0.12 + drift * 0.3) s.set(x, y + 1, z, Blocks.SHORT_GRASS);
                else if (r > 0.985 && s.v.isAir(x, y + 2, z)) tall(s, x, y + 1, z, drift > 0.4 ? Blocks.TALL_GRASS : Blocks.LARGE_FERN);
                else if (r > 0.965) s.set(x, y + 1, z, Blocks.FERN);
                else if (r > 0.92 && under.is(Blocks.MOSS_BLOCK)) s.set(x, y + 1, z, Blocks.MOSS_CARPET);
            }
        }
    }

    private static boolean canopy(Sculpt s, int x, int y, int z, Block leaf) {
        for (int up = 3; up < 16; up++) if (s.v.at(x, y + up, z).is(leaf)) return true;
        return false;
    }

    public static void tall(Sculpt s, int x, int y, int z, Block plant) {
        s.set(x, y, z, plant.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
        s.set(x, y + 1, z, plant.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
    }

    /** Lily pads near the banks, dripleaf in the shallows, but none within {@code bare} of (0, 0): that lake can drain. */
    public static void waterside(Sculpt s, Land land, double bare) {
        for (int x = -land.half; x <= land.half; x++) {
            for (int z = -land.half; z <= land.half; z++) {
                int level = land.water(x, z), y = land.top(x, z);
                if (level == Land.NONE || Math.hypot(x, z) < bare || land.onPlot(x, z) || !s.v.isAir(x, level + 1, z) || !s.v.at(x, level, z).getFluidState().isSource()) continue;
                double r = s.roll(x, 0, z, 61), patch = Noise.at(s.seed + 62, x / 6.0, 0, z / 6.0);
                boolean bank = false;
                for (Direction d : Direction.Plane.HORIZONTAL) bank |= land.water(x + d.getStepX(), z + d.getStepZ()) == Land.NONE;
                if (patch > 0.6 && r < 0.3) s.set(x, level + 1, z, Blocks.LILY_PAD);
                else if (bank && level - y == 1 && patch < 0.4 && r < 0.35) {
                    s.set(x, y, z, Blocks.CLAY);
                    s.set(x, level, z, Blocks.SMALL_DRIPLEAF.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED, true));
                    s.set(x, level + 1, z, Blocks.SMALL_DRIPLEAF.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
                }
            }
        }
    }

    /** The garden's lamp: a birch post with a lantern under a little roof. */
    public static void lamp(Sculpt s, int x, int y, int z) {
        s.set(x, y, z, Blocks.SMOOTH_SANDSTONE);
        for (int i = 1; i < 4; i++) s.set(x, y + i, z, Blocks.BIRCH_FENCE);
        s.set(x, y + 4, z, Blocks.STRIPPED_BIRCH_WOOD);
        s.set(x, y + 5, z, Sculpt.slab(Blocks.BRICK_SLAB, false));
        for (Direction d : new Direction[] {Direction.EAST, Direction.WEST}) {
            s.set(x + d.getStepX(), y + 4, z, Sculpt.slab(Blocks.BIRCH_SLAB, true));
            s.set(x + d.getStepX(), y + 3, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
    }
}
