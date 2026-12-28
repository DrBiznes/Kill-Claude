package com.killclaude.rooms.content.cold_storage;

import com.killclaude.combat.Move;
import com.killclaude.physics.rope.RopeLook;
import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Frost;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.phys.Vec3;

/** Cold Storage's six secrets, two for each move (docs/ROOMS_AND_PUZZLES.md §2d). Each is seen from a path and lets you out without a move. */
final class ColdSecrets {
    private ColdSecrets() {}

    /** Floor of the two alleys on the ice, and of the lofts over them. */
    private static final int FLOOR = ColdStorage.LAKE, LOFT = FLOOR + 8;
    /** The two stacks: middle, and height of the top. One stands off the mountain's shelves, the other off the hotel's hill. */
    private static final int[] TOWER_EAST = {72, 12, 88}, TOWER_WEST = {-72, -8, 90};
    private static final int[] IGLOO = {-61, -75};

    /** Whether nothing else may grow or stand here. */
    static boolean near(int x, int z) {
        return Math.hypot(x - TOWER_EAST[0], z - TOWER_EAST[1]) < 9 || Math.hypot(x - TOWER_WEST[0], z - TOWER_WEST[1]) < 9 || Math.hypot(x - IGLOO[0], z - IGLOO[1]) < 10
                || Math.abs(x) > 54 && Math.abs(x) < 75 && Math.abs(z - (x < 0 ? 20 : 30)) < 7 || Math.hypot(x + 34, z - 20) < 6;
    }

    static void build(Site site) {
        Sculpt s = site.sculpt;
        tower(site, "tower_east", TOWER_EAST, Direction.NORTH);
        tower(site, "tower_west", TOWER_WEST, Direction.EAST);
        warehouse(site, "warehouse_west", -62, 20, -1);
        warehouse(site, "warehouse_east", 62, 30, 1);
        cellar(site, "thin_ice", -34, 20, ColdStorage.LAKE);
        igloo(site, s);
    }

    /** A stack of rock that the sea left standing, too far from anything as high to jump, too steep to climb. */
    private static void tower(Site site, String id, int[] at, Direction faces) {
        Sculpt s = site.sculpt;
        int x = at[0], z = at[1], top = at[2], foot = ColdStorage.LAKE - 2;
        s.fill(Sdf.lathe(x + 0.5, z + 0.5, 7, foot, top, h -> {
            double up = (h - foot) / (double) (top - foot);
            return up > 0.84 ? 3.1 : 2.2 + 3 * Math.pow(1 - Math.min(1, Math.max(0, up)), 2.2) + Math.sin(h * 0.9) * 0.35;
        }), Frost.GRANITE);
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 2.7, top, top), Frost.SNOW);
        for (int side = -1; side <= 1; side += 2) s.set(x, top + 1, z + side * 2, Blocks.LANTERN);
        site.secret(id, x, top + 1, z, faces, Move.LEAP);
    }

    /** Two narrow warehouses with an alley of two blocks between them, and a loft over its end with a window, so its chest is seen from below. {@code in} is the way into the alley, along x. */
    private static void warehouse(Site site, String id, int face, int z, int in) {
        Sculpt s = site.sculpt;
        Block wall = in > 0 ? BuildingBlocks.CLAPBOARD_RED.get() : BuildingBlocks.CLAPBOARD_SLATE.get(), corner = Blocks.WHITE_CONCRETE;
        for (int d = -6; d <= 9; d++) {
            if (d >= 0) {
                s.box(face + d * in, FLOOR - 1, z - 3, face + d * in, FLOOR + 1, z + 4, Blocks.STONE_BRICKS);
                s.box(face + d * in, FLOOR + 2, z - 3, face + d * in, LOFT + 5, z + 4, wall);
            }
            s.clear(face + d * in, FLOOR + 1, z, face + d * in, FLOOR + 3, z + 1);
            s.box(face + d * in, FLOOR, z, face + d * in, FLOOR, z + 1, Frost.COBBLES);
        }
        s.box(face + 7 * in, FLOOR + 1, z, face + 9 * in, LOFT + 5, z + 1, wall);
        for (int d : new int[] {0, 9}) for (int w : new int[] {-3, 4}) s.box(face + d * in, FLOOR + 2, z + w, face + d * in, LOFT + 5, z + w, corner);
        // Up between the walls at its end.
        for (int d = 5; d <= 6; d++) s.clear(face + d * in, FLOOR + 1, z, face + d * in, LOFT + 3, z + 1);
        for (int d = 1; d <= 6; d++) s.clear(face + d * in, LOFT + 1, z - 1, face + d * in, LOFT + 3, z + 2);
        for (int d = 1; d <= 4; d++) s.box(face + d * in, LOFT, z - 1, face + d * in, LOFT, z + 2, Frost.DECK);
        s.box(face, LOFT + 1, z, face, LOFT + 2, z + 1, Blocks.IRON_BARS);
        s.set(face + 6 * in, LOFT + 1, z + 2, Blocks.LANTERN);
        s.set(face + 4 * in, FLOOR, z, Blocks.OCHRE_FROGLIGHT);
        // Windows, a beam with a rope to haul things up by, and a roof along the alley.
        for (int d : new int[] {3, 6}) for (int w : new int[] {-3, 4}) for (int up : new int[] {4, 9}) s.box(face + d * in, FLOOR + up, z + w, face + d * in, FLOOR + up + 1, z + w, Blocks.OCHRE_FROGLIGHT);
        for (int d = -3; d <= 0; d++) s.set(face + d * in, LOFT + 4, z, Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.X));
        s.rope(new Vec3(face - 2.5 * in + (in > 0 ? 0 : 1), LOFT + 4, z + 0.5), new Vec3(face - 2.5 * in + (in > 0 ? 0 : 1), LOFT - 2, z + 0.5), 0, RopeLook.ROPE);
        for (int d = -1; d <= 10; d++) for (int row = 0; row <= 4; row++) {
            int x = face + d * in, y = LOFT + 6 + row;
            if (d >= 0 && d <= 9 && row > 0) s.box(x, y - 1, z - 3 + row, x, y - 1, z + 4 - row, wall);
            if (row == 4) s.box(x, y, z, x, y, z + 1, BuildingBlocks.SHINGLES_SNOWY.slab().get());
            else for (int side : new int[] {0, 1}) s.set(x, y, side == 0 ? z - 4 + row : z + 5 - row, Sculpt.stairs(BuildingBlocks.SHINGLES_SNOWY.stairs().get(), side == 0 ? Direction.SOUTH : Direction.NORTH, false));
        }
        site.secret(id, face + 3 * in, LOFT + 1, z, in > 0 ? Direction.WEST : Direction.EAST, Move.WALL_KICK);
    }

    /** Thin ice with light under it, over a hollow with a ladder out. */
    private static void cellar(Site site, String id, int x, int z, int ground) {
        Sculpt s = site.sculpt;
        int floor = ground - 6;
        s.box(x - 3, floor - 1, z - 3, x + 3, ground - 1, z + 6, Blocks.PACKED_ICE);
        s.box(x - 2, floor, z - 1, x + 2, floor, z + 5, Blocks.SNOW_BLOCK);
        s.clear(x - 2, floor + 1, z - 1, x + 2, floor + 4, z + 5);
        s.clear(x - 1, floor + 5, z - 1, x + 1, ground, z + 1);
        for (int y = floor + 1; y < ground; y++) s.set(x, y, z - 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
        s.box(x - 2, ground, z - 2, x + 2, ground, z + 2, Blocks.SNOW_BLOCK);
        s.box(x - 1, ground, z - 1, x + 1, ground, z + 1, Blocks.LIGHT_BLUE_STAINED_GLASS);
        s.set(x, ground, z, Blocks.WHITE_STAINED_GLASS);
        site.lid(id, x - 1, ground, z - 1, x + 1, ground, z + 1);
        for (int side = -2; side <= 2; side += 4) s.set(x + side, floor + 1, z + 5, Blocks.LANTERN);
        // Up the ladder. The checks don't take one by themselves.
        site.route(x, floor + 1, z, x, ground + 1, z - 2);
        site.secret(id, x, floor + 1, z + 3, Direction.NORTH, Move.SLAM);
    }

    /** An igloo nobody gave a door. A drift leads up its back, and the crown of its roof is cracked. */
    private static void igloo(Site site, Sculpt s) {
        int x = IGLOO[0], z = IGLOO[1], ground = s.top(x, z, 90, 50);
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 8, ground - 7, ground), Frost.SNOW);
        s.carve(Sdf.cylinder(x + 0.5, z + 0.5, 8, ground + 1, ground + 9));
        Sdf inside = Sdf.ellipsoid(x + 0.5, ground + 0.5, z + 0.5, 4.6, 5, 4.6);
        s.fill(Sdf.ellipsoid(x + 0.5, ground + 0.5, z + 0.5, 6, 6.4, 6).and(Sdf.box(x - 8, ground + 1, z - 8, x + 9, ground + 9, z + 9)),
                (bx, by, bz, seed, depth) -> (Math.floorMod(by, 2) == 0 && Math.floorMod(bx + bz + by / 2 * 2, 4) == 0 ? Blocks.PACKED_ICE : Blocks.SNOW_BLOCK).defaultBlockState());
        s.carve(inside.and(Sdf.box(x - 8, ground + 1, z - 8, x + 9, ground + 9, z + 9)));
        int crown = ground + 6;
        s.clear(x - 1, crown - 1, z - 1, x + 1, crown + 1, z + 1);
        s.box(x - 1, crown, z - 1, x + 1, crown, z + 1, Blocks.LIGHT_BLUE_STAINED_GLASS);
        s.set(x, crown, z, Blocks.WHITE_STAINED_GLASS);
        // The drift up its back, a block at a time.
        for (int step = 0; step < 6; step++) for (int w = -1; w <= 1; w++) {
            int up = ground + 1 + step, out = z - 8 + step;
            for (int y = ground + 1; y <= up; y++) if (s.v.isAir(x + w, y, out)) s.set(x + w, y, out, Blocks.SNOW_BLOCK);
        }
        // Out again: a ladder inside, right under the edge of the hole.
        for (int y = ground + 1; y < crown; y++) {
            s.set(x, y, z - 2, Blocks.SNOW_BLOCK);
            s.set(x, y, z - 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
        }
        s.set(x - 3, ground + 1, z, Blocks.LANTERN);
        s.set(x + 3, ground + 1, z, Blocks.LANTERN);
        site.lid("igloo", x - 1, crown, z - 1, x + 1, crown, z + 1);
        site.route(x, ground + 1, z, x, crown + 1, z - 2);
        site.secret("igloo", x, ground + 1, z + 2, Direction.NORTH, Move.SLAM);
    }
}
