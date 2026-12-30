package com.killclaude.rooms.content.parked.kraken;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** The sea rock, copper and coral of the deep. What is left of The Cache's palette. */
final class SeaRock {
    private SeaRock() {}

    /** One bed of the sea rock. {@code jut}: how far it stands out of the cavern's wall, because it is the harder stone. */
    private record Bed(Block block, int thick, double jut) {}

    /** From the bottom up, and then over again. Dark wide beds, with a few thin pale ones that draw the lines. */
    private static final Bed[] BEDS = {
            new Bed(Blocks.DARK_PRISMARINE, 9, 0), new Bed(Blocks.PRISMARINE, 3, 1.6), new Bed(Blocks.DARK_PRISMARINE, 5, 0.4), new Bed(Blocks.TUFF, 4, 2.4),
            new Bed(Blocks.DEEPSLATE, 2, 0), new Bed(Blocks.DARK_PRISMARINE, 11, 0.8), new Bed(Blocks.STONE, 2, 2.2), new Bed(Blocks.PRISMARINE, 7, 1.2), new Bed(Blocks.TUFF, 3, 0)};
    private static final int BEDS_HIGH = java.util.Arrays.stream(BEDS).mapToInt(Bed::thick).sum();

    /** The beds dip a little on their way round the cavern, and their edges are not ruled. */
    private static Bed bed(int x, int y, int z) {
        double dip = (Noise.fbm(901, x / 80.0, z / 80.0, 2) - 0.5) * 14, edge = (Noise.at(902, x / 7.0, y / 3.0, z / 7.0) - 0.5) * 1.6;
        int at = Math.floorMod((int) Math.floor(y + dip + edge), BEDS_HIGH);
        for (Bed bed : BEDS) if ((at -= bed.thick) < 0) return bed;
        throw new IllegalStateException();
    }

    /** Sea rock in level beds of uneven thickness. */
    static final Mix ROCK = (x, y, z, seed, depth) -> bed(x, y, z).block.defaultBlockState();

    /** How far the rock stands out of the cavern's wall here, 0 to 2.4. */
    static double jut(int x, int y, int z) {
        return bed(x, y, z).jut;
    }

    /** Copper machines: horizontal waxed copper bands with gentle weathering. */
    static final Mix COPPER = (x, y, z, seed, depth) -> {
        double w = y + (Noise.at(941, x / 18.0, 0, z / 18.0) - 0.5) * 3.0;
        int band = Math.floorMod((int) Math.floor(w), 12);
        double patina = Noise.at(942, x / 10.0, y / 6.0, z / 10.0);
        Block b;
        if (band == 0 || band == 6) {
            b = Blocks.WAXED_CUT_COPPER;
        } else if (band >= 9) {
            b = patina > 0.58 ? Blocks.WAXED_WEATHERED_COPPER : Blocks.WAXED_EXPOSED_COPPER;
        } else if (band >= 7) {
            b = patina > 0.65 ? Blocks.WAXED_EXPOSED_COPPER : Blocks.WAXED_CUT_COPPER;
        } else {
            b = patina > 0.72 ? Blocks.WAXED_EXPOSED_COPPER : Blocks.WAXED_COPPER_BLOCK;
        }
        return b.defaultBlockState();
    };

    /**
     * Single-colour coral palettes using dry-safe solid blocks (vanilla coral blocks die via scheduled
     * block ticks whenever not adjacent to water, even in a dry cavern). Each entry is {body, tip}.
     */
    private static final Block[][] CORAL_PALETTES = {
            {Blocks.PINK_TERRACOTTA, Blocks.PINK_CONCRETE},         // 0: brain / rose-pink
            {Blocks.PURPLE_TERRACOTTA, Blocks.MAGENTA_TERRACOTTA},  // 1: bubble / purple
            {Blocks.BLUE_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE},     // 2: tube / blue
            {Blocks.YELLOW_TERRACOTTA, Blocks.ORANGE_TERRACOTTA},   // 3: horn / ochre-yellow
            {Blocks.RED_TERRACOTTA, Blocks.NETHER_WART_BLOCK},      // 4: fire / red
    };

    /**
     * Builds an organic cluster of one coral colour. {@code y} is the first block over the ground.
     * Uses dry-safe solid blocks so clusters never bleach to dead coral out of water.
     */
    static void coralCluster(Sculpt s, int x, int y, int z, int variant) {
        Block[] pair = CORAL_PALETTES[Math.floorMod(variant, CORAL_PALETTES.length)];
        Block body = pair[0];
        Block tip = pair[1];

        // Low rounded base mound, anchored 1 block down if placed on a slope.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (Math.abs(dx) + Math.abs(dz) > 1 && s.roll(x + dx, y, z + dz, 51) > 0.45) continue;
                int px = x + dx, pz = z + dz;
                if (!s.v.isFull(px, y, pz)) s.set(px, y, pz, body);
                if (s.v.isAir(px, y - 1, pz)) s.set(px, y - 1, pz, body);
            }
        }

        // 3 to 5 branching coral lobes fanning upward and outward.
        int arms = 3 + (int) (s.roll(x, y, z, 52) * 3);
        double baseAngle = s.roll(x, y, z, 53) * Math.PI * 2;
        for (int i = 0; i < arms; i++) {
            double angle = baseAngle + i * (Math.PI * 2 / arms) + (s.roll(x, i, z, 54) - 0.5) * 0.55;
            double dx = Math.cos(angle), dz = Math.sin(angle);
            int tall = 2 + (int) (s.roll(x, i, z, 55) * 3);
            double spread = 0.45 + s.roll(x, i, z, 56) * 0.55;
            for (int h = 1; h <= tall; h++) {
                int bx = (int) Math.round(x + dx * h * spread);
                int bz = (int) Math.round(z + dz * h * spread);
                int by = y + h;
                if (!s.v.isFull(bx, by, bz)) {
                    s.set(bx, by, bz, h == tall ? tip : body);
                }
                // Small shelf/fan lobe near the top of taller branches.
                if (h == tall && tall >= 3) {
                    int fx = (int) Math.round(bx + dx);
                    int fz = (int) Math.round(bz + dz);
                    if (!s.v.isFull(fx, by, fz)) s.set(fx, by, fz, tip);
                }
            }
        }
    }
}
