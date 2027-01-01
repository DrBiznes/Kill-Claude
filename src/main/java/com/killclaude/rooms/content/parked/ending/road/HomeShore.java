package com.killclaude.rooms.content.parked.ending.road;

import static com.killclaude.rooms.content.parked.ending.road.LongWay.SHORE;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Onb;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

/**
 * The last stretch (docs/FINALE.md §1d): Claude's own beach, and the street up through the town as Grok left it, to a door with his
 * name on it. Nothing attacks here.
 */
final class HomeShore {
    private HomeShore() {}

    private static final int END = SHORE - 134, WIDE = 46, SEA = 18;
    /** In front of the door, at foot height. */
    static final BlockPos DOOR = new BlockPos(0, ground(0, SHORE - 116) + 1, SHORE - 116);

    /** The middle of the street. */
    static double street(int z) {
        return z < SHORE - 100 ? 0 : Math.sin((z - SHORE) / 17.0) * 8 * Noise.step(0, 18, SHORE - z) * Noise.step(SHORE - 104, SHORE - 84, z);
    }

    static int ground(int x, int z) {
        double in = SHORE - z, up = 19 + 17 * Noise.step(8, 104, in), off = Math.abs(x - street(z));
        // The street is even; beside it the land rolls.
        double roll = (Noise.fbm(0x5407E, x / 22.0, z / 22.0, 3) - 0.5) * 8 * Noise.step(7, 22, off);
        return (int) Math.round(up + roll);
    }

    /** Where the island ends. */
    static boolean land(int x, int z) {
        double cx = x / (double) WIDE, cz = (z - (SHORE - 66)) / 70.0;
        return Math.hypot(cx, cz) + (Noise.fbm(0x15EA, x / 15.0, z / 15.0, 2) - 0.5) * 0.24 < 1 || Math.abs(x) < 7 && z < SHORE + 1 && z > SHORE - 40;
    }

    static void build(Site site) {
        Sculpt s = site.sculpt;
        Mix sand = Mix.patches(Blocks.SMOOTH_SANDSTONE, 4, Blocks.SANDSTONE, 2);
        s.terrain(-WIDE - 8, END - 6, WIDE + 8, SHORE + 6, (x, z) -> land(x, z) ? ground(x, z) : Integer.MIN_VALUE, 10,
                (x, y, z, seed, depth) -> (SHORE - z < 18 + Noise.at(seed, x / 6.0, 0, z / 6.0) * 8 ? sand : Math.abs(x - street(z)) < 3.4 ? Mix.patches(Blocks.CALCITE, 3, Blocks.SMOOTH_SANDSTONE, 3, Blocks.GRAY_CONCRETE, 1) : Onb.GROUND).at(x, y, z, seed, depth),
                Onb.SOIL, Onb.ROCK);
        town(s);
        house(s);
        // Half a step before every step of the street, so that nobody has to hop home.
        for (int z = SHORE; z > DOOR.getZ() + 8; z--) for (int x = -WIDE; x <= WIDE; x++) {
            if (Math.abs(x - street(z)) >= 3.4 || !land(x, z)) continue;
            int y = ground(x, z) + 1;
            if (ground(x, z - 1) == y && site.volume.isAir(x, y, z)) s.set(x, y, z, Blocks.SMOOTH_SANDSTONE_SLAB);
        }
        Onb.plants(s, -WIDE, 16, END, WIDE, 50, SHORE - 20, 0.35);
        site.arrival("shore", 0.5, ground(0, SHORE - 8) + 1, SHORE - 7.5, 180);
        site.route(0, LongWay.LOW + 1, LongWay.BOULEVARD + 5, 0, ground(0, SHORE - 8) + 1, SHORE - 8);
        site.camera("shore", 0.5, ground(0, SHORE - 6) + 5, SHORE - 2, 0, ground(0, SHORE - 60) + 4, SHORE - 60);
        site.camera("town", 0.5, ground(0, SHORE - 50) + 4, SHORE - 48, 0, ground(0, SHORE - 90) + 5, SHORE - 116);
        site.camera("door", 0.5, DOOR.getY() + 4, DOOR.getZ() + 14, 0, DOOR.getY() + 4, DOOR.getZ() - 4);
        site.camera("island", 70, 80, SHORE + 50, 0, 26, SHORE - 60);
    }

    /** Of a house in the town. */
    private static final int WIDTH = 9, DEPTH = 8;

    /** Where the houses stand: their low corners, on both sides of the street, from the beach up. */
    static List<BlockPos> homes() {
        List<BlockPos> out = new ArrayList<>();
        for (int z = SHORE - 34; z > SHORE - 100; z -= 15) {
            for (int side = -1; side <= 1; side += 2) {
                int at = z + side * 3, x = (int) Math.round(street(at)) + (side < 0 ? -7 - WIDTH : 7);
                out.add(new BlockPos(x, ground(side < 0 ? x + WIDTH : x, at + 3) + 1, at));
            }
        }
        return out;
    }

    /** Houses along the street. Grok has been at every one of them, a little more at each. */
    private static void town(Sculpt s) {
        int n = 0;
        for (BlockPos p : homes()) {
            int x = p.getX(), floor = p.getY() - 1, at = p.getZ();
            s.box(x - 1, floor - 5, at - 1, x + WIDTH, floor, at + DEPTH, Stuff.CLAUDE_FLOOR);
            s.clear(x - 1, floor + 1, at - 1, x + WIDTH, floor + 11, at + DEPTH);
            Stuff.cottage(s, x, floor + 1, at, WIDTH, DEPTH);
            ruin(s, n++, x, floor + 1, at, WIDTH, DEPTH);
        }
        // What he writes, and what they write back.
        String[] notes = {"like", "roof", "prompt", "signature", "stars", "home"};
        for (int i = 0; i < notes.length; i++) {
            int z = SHORE - 31 - i * 14, x = (int) Math.round(street(z)) + (i % 2 == 0 ? 5 : -5);
            s.clear(x, ground(x, z) + 1, z, x, ground(x, z) + 2, z);
            s.sign(x, ground(x, z) + 1, z, Direction.SOUTH, "killclaude.sign.long_way.town." + notes[i], 4);
        }
        for (int z = SHORE - 24; z > SHORE - 108; z -= 14) {
            int x = (int) Math.round(street(z)) + (Math.floorMod(z, 28) < 14 ? -5 : 5);
            Stuff.grokLamp(s, x, ground(x, z) + 1, z);
        }
    }

    private static void ruin(Sculpt s, int n, int x, int feet, int z, int w, int d) {
        // The door is walled up and the lamp inside is out.
        s.box(x + w / 2, feet, z + d - 1, x + w / 2, feet + 1, z + d - 1, Blocks.GRAY_CONCRETE);
        s.set(x + w / 2, feet + 3, z + d / 2, Stuff.COLD);
        switch (n % 5) {
            case 0 -> s.box(x - 1, feet + 3, z + 2, x + w, feet + 4, z + d + 1, Stuff.GROK_WALL);
            case 1 -> {
                s.box(x + w - 3, feet, z - 1, x + w + 1, feet + 13, z + 3, Stuff.GROK_WALL);
                s.set(x + w - 1, feet + 10, z + 4, Stuff.COLD);
            }
            case 2 -> s.clear(x - 1, feet + 2, z - 1, x + w / 2, feet + 9, z + d);
            // A second house on top, the wrong way up.
            case 3 -> {
                for (int i = 0; i < 4; i++) s.box(x + 3 - i, feet + 8 + i, z, x + w - 4 + i, feet + 8 + i, z + d - 1, Blocks.GRAY_CONCRETE);
                s.box(x, feet + 12, z, x + w - 1, feet + 14, z + d - 1, Stuff.GROK_WALL);
            }
            default -> {
                for (int i = 0; i < 6; i++) s.box(x + 1, feet + i, z + d + i - 7, x + 2, feet + i, z + d + i - 7, Blocks.TUFF_BRICKS);
                s.box(x - 1, feet, z + d, x + w, feet + 6, z + d, Stuff.GROK_WALL);
            }
        }
    }

    /** The front of his house: the only warm light on the whole island. */
    private static void house(Sculpt s) {
        int y = DOOR.getY(), z = DOOR.getZ() - 5;
        s.box(-12, y - 6, z - 9, 12, y - 1, z + 8, Stuff.CLAUDE_FLOOR);
        s.clear(-12, y, z - 9, 12, y + 24, z + 8);
        s.box(-9, y, z - 8, 9, y + 9, z, Stuff.CLAUDE_WALL);
        for (int x : new int[] {-9, -4, 4, 9}) s.box(x, y, z + 1, x, y + 9, z + 1, Blocks.STRIPPED_BIRCH_LOG);
        for (int i = 0; i <= 10; i++) s.box(-10 + i, y + 10 + i, z - 9, 10 - i, y + 10 + i, z + 2, Stuff.CLAUDE_ROOF);
        for (int side = -1; side <= 1; side += 2) {
            s.fill(Sdf.box(side * 6 - 1, y + 3, z, side * 6 + 2, y + 6, z + 1), Mix.of(Stuff.WARM));
            Stuff.claudeLamp(s, side * 3, y, z + 6);
        }
        // Round window with his face in it.
        for (int x = -3; x <= 3; x++) for (int v = -3; v <= 3; v++) if (Math.hypot(x, v) < 3.5) {
            boolean smile = Math.abs(x) == 1 && v == 1 || v == -1 && Math.abs(x) < 2 || v == 0 && Math.abs(x) == 2;
            s.set(x, y + 13 + v, z + 2, smile ? Stuff.WARM : Blocks.BROWN_TERRACOTTA.defaultBlockState());
        }
        s.box(-2, y, z + 1, 2, y + 5, z + 1, Blocks.STRIPPED_DARK_OAK_LOG);
        s.box(-1, y, z, 1, y + 4, z + 1, Blocks.SPRUCE_PLANKS);
        s.set(1, y + 2, z + 2, Sculpt.AIR);
        s.wallSign(0, y + 3, z + 2, Direction.SOUTH, "killclaude.sign.long_way.door", 2);
        for (int x : new int[] {-8, 8}) Onb.planter(s, x - 2, y, z + 3, x + 2, z + 5);
    }
}
