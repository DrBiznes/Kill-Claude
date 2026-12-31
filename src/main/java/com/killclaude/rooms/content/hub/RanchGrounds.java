package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Garden;
import com.killclaude.rooms.style.Wilds;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** What lies round the ranch: the windmill, the paddock, the trees and the ways. What one can harvest is in {@link RanchGarden}. */
final class RanchGrounds {
    private RanchGrounds() {}

    private static final int CX = RanchLand.CX, CZ = RanchLand.CZ, G = RanchLand.G, F = G + 1;

    static void build(Sculpt s) {
        windmill(s);
        rise(s);
        RanchGarden.build(s);
        paddock(s);
        green(s);
        trees(s);
        ways(s);
    }

    /** The highest ground block of a column, or MIN_VALUE where something else is on top. */
    static int ground(Sculpt s, int x, int z) {
        int y = s.top(x, z, G + 24, G - 14);
        while (y > G - 14 && y != Integer.MIN_VALUE && (s.v.at(x, y, z).getBlock() instanceof LeavesBlock || !s.v.isFull(x, y, z))) y = s.top(x, z, y - 1, G - 14);
        return y != Integer.MIN_VALUE && Wilds.soil(s.v.at(x, y, z)) ? y : Integer.MIN_VALUE;
    }

    // ---- The windmill ----------------------------------------------------------------------------

    private static void windmill(Sculpt s) {
        int cx = CX + 37, cz = CZ + 31, base = RanchLand.MILL, high = 16;
        Mix stone = Mix.patches(Blocks.STONE_BRICKS, 3, Blocks.COBBLESTONE, 3, Blocks.ANDESITE, 1, Blocks.MOSSY_STONE_BRICKS, 1);
        // An eight-cornered tower that narrows as it goes up.
        for (int y = base - 2; y <= base + high; y++) {
            double r = y <= base + 5 ? 4.4 : y <= base + 11 ? 3.8 : 3.2;
            int n = (int) Math.ceil(r) + 1;
            for (int dx = -n; dx <= n; dx++) for (int dz = -n; dz <= n; dz++) {
                double far = Math.max(Math.max(Math.abs(dx), Math.abs(dz)), (Math.abs(dx) + Math.abs(dz)) / 1.45);
                if (far > r) continue;
                if (y <= base) s.set(cx + dx, y, cz + dz, y == base ? Mix.of(Blocks.SPRUCE_PLANKS) : stone);
                else if (far > r - 1.1) {
                    boolean corner = Math.abs(dx) == Math.abs(dz) || Math.abs(dx) > 0 && Math.abs(dz) > 0 && (Math.abs(dx) + Math.abs(dz)) / 1.45 > r - 0.8;
                    if (y <= base + 5) s.set(cx + dx, y, cz + dz, stone);
                    else if (y == base + 6 || y == base + 12) s.set(cx + dx, y, cz + dz, Blocks.STRIPPED_DARK_OAK_WOOD);
                    else s.set(cx + dx, y, cz + dz, corner ? Blocks.STRIPPED_OAK_WOOD : Blocks.SMOOTH_QUARTZ);
                } else s.set(cx + dx, y, cz + dz, Sculpt.AIR);
            }
        }
        // The cap.
        for (int k = 0; k <= 5; k++) {
            double r = 4.2 - k * 0.82;
            for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) {
                if (Math.max(Math.max(Math.abs(dx), Math.abs(dz)), (Math.abs(dx) + Math.abs(dz)) / 1.45) <= r) s.set(cx + dx, base + high + 1 + k, cz + dz, Blocks.DARK_OAK_PLANKS);
            }
        }
        s.set(cx, base + high + 7, cz, Blocks.LIGHTNING_ROD);
        // The door, to the west, and a window or two.
        s.clear(cx - 4, base + 1, cz - 1, cx - 3, base + 3, cz);
        s.box(cx - 4, base + 4, cz - 1, cx - 4, base + 4, cz, Blocks.STRIPPED_DARK_OAK_WOOD);
        s.set(cx - 5, base + 4, cz - 1, Blocks.LANTERN);
        for (int y : new int[] {base + 8, base + 14}) for (Direction d : new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.EAST}) {
            int r = y > base + 11 ? 3 : 3;
            s.set(cx + d.getStepX() * r, y, cz + d.getStepZ() * r, Blocks.GLASS_PANE);
        }
        // Inside: sacks of grain, a ladder and the stones that grind.
        for (int[] p : new int[][] {{2, 1}, {1, 2}, {2, -1}}) s.set(cx + p[0], base + 1, cz + p[1], Blocks.HAY_BLOCK);
        s.set(cx + 1, base + 1, cz - 2, Blocks.BARREL);
        s.set(cx, base + 1, cz, Blocks.SMOOTH_STONE_SLAB);
        s.set(cx, base + 5, cz, Blocks.CHAIN);
        s.set(cx, base + 4, cz, Lodge.HANGING);
        s.set(cx, base + 6, cz, Blocks.SPRUCE_PLANKS);
        // Sails, on an axle out of the west face: four of them set as a cross on the slant.
        int hx = cx - 5, hy = base + 13;
        s.box(cx - 4, hy, cz, hx + 1, hy, cz, Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        for (int[] d : new int[][] {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}}) {
            for (int k = 1; k <= 9; k++) {
                s.set(hx, hy + d[0] * k, cz + d[1] * k, Blocks.STRIPPED_DARK_OAK_WOOD);
                // Canvas on one side of each spar, turning the same way round.
                if (k < 2) continue;
                int ey = d[0] == d[1] ? d[0] : 0, ez = d[0] == d[1] ? 0 : d[1];
                for (int w = 1; w <= 2; w++) {
                    int y = hy + d[0] * k - ey * w, z = cz + d[1] * k - ez * w;
                    s.set(hx, y, z, k == 9 ? Blocks.STRIPPED_OAK_WOOD : Blocks.WHITE_WOOL);
                }
            }
        }
        s.set(hx, hy, cz, Blocks.CHISELED_STONE_BRICKS);
        s.set(hx - 1, hy, cz, facing(Blocks.POLISHED_BLACKSTONE_BUTTON, Direction.WEST));
    }

    /** How high the ground is on the windmill's rise: level under the tower, then down to the meadow, a little further in some places than others. */
    static int slope(int x, int z) {
        int dx = x - (CX + 37), dz = z - (CZ + 31);
        double d = Math.hypot(dx, dz) + Math.sin(Math.atan2(dz, dx) * 5) * 0.8;
        return Math.max(G, RanchLand.MILL - (int) Math.round(Math.max(0, d - 5.5) * 0.6));
    }

    /** The land is levelled in shelves of bare rock that stood over the field: round the tower it is one grassy slope instead. */
    private static void rise(Sculpt s) {
        for (int x = CX + 23; x <= CX + 51; x++) for (int z = CZ + 17; z <= CZ + 45; z++) {
            double far = Math.hypot(x - (CX + 37), z - (CZ + 31));
            if (far <= 4.8 || far > 13) continue;
            int y = s.top(x, z, RanchLand.MILL + 3, G - 1);
            while (y > G - 1 && y != Integer.MIN_VALUE && !s.v.isFull(x, y, z)) y = s.top(x, z, y - 1, G - 1);
            if (y == Integer.MIN_VALUE) continue;
            int to = slope(x, z);
            if (y > to) s.clear(x, to + 1, z, x, RanchLand.MILL + 3, z);
            else if (y < to) s.box(x, y, z, x, to - 1, z, Blocks.DIRT);
            else if (Wilds.soil(s.v.at(x, y, z))) continue;
            s.set(x, to, z, Blocks.GRASS_BLOCK);
            double r = s.roll(x, to, z, 1455);
            if (far > 6 && r < 0.14) s.set(x, to + 1, z, Blocks.SHORT_GRASS);
            else if (far > 6 && r < 0.18) Lodge.flower(s, x, to + 1, z);
        }
    }

    // ---- The paddock -----------------------------------------------------------------------------

    private static void paddock(Sculpt s) {
        int x0 = CX + 38, x1 = CX + 50, z0 = CZ - 8, z1 = CZ + 16;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
            int y = ground(s, x, z);
            if (y == Integer.MIN_VALUE) continue;
            if (edge && !(x == x0 && Math.abs(z - CZ) <= 1)) {
                s.set(x, y + 1, z, (x + z) % 4 == 0 ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.SPRUCE_FENCE);
                if ((x + z) % 12 == 0) s.set(x, y + 2, z, Blocks.LANTERN);
            } else if (s.roll(x, y, z, 1440) < 0.18) s.set(x, y, z, Blocks.COARSE_DIRT);
        }
        for (int[] bale : new int[][] {{42, -4}, {44, -4}, {43, -5}, {47, 9}, {41, 12}}) {
            int x = CX + bale[0], z = CZ + bale[1];
            s.set(x, F, z, Blocks.HAY_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            s.set(x + 1, F, z, Blocks.HAY_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        }
        for (int z = CZ + 2; z <= CZ + 4; z++) s.set(CX + 49, F, z, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
    }

    // ---- The knoll's face ----------------------------------------------------------------------------

    /** Where levelling left bare rock on the slopes round the house and the mill, it is grown over, with a bush here and there. */
    private static void green(Sculpt s) {
        BlockState bush = Blocks.AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        BlockState bloom = Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int x = CX + 4; x <= CX + 46; x++) for (int z = CZ - 48; z <= CZ + 40; z++) {
            if (z - CZ > -12 && (z - CZ < 22 || x - CX < 30)) continue;
            for (int y = G; y <= RanchLand.KNOLL + 2; y++) {
                BlockState there = s.v.at(x, y, z);
                if (!(there.is(Blocks.STONE) || there.is(Blocks.ANDESITE) || there.is(Blocks.GRANITE) || there.is(Blocks.DIORITE) || there.is(Blocks.COAL_ORE) || there.is(Blocks.IRON_ORE) || there.is(Blocks.COPPER_ORE))) continue;
                boolean out = s.v.isAir(x, y + 1, z);
                for (Direction d : Direction.Plane.HORIZONTAL) out |= s.v.isAir(x + d.getStepX(), y, z + d.getStepZ());
                if (!out) continue;
                boolean top = s.v.isAir(x, y + 1, z);
                s.set(x, y, z, top ? Blocks.GRASS_BLOCK : s.roll(x, y, z, 1495) < 0.75 ? Blocks.MOSS_BLOCK : Blocks.MOSSY_COBBLESTONE);
                double r = s.roll(x, y, z, 1496);
                if (!top) continue;
                if (r < 0.12) s.set(x, y + 1, z, r < 0.04 ? bloom : bush);
                else if (r < 0.3) Lodge.flower(s, x, y + 1, z);
                else if (r < 0.55) s.set(x, y + 1, z, Blocks.SHORT_GRASS);
            }
        }
    }

    // ---- Trees and ways ---------------------------------------------------------------------------

    private static void trees(Sculpt s) {
        int[][] pines = {{54, -18}, {58, -8}, {55, 6}, {60, 14}, {55, -28}, {48, -44}, {40, -54}, {55, -48}, {62, -38}, {50, -60}, {36, -62}, {63, 2}, {52, 24}, {50, 34}, {46, -34}, {38, -48}};
        for (int[] p : pines) {
            int x = CX + p[0], z = CZ + p[1], y = ground(s, x, z);
            if (y != Integer.MIN_VALUE) Wilds.spruce(s, x, y + 1, z, 10 + (int) (s.roll(x, y, z, 1480) * 9));
        }
        int[][] oaks = {{11, -44}, {44, -20}, {44, 22}, {20, 34}, {-22, 24}, {42, -44}, {48, 44}, {32, 46}};
        for (int[] p : oaks) {
            int x = CX + p[0], z = CZ + p[1], y = ground(s, x, z);
            if (y != Integer.MIN_VALUE) Wilds.oak(s, x, y + 1, z, 7 + (int) (s.roll(x, y, z, 1481) * 4), 3.4 + s.roll(x, y, z, 1482) * 1.5, false);
        }
        // Blossom by the gate.
        BlockState cherry = Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int[] p : new int[][] {{-27, 11}, {-26, -12}, {-26, 19}, {-24, -20}}) {
            int x = CX + p[0], z = CZ + p[1], y = ground(s, x, z);
            if (y == Integer.MIN_VALUE) continue;
            Garden.limb(s, Blocks.CHERRY_LOG, new Vec3(x + 0.5, y, z + 0.5), new Vec3(x + 0.5, y + 4, z + 0.5), 0);
            Garden.cushion(s, x + 0.5, y + 4.8, z + 0.5, 2.4, 1.7, cherry, cherry, 0, 0.15);
        }
        // Flowers in drifts over the ground that was levelled for all this.
        for (int x = CX - 30; x <= CX + 52; x++) for (int z = CZ - 48; z <= CZ + 48; z++) {
            if (Math.max(Math.abs(x - CX), Math.abs(z - CZ)) <= HubRanch.FENCE + 1) continue;
            int y = ground(s, x, z);
            if (y == Integer.MIN_VALUE || !s.v.isAir(x, y + 1, z) || !s.v.at(x, y, z).is(Blocks.GRASS_BLOCK)) continue;
            double r = s.roll(x, y, z, 1490);
            if (r < 0.1) s.set(x, y + 1, z, Blocks.SHORT_GRASS);
            else if (r < 0.125) Lodge.flower(s, x, y + 1, z);
        }
    }

    /** Gravel from the gaps in the fence to the house, the pond and the windmill. */
    private static void ways(Sculpt s) {
        way(s, new int[][] {{14, -13}, {17, -14}, {23, -19}, {25, -20}});
        way(s, new int[][] {{11, 11}, {15, 16}, {10, 26}});
        way(s, new int[][] {{15, 16}, {19, 28}, {32, 31}});
        way(s, new int[][] {{36, 0}, {37, 4}});
    }

    private static void way(Sculpt s, int[][] points) {
        for (int i = 0; i + 1 < points.length; i++) {
            double x0 = CX + points[i][0], z0 = CZ + points[i][1], x1 = CX + points[i + 1][0], z1 = CZ + points[i + 1][1];
            double far = Math.hypot(x1 - x0, z1 - z0);
            for (double t = 0; t <= far; t += 0.5) {
                double x = x0 + (x1 - x0) * t / far, z = z0 + (z1 - z0) * t / far;
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    int px = (int) Math.floor(x + dx * 0.8), pz = (int) Math.floor(z + dz * 0.8);
                    int y = s.top(px, pz, G + 8, G - 2);
                    while (y != Integer.MIN_VALUE && y > G - 2 && !s.v.isFull(px, y, pz)) y = s.top(px, pz, y - 1, G - 2);
                    if (y == Integer.MIN_VALUE || !Wilds.soil(s.v.at(px, y, pz))) continue;
                    s.set(px, y, pz, Wilds.PATH);
                    if (!s.v.isFull(px, y + 1, pz) && s.v.at(px, y + 1, pz).canBeReplaced()) s.set(px, y + 1, pz, Sculpt.AIR);
                }
            }
        }
    }
}
