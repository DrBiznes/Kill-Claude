package com.killclaude.rooms.content.parked.ending.road;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Onb;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** What the road is made of. Claude's side is warm and rounded, Grok's is flat, gray and cold (docs/STORY.md §3). */
final class Stuff {
    private Stuff() {}

    static final Mix CLAUDE_FLOOR = Mix.patches(Blocks.SMOOTH_SANDSTONE, 5, Blocks.CALCITE, 2, Blocks.BIRCH_PLANKS, 3);
    static final Mix CLAUDE_EDGE = Mix.of(Blocks.STRIPPED_BIRCH_WOOD);
    static final Mix CLAUDE_WALL = Mix.patches(Blocks.WHITE_TERRACOTTA, 5, Blocks.SMOOTH_SANDSTONE, 2);
    static final Mix CLAUDE_ROOF = Mix.uniform(Blocks.TERRACOTTA, 4, Blocks.BRICKS, 1);
    static final Mix GROK_FLOOR = Mix.patches(Blocks.GRAY_CONCRETE, 6, Blocks.TUFF_BRICKS, 3);
    static final Mix GROK_EDGE = Mix.of(Blocks.POLISHED_BLACKSTONE);
    static final Mix GROK_WALL = Mix.patches(Blocks.GRAY_CONCRETE, 7, Blocks.TUFF_BRICKS, 2, Blocks.LIGHT_GRAY_CONCRETE, 1);
    static final Mix GROK_ROCK = Mix.patches(Blocks.TUFF, 4, Blocks.BLACKSTONE, 3, Blocks.DEEPSLATE, 1);
    /** Neither's: the bits of road that are the same in both versions. It has to be told apart at a glance, because it stays. */
    static final Mix BOTH_FLOOR = Mix.patches(Blocks.SMOOTH_QUARTZ, 5, Blocks.POLISHED_DIORITE, 1);
    static final Mix BOTH_EDGE = Mix.of(Blocks.CHISELED_QUARTZ_BLOCK);
    static final BlockState WARM = Blocks.OCHRE_FROGLIGHT.defaultBlockState(), COLD = Blocks.SEA_LANTERN.defaultBlockState();

    static BlockState leaves(Block leaves) {
        return leaves.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    /** A piece of land that hangs in the air: flat on top, ragged and pointed underneath. {@code y} is its floor. */
    static void island(Sculpt s, int x0, int z0, int x1, int z1, int y, Mix floor, Mix edge, Mix rock, double deep) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int rim = Math.min(Math.min(x - x0, x1 - x), Math.min(z - z0, z1 - z));
                s.set(x, y, z, rim == 0 ? edge : floor);
                double down = 1 + Math.min(1, (rim + 1) / 6.0) * deep * (0.35 + Noise.at(s.seed + 3, x / 5.0, 0, z / 5.0));
                for (int d = 1; d <= down; d++) s.set(x, y - d, z, rock);
            }
        }
    }

    /** Round, for scenery. */
    static void rock(Sculpt s, double cx, double cz, int y, double r, Mix top, Mix rock) {
        for (int x = (int) (cx - r - 1); x <= cx + r + 1; x++) {
            for (int z = (int) (cz - r - 1); z <= cz + r + 1; z++) {
                double d = Math.hypot(x + 0.5 - cx, z + 0.5 - cz) + (Noise.at(s.seed + 9, x / 4.0, y, z / 4.0) - 0.5) * r * 0.5;
                if (d > r) continue;
                s.set(x, y, z, top);
                double down = 1 + (1 - d / r) * r * 1.5 * (0.6 + Noise.at(s.seed + 4, x / 3.0, y, z / 3.0) * 0.8);
                for (int i = 1; i <= down; i++) s.set(x, y - i, z, rock);
            }
        }
    }

    static void claudeLamp(Sculpt s, int x, int feet, int z) {
        s.set(x, feet, z, Blocks.STRIPPED_BIRCH_LOG);
        s.set(x, feet + 1, z, Blocks.STRIPPED_BIRCH_LOG);
        s.set(x, feet + 2, z, WARM);
        s.set(x, feet + 3, z, Sculpt.slab(Blocks.BIRCH_SLAB, false));
    }

    static void grokLamp(Sculpt s, int x, int feet, int z) {
        s.box(x, feet, z, x, feet + 3, z, Blocks.POLISHED_BLACKSTONE);
        s.set(x, feet + 4, z, COLD);
    }

    static void birch(Sculpt s, int x, int feet, int z, int high, Block leaves) {
        for (int x1 = -2; x1 <= 2; x1++) for (int z1 = -2; z1 <= 2; z1++) for (int y = high - 3; y <= high + 1; y++) {
            double far = Math.hypot(Math.hypot(x1, z1), (y - high + 1) * 0.9);
            if (far < 2.5 && s.roll(x + x1, feet + y, z + z1, 7) > 0.08) s.set(x + x1, feet + y, z + z1, leaves(leaves));
        }
        for (int y = 0; y < high; y++) s.set(x, feet + y, z, leaves == Blocks.CHERRY_LEAVES ? Blocks.CHERRY_LOG : Blocks.BIRCH_LOG);
    }

    /** A small house of Claude's, {@code w} by {@code d} outside, its door to the south. */
    static void cottage(Sculpt s, int x, int feet, int z, int w, int d) {
        s.box(x, feet, z, x + w - 1, feet + 3, z + d - 1, CLAUDE_WALL);
        s.clear(x + 1, feet, z + 1, x + w - 2, feet + 3, z + d - 2);
        for (int cx : new int[] {x, x + w - 1}) for (int cz : new int[] {z, z + d - 1}) s.box(cx, feet, cz, cx, feet + 3, cz, Blocks.STRIPPED_BIRCH_LOG);
        s.clear(x + w / 2, feet, z + d - 1, x + w / 2, feet + 1, z + d - 1);
        s.set(x + 1, feet + 1, z + d - 1, Blocks.GLASS);
        s.set(x + w - 2, feet + 1, z + d - 1, Blocks.GLASS);
        for (int i = -1; i <= w / 2; i++) s.box(x + i, feet + 4 + Math.max(0, i), z - 1, x + w - 1 - i, feet + 4 + Math.max(0, i), z + d, CLAUDE_ROOF);
        s.set(x + w / 2, feet + 3, z + d / 2, WARM);
    }

    static void rock(Sculpt s, double cx, double cz, int y, double r) {
        rock(s, cx, cz, y, r, Onb.GROUND, Onb.ROCK);
    }
}
