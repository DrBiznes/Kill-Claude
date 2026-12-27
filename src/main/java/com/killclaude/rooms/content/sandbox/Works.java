package com.killclaude.rooms.content.sandbox;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Beach;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.ScaffoldingBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

/**
 * What Claude is still busy with here, what the renovation did to it, and two things somebody left on the beach (docs/STORY.md §3 and
 * §3a, docs/layers/sandbox/PLACES.md §5). Each stands on the ground as it finds it: to move one, change its two numbers.
 */
final class Works {
    private Works() {}

    private static final int TURTLE_X = 104, TURTLE_Z = 126, PEGS_X = 60, PEGS_Z = 120, HALF_BRIDGE_X = -17, COPIES_X = -19, COPIES_Z = 121, DOOR_X = 64, DOOR_Z = -2, DIGING_X = -78, DIGING_Z = 100,
            SHELL_X = 98, SHELL_Z = 98, BOTTLE_X = 40, BOTTLE_Z = 66;

    static void build(Site site, Sculpt s) {
        evenBigger(s);
        turtle(site, s);
        halfBridge(site, s);
        scaffold(s);
        copies(site, s);
        doorInADune(site, s);
        diging(s);
        shell(site, s);
        bottle(site, s);
    }

    private static int ground(Sculpt s, int x, int z) {
        return s.top(x, z, 80, 20);
    }

    // ---- Claude is still building --------------------------------------------------------------------

    /** The next castle, pegged out with string, and its first tower. */
    private static void evenBigger(Sculpt s) {
        int wide = 30, deep = 18;
        for (int k = 0; k <= wide; k++) for (int side = 0; side < 4; side++) {
            int x = side < 2 ? PEGS_X + k : side == 2 ? PEGS_X : PEGS_X + wide, z = side == 0 ? PEGS_Z : side == 1 ? PEGS_Z + deep : PEGS_Z + k * deep / wide;
            int y = ground(s, x, z);
            boolean peg = k % 10 == 0;
            if (s.v.isAir(x, y + 1, z)) s.set(x, y + 1, z, peg ? Blocks.STRIPPED_BIRCH_LOG : Blocks.WHITE_CARPET);
        }
        int tx = PEGS_X + 8, tz = PEGS_Z + 9, y = ground(s, tx, tz);
        Massing.turnedOut(s, tx, tz, y, 7, 5, 4, 0);
        // The mould it came out of, a workbench and the next load.
        int mx = PEGS_X + 19, mz = PEGS_Z + 4, my = ground(s, mx, mz);
        s.fill(Sdf.cone(mx + 0.5, mz + 0.5, 2.6, 3.4, my + 1, my + 4), Mix.of(Blocks.LIGHT_BLUE_CONCRETE));
        s.carve(Sdf.cone(mx + 0.5, mz + 0.5, 1.7, 2.4, my + 2, my + 5));
        s.fill(Sdf.cylinder(mx + 0.5, mz + 0.5, 1.9, my + 2, my + 3), Beach.SAND);
        int wx = PEGS_X + 22, wy = ground(s, wx, tz);
        s.set(wx, wy + 1, tz, Blocks.CRAFTING_TABLE);
        s.set(wx, wy + 2, tz, Blocks.LANTERN);
        int cy = ground(s, wx + 1, tz + 1);
        s.set(wx + 1, cy + 1, tz + 1, Blocks.SMOOTH_SANDSTONE);
        s.set(wx + 1, cy + 2, tz + 1, Blocks.CUT_SANDSTONE);
        s.note(wx - 1, ground(s, wx - 1, tz - 3) + 1, tz - 3, "killclaude.sign.sandbox.bigger", 2);
    }

    /** A turtle patted out of sand. Everything but the head. */
    private static void turtle(Site site, Sculpt s) {
        int g = Integer.MIN_VALUE;
        for (int dx = -5; dx <= 5; dx += 5) for (int dz = -5; dz <= 5; dz += 5) g = Math.max(g, ground(s, TURTLE_X + dx, TURTLE_Z + dz));
        double cx = TURTLE_X + 0.5, cz = TURTLE_Z + 0.5;
        // Four flippers, a stump of a tail, and a neck that stops.
        for (int side = -1; side <= 1; side += 2) {
            s.fill(Sdf.ellipsoid(cx - 6, g + 0.5, cz + side * 7, 3, 1.6, 4.6), Beach.SOIL);
            s.fill(Sdf.ellipsoid(cx + 6, g + 0.5, cz + side * 6.5, 2.4, 1.5, 3.4), Beach.SOIL);
        }
        s.fill(Sdf.capsule(new Vec3(cx + 8, g + 1, cz), new Vec3(cx + 10.5, g + 1, cz), 1), Beach.SOIL);
        s.fill(Sdf.capsule(new Vec3(cx - 6, g + 2, cz), new Vec3(cx - 10, g + 3, cz), 1.9).cut(Sdf.box(cx - 20, 0, cz - 9, cx - 10.5, 200, cz + 9)), Beach.SOIL);
        s.fill(Sdf.ellipsoid(cx, g, cz, 9, 6.6, 7.4), (x, y, z, seed, depth) -> {
            // Plates of a shell: seams between hexagons, seen from above.
            double u = (x + 0.5 - cx) / 4.4, v = (z + 0.5 - cz) / 3.8, w = u + (Math.floorMod((int) Math.round(v), 2) == 0 ? 0 : 0.5);
            boolean seam = Math.abs(w - Math.round(w)) > 0.38 || Math.abs(v - Math.round(v)) > 0.38;
            return (seam ? Blocks.SMOOTH_SANDSTONE : Blocks.CUT_RED_SANDSTONE).defaultBlockState();
        });
        int nx = TURTLE_X - 13, ny = ground(s, nx, TURTLE_Z);
        // The head's sand is already there.
        s.fill(Sdf.cone(nx + 0.5, TURTLE_Z + 5.5, 2.6, 0.6, ny, ny + 2), Beach.SOIL);
        s.note(nx - 1, ground(s, nx - 1, TURTLE_Z) + 1, TURTLE_Z, "killclaude.sign.sandbox.turtle", 1);
        site.camera("turtle", TURTLE_X - 17, g + 13, TURTLE_Z - 14, TURTLE_X, g + 2, TURTLE_Z);
    }

    /** A second bridge, as far as the sticks went. It ends over the middle, where nobody can jump on from. */
    private static void halfBridge(Site site, Sculpt s) {
        int x = HALF_BRIDGE_X, z0 = 96;
        while (z0 > 70 && ground(s, x, z0 - 1) >= Sandbox.BEACH - 1) z0--;
        int y = ground(s, x, z0 + 1), end = z0 - 13;
        for (int z = z0 + 1; z >= end; z--) {
            boolean last = z < end + 4;
            for (int w = -2; w <= 2; w++) if (!last || s.roll(x + w, z, 0, 63) < 0.55) s.set(x + w, y, z, z % 4 == 0 ? Blocks.BIRCH_PLANKS : Blocks.STRIPPED_BIRCH_WOOD);
            for (int w = -3; w <= 3; w += 6) if (!last) {
                if (Math.floorMod(z, 6) == 0) s.box(x + w, y - 1, z, x + w, y + 2, z, Blocks.STRIPPED_ACACIA_LOG);
                else s.set(x + w, y + 1, z, Blocks.ACACIA_FENCE);
            }
        }
        for (int w = -3; w <= 3; w += 6) for (int k = y - 2; k > 0 && s.v.isAir(x + w, k, z0 - 8); k--) s.set(x + w, k, z0 - 8, Blocks.STRIPPED_ACACIA_LOG);
        // The rest of the sticks.
        int px = x - 7, pz = z0 + 4, py = ground(s, px, pz);
        for (int row = 0; row < 3; row++) for (int k = row; k < 5 - row; k++) for (int along = 0; along < 6; along++) {
            int at = pz + along;
            for (int under = py; under > py - 4 && s.v.isAir(px + k, under, at); under--) s.set(px + k, under, at, Beach.SOIL);
            s.set(px + k, py + 1 + row, at, Blocks.STRIPPED_BIRCH_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        }
        s.note(x, y + 1, z0 - 5, "killclaude.sign.sandbox.bridge", 2);
        site.camera("half_bridge", x + 15, y + 7, z0 + 6, x, y, z0 - 8);
    }

    /** Round the tower whose top is still to come. */
    private static void scaffold(Sculpt s) {
        int y = Sandbox.COURT + 1;
        // As the game keeps it where every pole stands on the ground. Here the hill's edge falls away under some of them.
        for (int x = 29; x <= 33; x++) for (int z = 17; z <= 21; z++) for (int under = y - 1; under > y - 12 && s.v.isAir(x, under, z); under--) s.set(x, under, z, Beach.SOIL);
        s.box(30, y, 18, 32, y + 26, 20, Blocks.SCAFFOLDING.defaultBlockState().setValue(ScaffoldingBlock.DISTANCE, 0));
        s.box(29, y + 27, 17, 33, y + 27, 21, Sculpt.slab(Blocks.BIRCH_SLAB, false));
    }

    // ---- The renovation ------------------------------------------------------------------------------

    /** One small castle, and the same one three times more, in a row to the left of the way in. */
    private static void copies(Site site, Sculpt s) {
        for (int i = 0; i < 4; i++) Places.smallCastle(s, COPIES_X, COPIES_Z + i * 6, 3);
        int x = COPIES_X + 4, z = COPIES_Z + 9, y = ground(s, x, z) + 1;
        s.sign(x, y, z, Direction.EAST, "killclaude.sign.sandbox.order_copies", 4);
        s.set(x, ground(s, x, z + 1) + 1, z + 1, Blocks.SEA_LANTERN);
        // The gray tower's own order, by the road round the castle.
        int tx = -36, tz = 30, ty = ground(s, tx, tz) + 1;
        s.sign(tx, ty, tz, Direction.SOUTH, "killclaude.sign.sandbox.order_tower", 4);
        s.set(tx - 1, ground(s, tx - 1, tz) + 1, tz, Blocks.SEA_LANTERN);
        site.camera("copies", COPIES_X + 17, y + 5, COPIES_Z + 15, COPIES_X, y + 1, COPIES_Z + 8);
    }

    /** A dune with a door. It opens on sand. */
    private static void doorInADune(Site site, Sculpt s) {
        int x = DOOR_X, z = DOOR_Z, g = ground(s, x - 5, z);
        s.fill(Sdf.ellipsoid(x + 0.5, g - 0.5, z + 0.5, 5.4, 5.6, 7.5), Beach.SAND);
        s.box(x - 5, g + 1, z - 1, x - 4, g + 3, z + 1, Blocks.LIGHT_GRAY_CONCRETE);
        for (DoubleBlockHalf half : DoubleBlockHalf.values()) {
            int y = g + (half == DoubleBlockHalf.LOWER ? 1 : 2);
            s.set(x - 5, y, z, Blocks.ACACIA_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST).setValue(DoorBlock.HALF, half));
            s.set(x - 4, y, z, Blocks.SMOOTH_SANDSTONE);
        }
        s.clear(x - 7, g + 1, z - 1, x - 6, g + 3, z + 1);
        for (int k = -1; k <= 1; k++) s.set(x - 6, g, z + k, Blocks.LIGHT_GRAY_CONCRETE);
        s.sign(x - 6, g + 1, z + 2, Direction.WEST, "killclaude.sign.sandbox.order_door", 4);
        // Nothing here may slide when somebody opens it.
        for (int dx = -6; dx <= 6; dx++) for (int dz = -8; dz <= 8; dz++) for (int y = g; y <= g + 6; y++) if (s.v.at(x + dx, y, z + dz).is(Blocks.SAND) && !s.v.isAir(x + dx, y + 1, z + dz)) s.set(x + dx, y, z + dz, Blocks.SANDSTONE);
        site.camera("dune_door", x - 13, g + 9, z + 3, x - 4, g + 1, z);
    }

    private static void diging(Sculpt s) {
        int y = ground(s, DIGING_X, DIGING_Z) + 1;
        s.sign(DIGING_X, y, DIGING_Z, Direction.NORTH, "killclaude.sign.sandbox.diging", 4);
        s.set(DIGING_X + 1, ground(s, DIGING_X + 1, DIGING_Z) + 1, DIGING_Z, Blocks.SEA_LANTERN);
    }

    // ---- Left on the beach ----------------------------------------------------------------------------

    /** You can hear the sea in it, and other things. */
    private static void shell(Site site, Sculpt s) {
        int g = ground(s, SHELL_X, SHELL_Z);
        double cy = g + 2.6, cz = SHELL_Z + 0.5;
        // A long spiral lying on its side: ridges that get smaller towards its tip.
        s.fill(Sdf.of(new double[] {SHELL_X - 1, g - 3, SHELL_Z - 5, SHELL_X + 15, g + 8, SHELL_Z + 6}, (x, y, z) -> {
            double t = (x - SHELL_X) / 14, r = 3.7 * (1 - t) + 0.4, ridge = 0.55 * Math.abs(Math.sin((x - SHELL_X) * 1.05)) * (1 - t);
            return Math.max(Math.hypot(y - cy + t * 1.5, z - cz) - r - ridge, Math.max(-t, t - 1) * 14);
        }), (x, y, z, seed, depth) -> {
            double turn = (x - SHELL_X) * 1.05 / Math.PI + Math.atan2(z + 0.5 - cz, y + 0.5 - cy) / Math.PI / 2;
            return (turn - Math.floor(turn) < 0.4 ? Blocks.PINK_TERRACOTTA : Blocks.CALCITE).defaultBlockState();
        });
        // Its mouth, at the height of an ear, towards the road.
        s.carve(Sdf.of(new double[] {SHELL_X - 1, g, SHELL_Z - 4, SHELL_X + 3, g + 7, SHELL_Z + 5}, (x, y, z) -> Math.max(Math.hypot((y - cy + 0.4) / 2.3, (z - cz) / 1.9) - 1, x - SHELL_X - 1.9)));
        s.fillAir(Sdf.box(SHELL_X + 1, g + 1, SHELL_Z - 2, SHELL_X + 1, g + 5, SHELL_Z + 2), Mix.of(Blocks.PINK_CONCRETE));
        BlockPos mouth = new BlockPos(SHELL_X + 1, g + 2, SHELL_Z);
        s.clear(SHELL_X - 2, g + 1, SHELL_Z - 1, SHELL_X, g + 3, SHELL_Z + 1);
        site.interacts.add(new Site.Interact("shell", mouth, (live, player) -> {
            int heard = live.facts().add("trace", "shell", 1) - 1;
            live.sound(mouth, SoundEvents.AMBIENT_UNDERWATER_LOOP_ADDITIONS, 1, 1.2f);
            player.displayClientMessage(Component.translatable("killclaude.trace.sandbox.shell." + (heard % 4 + 1)), true);
        }));
        site.camera("shell", SHELL_X - 8, g + 5, SHELL_Z + 13, SHELL_X + 5, g + 2, SHELL_Z);
    }

    /** A bottle in the river of sand, with a note that came a long way. */
    private static void bottle(Site site, Sculpt s) {
        int g = ground(s, BOTTLE_X, BOTTLE_Z);
        Vec3 a = new Vec3(BOTTLE_X + 0.5, g + 0.9, BOTTLE_Z + 0.5), b = a.add(4, 1.4, 1), c = b.add(2.6, 0.9, 0.65);
        s.fill(Sdf.capsule(a, b, 1.7), Mix.of(Blocks.LIME_STAINED_GLASS));
        s.carve(Sdf.capsule(a, b, 0.8));
        s.fill(Sdf.capsule(b, c, 0.7), Mix.of(Blocks.LIME_STAINED_GLASS));
        s.set((int) Math.floor(c.x) + 1, (int) Math.floor(c.y), (int) Math.floor(c.z), Blocks.STRIPPED_BIRCH_WOOD);
        s.box(BOTTLE_X + 1, g + 1, BOTTLE_Z, BOTTLE_X + 2, g + 1, BOTTLE_Z, Blocks.WHITE_WOOL);
        int nz = BOTTLE_Z - 3;
        s.note(BOTTLE_X + 1, ground(s, BOTTLE_X + 1, nz) + 1, nz, "killclaude.sign.sandbox.bottle", 3);
        site.camera("bottle", BOTTLE_X - 3, g + 5, BOTTLE_Z - 7, BOTTLE_X + 2, g + 1, BOTTLE_Z);
    }
}
