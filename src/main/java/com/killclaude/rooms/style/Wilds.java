package com.killclaude.rooms.style;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * The outdoor look of the hub: an ordinary Minecraft world somebody has lived in for years (docs/HUB.md §3). Grass, gray
 * stone with ore in it, gravel paths, oak and spruce. Every block choice for its land is in this file.
 */
public final class Wilds {
    private Wilds() {}

    // ---- Palette ----------------------------------------------------------------------------

    public static final Mix GROUND = Mix.of(Blocks.GRASS_BLOCK);
    public static final Mix SOIL = Mix.of(Blocks.DIRT);
    public static final Mix LEDGE = Mix.patches(Blocks.GRASS_BLOCK, 5, Blocks.MOSS_BLOCK, 1);
    public static final Mix SHORE = Mix.patches(Blocks.SAND, 5, Blocks.GRAVEL, 2, Blocks.GRASS_BLOCK, 1);
    public static final Mix BED = Mix.patches(Blocks.SAND, 3, Blocks.GRAVEL, 3, Blocks.CLAY, 1, Blocks.SAND, 2);
    public static final Mix PATH = Mix.patches(Blocks.GRAVEL, 4, Blocks.COARSE_DIRT, 2, Blocks.GRAVEL, 3, Blocks.PACKED_MUD, 1);
    public static final Mix PATH_EDGE = Mix.patches(Blocks.COBBLESTONE, 3, Blocks.MOSSY_COBBLESTONE, 2, Blocks.COARSE_DIRT, 2, Blocks.GRASS_BLOCK, 1);
    /** Trodden ground where a building will stand, so it is plain in the world what is still free. */
    public static final Mix PLOT = Mix.patches(Blocks.GRASS_BLOCK, 4, Blocks.COARSE_DIRT, 2, Blocks.GRASS_BLOCK, 4, Blocks.ROOTED_DIRT, 1);

    /** Where stone turns to deepslate. */
    public static final int DEEP = 88;

    /** Stone in broad blots, deepslate below, and ore in small clumps, as a world made by the game has it. */
    public static final Mix ROCK = (x, y, z, seed, depth) -> {
        boolean deep = y < DEEP + (Noise.at(601, x / 7.0, y / 7.0, z / 7.0) - 0.5) * 9;
        double vein = Noise.at(602, x / 2.3, y / 2.3, z / 2.3);
        if (vein > 0.885) {
            double kind = Noise.at(603, x / 9.0, y / 9.0, z / 9.0);
            if (deep) return (kind < 0.35 ? Blocks.DEEPSLATE_REDSTONE_ORE : kind < 0.5 ? Blocks.DEEPSLATE_GOLD_ORE : kind < 0.62 ? Blocks.DEEPSLATE_LAPIS_ORE : Blocks.DEEPSLATE_DIAMOND_ORE).defaultBlockState();
            return (kind < 0.45 ? Blocks.COAL_ORE : kind < 0.6 ? Blocks.IRON_ORE : Blocks.COPPER_ORE).defaultBlockState();
        }
        if (deep) return Blocks.DEEPSLATE.defaultBlockState();
        double blot = Noise.at(604, x / 10.0, y / 7.0, z / 10.0);
        return (blot > 0.74 ? Blocks.ANDESITE : blot < 0.2 ? Blocks.GRANITE : blot < 0.27 ? Blocks.DIORITE : Blocks.STONE).defaultBlockState();
    };

    public static final Land.Skin SKIN = new Land.Skin(GROUND, SOIL, ROCK, LEDGE, SHORE, BED, PATH, PATH_EDGE,
            Sculpt.slab(Blocks.COBBLESTONE_SLAB, false), Mix.of(Blocks.SPRUCE_PLANKS));

    private static final BlockState OAK = Garden.leaves(Blocks.OAK_LEAVES), DARK = Garden.leaves(Blocks.DARK_OAK_LEAVES), SPRUCE = Garden.leaves(Blocks.SPRUCE_LEAVES);

    /** Asked of the block itself: tags are not there yet when levels are looked at without a game. */
    public static boolean soil(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT) || state.is(Blocks.MOSS_BLOCK) || state.is(Blocks.COARSE_DIRT);
    }

    public static boolean log(BlockState state) {
        return state.is(Blocks.OAK_LOG) || state.is(Blocks.OAK_WOOD) || state.is(Blocks.DARK_OAK_LOG) || state.is(Blocks.SPRUCE_LOG);
    }

    // ---- Trees ------------------------------------------------------------------------------

    /** A broad oak: a trunk that forks low, and round clouds of leaves at different heights. */
    public static void oak(Sculpt s, int x, int y, int z, int height, double spread, boolean dark) {
        Block log = dark ? Blocks.DARK_OAK_LOG : Blocks.OAK_LOG;
        BlockState leaf = dark ? DARK : OAK;
        double turn = s.roll(x, y, z, 121) * Math.PI * 2;
        Vec3 foot = new Vec3(x + 0.5, y - 1, z + 0.5), fork = new Vec3(x + 0.5 + Math.cos(turn) * 0.8, y + height * 0.5, z + 0.5 + Math.sin(turn) * 0.8);
        Garden.limb(s, log, foot, fork, 0);
        int arms = 3 + (int) (s.roll(x, y, z, 122) * 2);
        for (int i = 0; i < arms; i++) {
            double a = turn + i * Math.PI * 2 / arms + (s.roll(x, i, z, 123) - 0.5) * 0.8, far = spread * (0.42 + s.roll(x, i, z, 124) * 0.22);
            Vec3 tip = fork.add(Math.cos(a) * far, height * (0.12 + s.roll(x, i, z, 125) * 0.24), Math.sin(a) * far);
            Garden.limb(s, log, fork, tip, 0);
            double r = spread * (0.46 + s.roll(x, i, z, 126) * 0.14);
            Garden.cushion(s, tip.x, tip.y, tip.z, r, r * 0.72, leaf, leaf, 0, 0.18);
        }
        Vec3 crown = fork.add(0, height * 0.42, 0);
        Garden.limb(s, log, fork, crown, 0);
        Garden.cushion(s, crown.x, crown.y, crown.z, spread * 0.62, spread * 0.46, leaf, leaf, 0, 0.12);
    }

    /** A spruce: a straight pole with skirts of needles that get narrower towards the tip. */
    public static void spruce(Sculpt s, int x, int y, int z, int height) {
        s.box(x, y, z, x, y + height - 2, z, Blocks.SPRUCE_LOG);
        int bare = 2 + (int) (s.roll(x, y, z, 131) * 2.5);
        double wide = 1.4 + height * 0.17;
        for (int h = bare; h <= height; h++) {
            double t = (h - bare) / (double) (height - bare), saw = Math.floorMod(height - h, 3) / 3.0, r = Math.max(0.4, wide * (1 - t) * (0.72 + 0.42 * saw) + 0.35);
            int n = (int) Math.ceil(r);
            for (int dx = -n; dx <= n; dx++) {
                for (int dz = -n; dz <= n; dz++) {
                    if (Math.hypot(dx, dz) > r + (s.roll(x + dx, y + h, z + dz, 132) - 0.5) * 0.7 || !s.v.isAir(x + dx, y + h, z + dz)) continue;
                    s.set(x + dx, y + h, z + dz, SPRUCE);
                }
            }
        }
        s.set(x, y + height, z, SPRUCE);
    }

    /** The oak in the yard, as old as the world: roots you can sit on, a trunk four across, a crown over half the yard. */
    public static void greatOak(Sculpt s, int x, int y, int z) {
        Vec3 c = new Vec3(x + 0.5, y, z + 0.5);
        Mix bark = Mix.of(Blocks.OAK_WOOD);
        s.fill(Sdf.lathe(c.x, c.z, 6, y - 2, y + 15, h -> 1.9 + 2.6 * Math.exp(-(h - y) / 2.4)).rough(s.seed, 3, 0.5), bark);
        for (int i = 0; i < 7; i++) {
            double a = i * Math.PI * 2 / 7 + 0.3;
            s.fill(Sdf.capsule(c.add(Math.cos(a) * 1.6, 1.4, Math.sin(a) * 1.6), c.add(Math.cos(a) * 5.4, -0.8, Math.sin(a) * 5.4), 0.8), bark);
        }
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + 0.2, far = 9 + 4 * s.roll(i, 0, 0, 141), up = 13 + i % 3 * 4;
            Vec3 from = c.add(0, 9 + i % 3 * 2, 0), knee = c.add(Math.cos(a) * far * 0.5, up - 1, Math.sin(a) * far * 0.5), tip = c.add(Math.cos(a + 0.2) * far, up + 3, Math.sin(a + 0.2) * far);
            s.fill(Sdf.tube(1.0, from, knee, tip), bark);
            double r = 6 + s.roll(i, 1, 0, 142) * 2;
            Garden.cushion(s, tip.x, tip.y + 1, tip.z, r, r * 0.62, OAK, OAK, 0, 0.3);
        }
        s.fill(Sdf.tube(1.2, c.add(0, 14, 0), c.add(1, 22, -1)), bark);
        Garden.cushion(s, c.x + 1, c.y + 22, c.z - 1, 9.5, 6.5, OAK, OAK, 0, 0.2);
    }

    /** A gray rock, half sunk, with moss on it. */
    public static void boulder(Sculpt s, int x, int y, int z, double r) {
        s.fill(Sdf.ellipsoid(x + 0.5, y + r * 0.2, z + 0.5, r * 1.2, r, r).rough(s.seed + x * 31L + z, 2.8, r * 0.28), Mix.patches(Blocks.STONE, 3, Blocks.ANDESITE, 2, Blocks.MOSSY_COBBLESTONE, 2));
    }

    public static void bush(Sculpt s, int x, int y, int z, double r) {
        Garden.cushion(s, x + 0.5, y, z + 0.5, r, r * 0.8, OAK, OAK, 0, 0);
    }

    // ---- Undergrowth ------------------------------------------------------------------------

    private static final Block[] DRIFTS = {Blocks.POPPY, Blocks.OXEYE_DAISY, Blocks.DANDELION, Blocks.CORNFLOWER, Blocks.AZURE_BLUET, Blocks.DANDELION, Blocks.ORANGE_TULIP, Blocks.OXEYE_DAISY};

    /** Long grass in the open, flowers in drifts, fern in the woods, weed under water. */
    public static void undergrowth(Sculpt s, Land land) {
        for (int x = -land.half; x <= land.half; x++) {
            for (int z = -land.half; z <= land.half; z++) {
                int y = land.top(x, z);
                if (y == Land.NONE || land.onPlot(x, z) || land.paved(x, z)) continue;
                double r = s.roll(x, y, z, 151), drift = Noise.at(s.seed + 152, x / 9.0, 0, z / 9.0);
                int level = land.water(x, z);
                if (level != Land.NONE) {
                    BlockState bed = s.v.at(x, y, z);
                    if (level - y >= 2 && drift > 0.55 && r < 0.22 && (bed.is(Blocks.SAND) || bed.is(Blocks.CLAY) || bed.is(Blocks.GRAVEL)) && s.v.at(x, y + 1, z) == Land.WATER) s.set(x, y + 1, z, Blocks.SEAGRASS);
                    else if (level - y == 1 && drift > 0.62 && r < 0.3 && s.v.isAir(x, level + 1, z) && s.v.at(x, level, z) == Land.WATER) s.set(x, level + 1, z, Blocks.LILY_PAD);
                    continue;
                }
                if (!s.v.at(x, y, z).is(Blocks.GRASS_BLOCK) || !s.v.isAir(x, y + 1, z)) continue;
                boolean woods = false;
                for (int up = 3; up < 14 && !woods; up++) woods = !s.v.isAir(x, y + up, z);
                int kind = (int) (Noise.at(s.seed + 153, x / 30.0, 0, z / 30.0) * 1.6 * DRIFTS.length) % DRIFTS.length;
                if (woods) {
                    if (r < 0.14) s.set(x, y + 1, z, Blocks.FERN);
                    else if (r > 0.985) Garden.tall(s, x, y + 1, z, Blocks.LARGE_FERN);
                    else if (r > 0.97) s.set(x, y + 1, z, Blocks.BROWN_MUSHROOM);
                } else if (drift > 0.68 && r < 0.5) s.set(x, y + 1, z, DRIFTS[kind]);
                else if (r < 0.1 + drift * 0.45) s.set(x, y + 1, z, Blocks.SHORT_GRASS);
                else if (r > 0.975 && s.v.isAir(x, y + 2, z)) Garden.tall(s, x, y + 1, z, Blocks.TALL_GRASS);
            }
        }
    }

    // ---- Small things -----------------------------------------------------------------------

    /** Two fences and a lantern: the first lamp anybody builds. */
    public static void lamp(Sculpt s, int x, int y, int z) {
        s.set(x, y, z, Blocks.COBBLESTONE_WALL);
        s.box(x, y + 1, z, x, y + 3, z, Blocks.SPRUCE_FENCE);
        for (Direction d : new Direction[] {Direction.EAST, Direction.WEST}) {
            s.set(x + d.getStepX(), y + 3, z, Blocks.SPRUCE_FENCE);
            s.set(x + d.getStepX(), y + 2, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
    }

    /** Fields in strips, a ditch every few rows. Farmland is wet and the crops are grown, so nothing in them changes. */
    public static void field(Sculpt s, int x0, int z0, int x1, int z1, int y, java.util.function.BiPredicate<Integer, Integer> where) {
        BlockState soil = Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7);
        BlockState[] crops = {Blocks.WHEAT.defaultBlockState().setValue(BlockStateProperties.AGE_7, 7), Blocks.CARROTS.defaultBlockState().setValue(BlockStateProperties.AGE_7, 7),
                Blocks.WHEAT.defaultBlockState().setValue(BlockStateProperties.AGE_7, 7), Blocks.BEETROOTS.defaultBlockState().setValue(BlockStateProperties.AGE_3, 3)};
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                if (!where.test(x, z)) continue;
                int strip = Math.floorDiv(z - z0, 7), row = Math.floorMod(z - z0, 7);
                boolean rim = !where.test(x + 1, z) || !where.test(x - 1, z) || !where.test(x, z + 1) || !where.test(x, z - 1);
                s.set(x, y + 1, z, Sculpt.AIR);
                if (rim) s.set(x, y, z, Blocks.COARSE_DIRT);
                else if (row == 3) s.set(x, y, z, Blocks.WATER);
                else if (row == 6) s.set(x, y, z, PATH);
                else {
                    s.set(x, y, z, soil);
                    s.set(x, y + 1, z, crops[Math.floorMod(strip, crops.length)]);
                }
            }
        }
    }
}
