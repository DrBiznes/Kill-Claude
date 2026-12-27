package com.killclaude.rooms.content.hub;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Plot.Kind;
import com.killclaude.rooms.level.Plot.Reach;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Wilds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** Under the hub: Claude's first mine, which comes out of the north cliff over the sea (docs/HUB.md §2). */
final class Underground {
    private Underground() {}

    /** The mine's way, floor height at each bend: in at the mine yard, down past the cave, out over the sea. */
    private static final Vec3[] WAY = {new Vec3(34.5, 139, -108), new Vec3(34.5, 138, -114), new Vec3(35.5, 128, -132), new Vec3(40, 124, -140), new Vec3(43, 118, -151), new Vec3(43, 118, -174)};
    /** A dead end somebody has been walking round in for a while. */
    private static final int LOST_X = 9, LOST_Y = 124, LOST_Z = -132;

    /** The cave's water, up to here. */
    private static final int POOL = 126;

    static void mine(Site site, Sculpt s) {
        Vec3[] middle = new Vec3[WAY.length];
        for (int i = 0; i < WAY.length; i++) middle[i] = WAY[i].add(0, 1.6, 0);
        Sdf way = Sdf.tube(2.7, middle);
        Sdf cave = Sdf.ellipsoid(30, 132, -133, 12, 8, 9).rough(1001, 5, 1.8);
        Sdf lost = Sdf.tube(2.3, new Vec3(24, 129.6, -134), new Vec3(16, 128, -138), new Vec3(LOST_X + 0.5, LOST_Y + 3, LOST_Z + 0.5)).union(Sdf.ellipsoid(LOST_X + 0.5, LOST_Y + 3.4, LOST_Z + 0.5, 5.5, 3.6, 5.5)).rough(1002, 3, 0.5);
        // It ends in a window as wide as a room.
        Sdf window = Sdf.ellipsoid(43, 120.5, -172, 6.5, 4.5, 9);
        Sdf open = way.union(cave).union(lost).union(window);
        // The land is hollow under its skin, so the walls have to be put there first.
        s.fillAir(open.grow(4).and(Sdf.box(-20, 100, -172, 80, 170, -112)), Wilds.ROCK);
        s.carve(open.and(Sdf.box(-20, 100, -190, 80, 170, -106)));
        // A floor you can walk: never steeper than a step at a time.
        for (int i = 0; i + 1 < WAY.length; i++) {
            Vec3 a = WAY[i], b = WAY[i + 1];
            int n = (int) (a.distanceTo(b) * 3);
            for (int k = 0; k <= n; k++) {
                Vec3 p = a.lerp(b, k / (double) n);
                int y = (int) Math.floor(p.y) - 1;
                for (int dx = -1; dx <= 1; dx++) {
                    int x = (int) Math.floor(p.x) + dx, z = (int) Math.floor(p.z);
                    s.box(x, y - 2, z, x, y - 1, z, Wilds.ROCK);
                    s.set(x, y, z, Mix.patches(Blocks.GRAVEL, 2, Blocks.COBBLESTONE, 3, Blocks.STONE, 2));
                    for (int h = 1; h <= 3; h++) if (!s.v.isAir(x, y + h, z)) s.set(x, y + h, z, Sculpt.AIR);
                }
            }
        }
        geode(s);
        // The cave has a pool, moss and something growing from the roof.
        for (int x = 14; x <= 46; x++) {
            for (int z = -146; z <= -120; z++) {
                for (int y = 140; y >= 122; y--) {
                    if (cave.at(x + 0.5, y + 0.5, z + 0.5) > 0 || !s.v.isAir(x, y, z)) continue;
                    if (y <= POOL) s.set(x, y, z, Land.WATER);
                    else if (!s.v.isAir(x, y - 1, z)) {
                        Block under = s.v.at(x, y - 1, z).getBlock();
                        if (under != Blocks.GRAVEL && under != Blocks.COBBLESTONE && under != Blocks.WATER && s.roll(x, y, z, 1003) < 0.75) s.set(x, y - 1, z, Blocks.MOSS_BLOCK);
                    } else if (!s.v.isAir(x, y + 1, z) && s.v.isFull(x, y + 1, z) && s.roll(x, y, z, 1004) < 0.1) {
                        int len = 1 + (int) (s.roll(x, y, z, 1005) * 4);
                        for (int h = 0; h < len; h++) {
                            boolean tip = h == len - 1;
                            if (!s.v.isAir(x, y - h, z) || !s.v.isAir(x, y - h - 2, z)) break;
                            s.set(x, y - h, z, (tip ? Blocks.CAVE_VINES : Blocks.CAVE_VINES_PLANT).defaultBlockState().setValue(BlockStateProperties.BERRIES, s.roll(x, y - h, z, 1006) < 0.6));
                            if (tip) break;
                        }
                    }
                }
            }
        }
        // Where the lost one stands: level, with a torch that has not helped.
        s.box(LOST_X - 2, LOST_Y - 1, LOST_Z - 2, LOST_X + 2, LOST_Y, LOST_Z + 2, Blocks.STONE);
        s.clear(LOST_X - 2, LOST_Y + 1, LOST_Z - 2, LOST_X + 2, LOST_Y + 3, LOST_Z + 2);
        site.plots.add(new Plot("lost_claude", Kind.EASTER_EGG, LOST_X, LOST_Y, LOST_Z, 2, Direction.EAST, new BlockPos(LOST_X + 1, LOST_Y + 1, LOST_Z), Reach.HIDDEN));
        // Props of oak, a lantern on every other one.
        for (int i = 0; i < 9; i++) {
            double t = (i + 0.4) / 9 * (WAY.length - 1);
            Vec3 p = WAY[(int) t].lerp(WAY[(int) t + 1], t - (int) t);
            if (cave.at(p.x, p.y + 2, p.z) < 1.5) continue;
            int x = (int) Math.floor(p.x), y = (int) Math.floor(p.y), z = (int) Math.floor(p.z);
            for (int side = -2; side <= 2; side += 4) s.box(x + side, y - 1, z, x + side, y + 2, z, Blocks.OAK_FENCE);
            s.box(x - 2, y + 3, z, x + 2, y + 3, z, Blocks.OAK_PLANKS);
            if (i % 2 == 0) s.set(x + 1, y + 2, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
        // The mouth: timber, and a clear way in from the yard.
        for (int side = -3; side <= 3; side += 6) s.box(34 + side, 139, -110, 34 + side, 143, -110, Blocks.STRIPPED_OAK_LOG);
        s.box(30, 144, -110, 38, 144, -110, Blocks.STRIPPED_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        s.clear(32, 139, -112, 36, 142, -108);
        s.box(32, 138, -112, 36, 138, -109, Wilds.PATH);
    }

    /** A geode the mine broke into. It sits in the wall of the way out, open on the side of the path. */
    private static void geode(Sculpt s) {
        Vec3 c = new Vec3(50.5, 121, -146.5);
        BlockState[] rings = {Sculpt.AIR, Blocks.AMETHYST_BLOCK.defaultBlockState(), Blocks.CALCITE.defaultBlockState(), Blocks.SMOOTH_BASALT.defaultBlockState()};
        double[] out = {5.5, 7, 8.2, 9.4};
        for (int x = 45; x <= 60; x++) {
            for (int y = 111; y <= 131; y++) {
                for (int z = -156; z <= -137; z++) {
                    double d = new Vec3(x + 0.5, y + 0.5, z + 0.5).distanceTo(c);
                    for (int i = 0; i < 4; i++) {
                        if (d > out[i]) continue;
                        s.set(x, y, z, i == 1 && s.roll(x, y, z, 1020) < 0.12 ? Blocks.SEA_LANTERN.defaultBlockState() : rings[i]);
                        break;
                    }
                }
            }
        }
    }
}
