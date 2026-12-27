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

/** Under the hub: Claude's first mine, which comes out of the side of the world, and what the cut faces show (docs/HUB.md §3). */
final class Underground {
    private Underground() {}

    /** The mine's way, floor height at each bend: in at the mine yard, down past the cave, out over the clouds. */
    private static final Vec3[] WAY = {new Vec3(34.5, 139, -108), new Vec3(34.5, 138, -114), new Vec3(35.5, 128, -132), new Vec3(40, 124, -140), new Vec3(43, 118, -151), new Vec3(43, 118, -164)};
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
        Sdf window = Sdf.ellipsoid(43, 120.5, -161, 6.5, 4.5, 9);
        Sdf open = way.union(cave).union(lost).union(window);
        // The land is hollow under its skin, so the walls have to be put there first.
        s.fillAir(open.grow(4).and(Sdf.box(-20, 100, -164, 80, 170, -112)), Wilds.ROCK);
        s.carve(open.and(Sdf.box(-20, 100, -164, 80, 170, -106)));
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

    // ---- The cut -----------------------------------------------------------------------------------

    /** Things the cut went through. Each is a hollow in the face with something in it. */
    static void faces(Sculpt s) {
        // Seen from the strait, the light and the ranch's fence, then from the samples' side.
        geode(s);
        for (int i = 0; i < 40; i++) {
            int x = (int) (s.roll(i, 0, 0, 1010) * 320) - 160, z = (int) (s.roll(i, 0, 0, 1011) * 320) - 160, y = 78 + (int) (s.roll(i, 0, 0, 1012) * 24);
            // On a face: loaded here, and not a few steps further out.
            Direction out = null;
            for (Direction d : Direction.Plane.HORIZONTAL) if (ChunkEdge.in(x, z) && !ChunkEdge.in(x + d.getStepX() * 4, z + d.getStepZ() * 4)) out = d;
            if (out == null) continue;
            hollow(s, x, y, z, out, i % 4);
        }
    }

    private static void hollow(Sculpt s, int x, int y, int z, Direction out, int kind) {
        Vec3 c = new Vec3(x + 0.5, y + 0.5, z + 0.5);
        double along = 6 + s.roll(x, y, z, 1013) * 5;
        Direction side = out.getClockWise();
        Sdf cave = Sdf.capsule(c.add(side.getStepX() * -along, 0, side.getStepZ() * -along), c.add(side.getStepX() * along, 1.5, side.getStepZ() * along), 3).rough(1014 + x, 4, 1.3);
        Mix wall = Mix.of(kind == 1 ? Blocks.MOSS_BLOCK : Blocks.DEEPSLATE);
        double[] b = cave.bounds();
        for (int px = (int) b[0] - 2; px <= b[3] + 2; px++) {
            for (int py = (int) b[1] - 2; py <= b[4] + 2; py++) {
                for (int pz = (int) b[2] - 2; pz <= b[5] + 2; pz++) {
                    // Never touch the ground people walk on, nor the sea.
                    if (!ChunkEdge.in(px, pz) || py > 106 || s.v.at(px, py, pz).getFluidState().isSource()) continue;
                    double d = cave.at(px + 0.5, py + 0.5, pz + 0.5);
                    if (d <= 0) s.set(px, py, pz, Sculpt.AIR);
                    else if (d < 1.6) s.set(px, py, pz, wall);
                }
            }
        }
        Block light = kind == 0 ? Blocks.LAVA : kind == 1 ? Blocks.SHROOMLIGHT : kind == 2 ? Blocks.GLOW_LICHEN : Blocks.LANTERN;
        for (int i = (int) -along + 1; i < along; i++) {
            int px = x + side.getStepX() * i, pz = z + side.getStepZ() * i;
            if (!ChunkEdge.in(px, pz)) continue;
            int floor = s.top(px, pz, y + 1, y - 6);
            if (floor == Integer.MIN_VALUE || floor + 1 > 104) continue;
            if (kind == 0) s.set(px, floor, pz, i % 3 == 0 ? Blocks.MAGMA_BLOCK : light);
            else if (kind == 1 && i % 4 == 0) s.set(px, floor, pz, light);
            else if (kind == 3) {
                s.set(px, floor, pz, Blocks.OAK_PLANKS);
                s.set(px, floor + 1, pz, Math.floorMod(i, 6) == 0 ? light : Blocks.RAIL);
                if (light == Blocks.LANTERN && Math.floorMod(i, 6) != 0) s.set(px, floor + 1, pz, Blocks.RAIL.defaultBlockState().setValue(BlockStateProperties.RAIL_SHAPE,
                        side.getAxis() == Direction.Axis.X ? net.minecraft.world.level.block.state.properties.RailShape.EAST_WEST : net.minecraft.world.level.block.state.properties.RailShape.NORTH_SOUTH));
            }
        }
    }

    /** A geode, halved like the ones in a shop. It is in the island's side, across the strait. */
    private static void geode(Sculpt s) {
        int x = 112, z = 100;
        while (ChunkEdge.in(x, z)) x++;
        x--;
        Vec3 c = new Vec3(x + 0.5, 92.5, z + 4.5);
        BlockState[] rings = {Sculpt.AIR, Blocks.AMETHYST_BLOCK.defaultBlockState(), Blocks.CALCITE.defaultBlockState(), Blocks.SMOOTH_BASALT.defaultBlockState()};
        double[] out = {5.5, 7, 8.2, 9.4};
        for (int px = x - 10; px <= x; px++) {
            for (int py = 82; py <= 103; py++) {
                for (int pz = z - 6; pz <= z + 15; pz++) {
                    if (!ChunkEdge.in(px, pz) || s.v.at(px, py, pz).getFluidState().isSource()) continue;
                    double d = new Vec3(px + 0.5, py + 0.5, pz + 0.5).distanceTo(c);
                    for (int i = 0; i < 4; i++) {
                        if (d > out[i]) continue;
                        s.set(px, py, pz, i == 1 && s.roll(px, py, pz, 1020) < 0.12 ? Blocks.SEA_LANTERN.defaultBlockState() : rings[i]);
                        break;
                    }
                }
            }
        }
    }
}
