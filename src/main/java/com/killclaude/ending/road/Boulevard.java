package com.killclaude.ending.road;

import static com.killclaude.ending.road.LongWay.BOULEVARD;
import static com.killclaude.ending.road.LongWay.DEAD_END;
import static com.killclaude.ending.road.LongWay.GATE;
import static com.killclaude.ending.road.LongWay.LOW;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import java.util.ArrayList;
import java.util.List;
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
    private static final Mix BUILT = Mix.patches(Blocks.GRAY_CONCRETE, 7, Blocks.BLACK_CONCRETE, 1, Blocks.LIGHT_GRAY_CONCRETE, 2);
    /** The walls across the street, from south to north. */
    static final List<Integer> WALLS = walls();
    /** Where the machines stand open, in the order they are filled. Feet. */
    static final Vec3[] SEATS = {new Vec3(-3.5, LOW + 1, -433.5), new Vec3(4.5, LOW + 1, -433.5), new Vec3(-10.5, LOW + 1, -431.5), new Vec3(11.5, LOW + 1, -431.5)};

    private static List<Integer> walls() {
        List<Integer> out = new ArrayList<>();
        for (int z = BOULEVARD - 32; z > GATE + 20; z -= 34) out.add(z);
        return List.copyOf(out);
    }

    static void build(Site site) {
        Sculpt s = site.sculpt;
        Stuff.island(s, -HALF - 3, BOULEVARD + 1, HALF + 3, DEAD_END, LOW, GROUND, Mix.of(Blocks.POLISHED_BLACKSTONE), ROCK, 10);
        Stuff.island(s, -HALF - 3, GATE - 6, HALF + 3, BOULEVARD, LOW, GROUND, Mix.of(Blocks.POLISHED_BLACKSTONE), ROCK, 12);
        for (int z = BOULEVARD - 6; z > GATE; z -= 12) for (int x : new int[] {-HALF - 2, HALF + 2}) {
            s.box(x, LOW + 1, z, x, LOW + 7, z, Blocks.POLISHED_BLACKSTONE);
            s.set(x, LOW + 8, z, Stuff.COLD);
        }
        // The dead end: a wall across, thicker than anything else here.
        s.box(-HALF, LOW + 1, BOULEVARD, HALF, LOW + 14, BOULEVARD + 2, BUILT);
        for (int z : WALLS) wall(s, z, 9 + Math.floorMod(z, 5));
        for (int i = 0; i + 1 < WALLS.size(); i++) between(s, i, WALLS.get(i) - 6, WALLS.get(i + 1) + 6);
        gate(s);
        site.camera("dead_end", 0.5, LOW + 5, DEAD_END - 1, 0, LOW + 5, BOULEVARD);
        site.camera("boulevard", 0.5, LOW + 24, BOULEVARD + 6, 0, LOW + 2, BOULEVARD - 70);
        site.camera("gate", 0.5, LOW + 8, GATE + 50, 0, LOW + 18, GATE);
        for (Vec3 seat : SEATS) site.route(0, LOW + 1, BOULEVARD + 5, (int) Math.floor(seat.x), LOW + 1, (int) Math.floor(seat.z));
    }

    private static void wall(Sculpt s, int z, int high) {
        s.box(-HALF, LOW + 1, z - 1, HALF, LOW + high, z, BUILT);
        for (int x = -HALF; x <= HALF; x++) {
            // Slots for windows that were never put in, and teeth that stop halfway.
            if (Math.floorMod(x, 6) == 2) s.box(x, LOW + 4, z - 1, x + 1, LOW + 6, z, Blocks.TINTED_GLASS);
            if (x < 6 && Math.floorMod(x, 4) < 2) s.box(x, LOW + high + 1, z - 1, x, LOW + high + 2, z, BUILT);
        }
    }

    /** What fills the street from one wall to the next: towers, or the same house five times over, or a maze of slabs. */
    private static void between(Sculpt s, int kind, int from, int to) {
        switch (kind % 3) {
            case 0 -> {
                for (int side = -1; side <= 1; side += 2) for (int z : new int[] {from - 3, to + 4}) {
                    int x = side * 8;
                    s.box(x - 2, LOW + 1, z - 2, x + 2, LOW + 16, z + 2, BUILT);
                    s.clear(x - 1, LOW + 1, z - 1, x + 1, LOW + 15, z + 1);
                    s.box(x - 3, LOW + 17, z - 3, x + 3, LOW + 17, z + 3, Blocks.BLACK_CONCRETE);
                }
            }
            case 1 -> {
                for (int i = 0; i < 5; i++) {
                    int x = -13 + i * 6, z = (from + to) / 2 + (i % 2) * 5 - 2;
                    s.box(x - 2, LOW + 1, z - 2, x + 2, LOW + 4, z + 2, Blocks.LIGHT_GRAY_CONCRETE);
                    s.clear(x - 1, LOW + 1, z - 1, x + 1, LOW + 4, z + 1);
                    // The door is on the second floor. There is no second floor.
                    s.box(x, LOW + 3, z + 2, x, LOW + 4, z + 2, Blocks.BLACK_CONCRETE);
                    for (int k = 0; k < 3; k++) s.box(x - 3 + k, LOW + 5 + k, z - 3, x + 3 - k, LOW + 5 + k, z + 3, Blocks.GRAY_CONCRETE);
                }
            }
            default -> {
                for (int i = 0; i < 6; i++) {
                    int z = from - 1 - i * 3;
                    if (z < to) break;
                    int gap = -10 + (int) (s.roll(i, z, 0, 9) * 20);
                    s.box(-HALF + 2, LOW + 1, z, gap - 3, LOW + 5, z, BUILT);
                    s.box(gap + 3, LOW + 1, z, HALF - 2, LOW + 5, z, BUILT);
                }
            }
        }
    }

    /** As high as the sky, or as good as: 40 blocks, with a cold eye in it. */
    private static void gate(Sculpt s) {
        s.box(-HALF - 3, LOW + 1, GATE - 3, HALF + 3, LOW + 40, GATE, BUILT);
        s.fill(Sdf.box(-9, LOW + 1, GATE - 1, 10, LOW + 26, GATE + 2), Mix.of(Blocks.BLACK_CONCRETE));
        s.box(0, LOW + 1, GATE + 2, 0, LOW + 26, GATE + 2, Blocks.LIGHT_GRAY_CONCRETE);
        for (int x = -6; x <= 6; x++) for (int y = -3; y <= 3; y++) if (Math.hypot(x / 6.0, y / 3.0) <= 1) s.set(x, LOW + 32 + y, GATE + 1, Math.hypot(x, y) < 2.3 ? Blocks.BLACK_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE);
        for (int side = -1; side <= 1; side += 2) s.box(side * (HALF + 4), LOW - 6, GATE - 5, side * (HALF + 9), LOW + 46, GATE + 2, Mix.patches(Blocks.TUFF_BRICKS, 4, Blocks.POLISHED_TUFF, 3));
    }
}
