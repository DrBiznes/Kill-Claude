package com.killclaude.rooms.content.parked.ending.road;

import static com.killclaude.rooms.content.parked.ending.road.LongWay.BOULEVARD;
import static com.killclaude.rooms.content.parked.ending.road.LongWay.DEAD_END;
import static com.killclaude.rooms.content.parked.ending.road.LongWay.GATE;
import static com.killclaude.rooms.content.parked.ending.road.LongWay.LOW;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The third stretch (docs/FINALE.md §1c): a dead end with empty Guardians in it, and behind its wall the street Grok built, which
 * you go down in one of them. Only what is made of {@code killclaude:grok_built} breaks, so the ground is made of nothing in that tag.
 */
final class Boulevard {
    private Boulevard() {}

    static final int HALF = 15;
    /** Solid, and it stays: tuff and blackstone. */
    private static final Mix GROUND = Mix.patches(Blocks.TUFF_BRICKS, 4, Blocks.POLISHED_TUFF, 3, Blocks.POLISHED_BLACKSTONE, 1), ROCK = Stuff.GROK_ROCK;
    /** All of it breaks. */
    private static final Mix BUILT = Mix.of(Blocks.GRAY_CONCRETE);
    /** The walls across the street, from south to north. */
    static final List<Integer> WALLS = walls();
    /** Where the machines stand open, in the order they are filled. Feet. */
    static final Vec3[] SEATS = {new Vec3(-3.5, LOW + 1, -433.5), new Vec3(4.5, LOW + 1, -433.5), new Vec3(-10.5, LOW + 1, -431.5), new Vec3(11.5, LOW + 1, -431.5)};

    private static List<Integer> walls() {
        List<Integer> out = new ArrayList<>();
        for (int z = BOULEVARD - 32; z > GATE + 14; z -= 32) out.add(z);
        return List.copyOf(out);
    }

    static void build(Site site) {
        Sculpt s = site.sculpt;
        TOWERS.clear();
        Stuff.island(s, -HALF - 3, BOULEVARD + 1, HALF + 3, DEAD_END, LOW, GROUND, Mix.of(Blocks.POLISHED_BLACKSTONE), ROCK, 10);
        Stuff.island(s, -HALF - 3, GATE - 6, HALF + 3, BOULEVARD, LOW, GROUND, Mix.of(Blocks.POLISHED_BLACKSTONE), ROCK, 12);
        for (int z = BOULEVARD - 6; z > GATE; z -= 12) for (int x : new int[] {-HALF - 2, HALF + 2}) {
            s.box(x, LOW + 1, z, x, LOW + 7, z, Blocks.POLISHED_BLACKSTONE);
            s.set(x, LOW + 8, z, Stuff.COLD);
        }
        // The dead end: a wall across, thicker than anything else here.
        s.box(-HALF, LOW + 1, BOULEVARD, HALF, LOW + 14, BOULEVARD + 2, BUILT);
        panels(s, BOULEVARD + 3, 14);
        s.sign(-7, LOW + 1, DEAD_END - 5, Direction.SOUTH, "killclaude.sign.long_way.road.fans", 4);
        s.sign(8, LOW + 1, DEAD_END - 5, Direction.SOUTH, "killclaude.sign.long_way.road.wall", 4);
        for (int z : WALLS) wall(s, z, 9 + Math.floorMod(z, 5));
        for (int i = 0; i + 1 < WALLS.size(); i++) between(site, i, WALLS.get(i) - 6, WALLS.get(i + 1) + 6);
        gate(s);
        site.camera("dead_end", 0.5, LOW + 5, DEAD_END - 1, 0, LOW + 5, BOULEVARD);
        site.camera("boulevard", 0.5, LOW + 24, BOULEVARD + 6, 0, LOW + 2, BOULEVARD - 70);
        site.camera("gate", 0.5, LOW + 16, GATE + 40, 0, LOW + 20, GATE);
        for (Vec3 seat : SEATS) site.route(0, LOW + 1, BOULEVARD + 5, (int) Math.floor(seat.x), LOW + 1, (int) Math.floor(seat.z));
    }

    /** The south face of a wall: posts and rails, every one like the last, and a panel here and there that was forgotten. */
    private static void panels(Sculpt s, int z, int high) {
        for (int x = -HALF; x <= HALF; x += 6) s.box(x, LOW + 1, z, x, LOW + high, z, Blocks.BLACK_CONCRETE);
        s.box(-HALF, LOW + high, z, HALF, LOW + high, z, Blocks.BLACK_CONCRETE);
        s.box(-HALF, LOW + 1, z, HALF, LOW + 1, z, Blocks.BLACK_CONCRETE);
        for (int x = -HALF; x < HALF; x += 6) {
            double roll = s.roll(x, z, 0, 3);
            if (roll < 0.35) s.box(x + 1, LOW + 2, z - 1, x + 5, LOW + high - 1, z - 1, Blocks.LIGHT_GRAY_CONCRETE);
        }
    }

    private static void wall(Sculpt s, int z, int high) {
        s.box(-HALF, LOW + 1, z - 1, HALF, LOW + high, z, BUILT);
        panels(s, z + 1, high);
        for (int x = -HALF; x <= HALF; x++) {
            // Slots for windows that were never put in, and teeth that stop halfway.
            if (Math.floorMod(x, 6) == 2) s.box(x, LOW + 4, z - 1, x + 1, LOW + 6, z, Blocks.TINTED_GLASS);
            if (x < 6 && Math.floorMod(x, 4) < 2) s.box(x, LOW + high + 1, z - 1, x, LOW + high + 2, z, BUILT);
        }
    }

    /** Something that comes down when enough of its lowest three layers is gone. Both corners belong to it. */
    record Tower(BlockPos low, BlockPos high) {}

    static final List<Tower> TOWERS = new ArrayList<>();

    private static void tower(int x0, int z0, int x1, int z1, int top) {
        TOWERS.add(new Tower(new BlockPos(x0, LOW + 1, z0), new BlockPos(x1, top, z1)));
    }

    /** What fills the street from one wall to the next. Every kind is there twice, in the same order. */
    private static void between(Site site, int kind, int from, int to) {
        Sculpt s = site.sculpt;
        int middle = (from + to) / 2;
        switch (kind % 5) {
            // Watch towers.
            case 0 -> {
                for (int side = -1; side <= 1; side += 2) for (int z : new int[] {from - 3, to + 4}) {
                    int x = side * 8;
                    s.box(x - 2, LOW + 1, z - 2, x + 2, LOW + 16, z + 2, BUILT);
                    s.clear(x - 1, LOW + 1, z - 1, x + 1, LOW + 15, z + 1);
                    s.box(x - 3, LOW + 17, z - 3, x + 3, LOW + 17, z + 3, Blocks.BLACK_CONCRETE);
                    for (int c = -1; c <= 1; c += 2) s.box(x - 3, LOW + 18, z + c * 3, x + 3, LOW + 18, z + c * 3, Blocks.IRON_BARS);
                    s.box(x, LOW + 9, z + 2, x, LOW + 13, z + 2, Blocks.TINTED_GLASS);
                    tower(x - 3, z - 3, x + 3, z + 3, LOW + 18);
                }
            }
            // The same house, five times.
            case 1 -> {
                for (int i = 0; i < 5; i++) {
                    int x = -12 + i * 6, z = middle + (i % 2) * 7 - 3;
                    s.box(x - 2, LOW + 1, z - 2, x + 2, LOW + 4, z + 2, Blocks.LIGHT_GRAY_CONCRETE);
                    s.clear(x - 1, LOW + 1, z - 1, x + 1, LOW + 4, z + 1);
                    // The door is on the second floor. There is no second floor.
                    s.box(x, LOW + 3, z + 2, x, LOW + 4, z + 2, Blocks.BLACK_CONCRETE);
                    for (int k = 0; k < 3; k++) s.box(x - 3 + k, LOW + 5 + k, z - 3, x + 3 - k, LOW + 5 + k, z + 3, Blocks.GRAY_CONCRETE);
                    tower(x - 3, z - 3, x + 3, z + 3, LOW + 7);
                }
            }
            // A maze, for people without a Guardian.
            case 2 -> {
                for (int i = 0; i < 6; i++) {
                    int z = from - 1 - i * 4;
                    if (z < to) break;
                    int gap = -9 + (int) (s.roll(i, z, 0, 9) * 18);
                    s.box(-HALF + 1, LOW + 1, z, gap - 3, LOW + 6, z, BUILT);
                    s.box(gap + 3, LOW + 1, z, HALF - 1, LOW + 6, z, BUILT);
                }
            }
            // The street stops, and goes on.
            case 3 -> {
                s.clear(-HALF - 6, LOW - 40, middle - GAP / 2, HALF + 6, LOW + 12, middle + GAP / 2);
                for (int z : new int[] {middle - GAP / 2 - 1, middle + GAP / 2 + 1}) s.box(-HALF - 3, LOW, z, HALF + 3, LOW, z, Blocks.POLISHED_BLACKSTONE);
                for (int x = -12; x <= 12; x += 6) s.box(x - 1, LOW + 1, to + 5, x + 1, LOW + 7, to + 5, BUILT);
            }
            // Himself, as he sees himself.
            default -> giant(s, middle);
        }
    }

    /** Blocks of nothing in the street: one hop, also a bad one. */
    static final int GAP = 5;

    private static void giant(Sculpt s, int z) {
        for (int side = -1; side <= 1; side += 2) {
            s.box(side * 4 - 1, LOW + 1, z - 2, side * 4 + 1, LOW + 9, z + 2, BUILT);
            s.box(side * 4 - 2, LOW + 1, z - 2, side * 4 + 2, LOW + 2, z + 4, Blocks.BLACK_CONCRETE);
            s.box(side * 8 - 1, LOW + 9, z - 1, side * 8 + 1, LOW + 18, z + 1, BUILT);
        }
        s.box(-6, LOW + 10, z - 3, 6, LOW + 19, z + 3, BUILT);
        for (int side = -1; side <= 1; side += 2) s.box(side * 8 - 2, LOW + 16, z - 2, side * 8 + 2, LOW + 19, z + 2, Blocks.LIGHT_GRAY_CONCRETE);
        s.box(-3, LOW + 12, z + 4, 3, LOW + 17, z + 4, Blocks.BLACK_CONCRETE);
        s.box(-3, LOW + 20, z - 3, 3, LOW + 26, z + 3, Blocks.BLACK_CONCRETE);
        for (int x = -2; x <= 2; x++) for (int y = -1; y <= 1; y++) if (Math.abs(x) + Math.abs(y) < 3) s.set(x, LOW + 23 + y, z + 4, x == 0 && y == 0 ? Blocks.BLACK_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE);
        tower(-9, z - 3, 9, z + 4, LOW + 26);
    }

    /** Of the gate: as high as the sky, or as good as, with a cold eye in it. No fist goes through this one, so nothing of it is in the tag. */
    static final int GATE_HALF = HALF + 3, GATE_HIGH = LOW + 40;

    private static void gate(Sculpt s) {
        Mix leaf = Mix.patches(Blocks.DEEPSLATE_TILES, 5, Blocks.DEEPSLATE_BRICKS, 3, Blocks.POLISHED_DEEPSLATE, 1);
        s.box(-GATE_HALF, LOW + 1, GATE - 3, GATE_HALF, GATE_HIGH, GATE, leaf);
        for (int x = -12; x <= 12; x += 6) s.box(x, LOW + 1, GATE + 1, x, GATE_HIGH, GATE + 1, Blocks.POLISHED_BLACKSTONE);
        for (int y = LOW + 9; y < GATE_HIGH; y += 9) s.box(-GATE_HALF, y, GATE + 1, GATE_HALF, y + 1, GATE + 1, Blocks.POLISHED_BLACKSTONE);
        s.clear(0, LOW + 1, GATE, 0, LOW + 26, GATE + 1);
        for (int x = -9; x <= 9; x++) for (int y = -5; y <= 5; y++) {
            double d = Math.hypot(x / 9.0, y / 5.0);
            if (d > 1) continue;
            s.set(x, LOW + 32 + y, GATE + 2, Math.hypot(x, y) < 2.6 ? Blocks.BLACK_CONCRETE : d > 0.82 ? Blocks.POLISHED_BLACKSTONE : Blocks.SEA_LANTERN);
        }
        for (int side = -1; side <= 1; side += 2) {
            int in = side * (GATE_HALF + 1), out = side * (GATE_HALF + 7);
            s.box(Math.min(in, out), LOW - 6, GATE - 5, Math.max(in, out), LOW + 46, GATE + 2, Mix.patches(Blocks.TUFF_BRICKS, 4, Blocks.POLISHED_TUFF, 3));
        }
    }
}
