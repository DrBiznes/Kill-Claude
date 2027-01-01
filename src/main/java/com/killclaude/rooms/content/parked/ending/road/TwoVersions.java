package com.killclaude.rooms.content.parked.ending.road;

import static com.killclaude.rooms.content.parked.ending.road.LongWay.HIGH;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.enemy.Tag;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Onb;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The first stretch (docs/FINALE.md §1a): three rooms that were built twice, and the seam between the versions. */
final class TwoVersions {
    private TwoVersions() {}

    static final int START = 14;
    static final String FIGHT = "both_sides";
    /** Rows of ground that both versions share, from south to north. Between two of them is a gap that one version has a way over. */
    static final int[][] FIRST = {{26, -4}, {-18, -22}, {-34, -38}, {-50, -66}};
    static final int[][] SECOND = {{-50, -66}, {-76, -84}, {-94, -102}, {-112, -120}};
    /** Half the width of the shared ground. */
    private static final int HALF = 11;

    /** A plate in the second room. {@code claude}: standing on it makes the whole room Claude's, otherwise Grok's. */
    record Plate(BlockPos feet, boolean claude) {}

    static final List<Plate> PLATES = plates();

    private static List<Plate> plates() {
        List<Plate> out = new java.util.ArrayList<>();
        for (int row = 0; row < 4; row++) {
            int z = row == 0 ? -63 : row == 3 ? -114 : (SECOND[row][0] + SECOND[row][1]) / 2;
            out.add(new Plate(new BlockPos(-8, HIGH + 1, z), true));
            out.add(new Plate(new BlockPos(8, HIGH + 1, z), false));
        }
        return List.copyOf(out);
    }

    static void build(Site site) {
        Sculpt s = site.sculpt;
        landing(site);
        for (int[] row : FIRST) shared(s, row[0], row[1]);
        for (int i = 1; i < SECOND.length; i++) shared(s, SECOND[i][0], SECOND[i][1]);
        for (Plate plate : PLATES) plate(s, plate);
        // He is not named before the last fight. Whoever reads these has met his work anyway.
        s.sign(6, HIGH + 1, 4, Direction.SOUTH, "killclaude.sign.long_way.road.management", 4);
        s.sign(-5, HIGH + 1, -53, Direction.SOUTH, "killclaude.sign.long_way.road.prompt", 4);
        s.sign(5, HIGH + 1, -114, Direction.SOUTH, "killclaude.sign.long_way.road.sorry", 4);
        Seam.Plan first = first(site), second = second(site), third = third(site);
        for (int i = 1; i < FIRST.length; i++) site.route(0, HIGH + 1, FIRST[i - 1][1] + 1, 0, HIGH + 1, FIRST[i][0] - 1);
        for (int i = 1; i < SECOND.length; i++) site.route(0, HIGH + 1, SECOND[i - 1][1] + 1, 0, HIGH + 1, SECOND[i][0] - 1);
        site.onSetup.add(live -> {
            live.play(new SeamRooms.WalkWithIt(live, first));
            live.play(new SeamRooms.Plates(live, second));
            live.play(new SeamRooms.BothSides(live, third));
        });
        site.camera("arrive", 0.5, HIGH + 4, 22, 0, HIGH + 2, -30);
        site.camera("first", 9, HIGH + 9, -2, -2, HIGH, -30);
        site.camera("second", 0.5, HIGH + 10, -54, 0, HIGH, -84);
        site.camera("third", 0.5, HIGH + 10, -118, 0, HIGH, -142);
    }

    private static void shared(Sculpt s, int from, int to) {
        Stuff.island(s, -HALF, to, HALF, from, HIGH, Stuff.BOTH_FLOOR, Stuff.BOTH_EDGE, Onb.ROCK, 5);
    }

    /** Where the portal home broke off: half a ring, and the pieces of the other half on the ground. */
    private static void landing(Site site) {
        Sculpt s = site.sculpt;
        site.arrival("in", 0.5, HIGH + 1, START + 0.5, 180);
        for (int i = 0; i <= 26; i++) {
            double a = Math.PI * 2 * i / 40 - 0.35;
            int x = (int) Math.round(Math.cos(a) * 6), y = HIGH + 7 + (int) Math.round(Math.sin(a) * 6);
            s.box(x, y, 20, x, y, 21, i % 5 == 0 ? Stuff.WARM : Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
        }
        s.box(4, HIGH + 1, 16, 5, HIGH + 1, 17, Blocks.CHISELED_QUARTZ_BLOCK);
        s.set(6, HIGH + 1, 13, Blocks.QUARTZ_SLAB);
        s.set(3, HIGH + 1, 19, Stuff.WARM);
        Stuff.claudeLamp(s, -9, HIGH + 1, 8);
        Stuff.grokLamp(s, 9, HIGH + 1, 8);
    }

    private static void plate(Sculpt s, Plate plate) {
        BlockPos p = plate.feet();
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            boolean mid = x == 0 && z == 0;
            s.set(p.getX() + x, HIGH, p.getZ() + z, plate.claude() ? mid ? Stuff.WARM : Blocks.BIRCH_PLANKS.defaultBlockState() : mid ? Stuff.COLD : Blocks.GRAY_CONCRETE.defaultBlockState());
        }
    }

    // ---- Room 1: walk with it -------------------------------------------------------------------

    private static Seam.Plan first(Site site) {
        return new Seam.Plan(site, Direction.Axis.Z, false, new int[] {-14, HIGH - 9, -49, 14, HIGH + 12, -5}, -4, s -> {
            // Claude's: two arched bridges, and between them only his little tree on a rock.
            bridge(s, -5, -17);
            bridge(s, -39, -49);
            Stuff.rock(s, -9, -28, HIGH - 1, 3.4);
            Stuff.birch(s, -9, HIGH, -28, 6, Blocks.CHERRY_LEAVES);
            Stuff.rock(s, 10, -11, HIGH - 3, 3);
            Stuff.birch(s, 10, HIGH - 2, -11, 6, Blocks.BIRCH_LEAVES);
        }, s -> {
            // Grok's: only the middle, a slab with doors in the way. Where the bridges were he left stumps.
            slab(s, -23, -33);
            wall(s, -28, 1);
            for (int z : new int[] {-8, -13, -42, -46}) {
                int high = 3 + (int) (s.roll(1, z, 2, 3) * 8);
                s.box(-9, HIGH - 5, z, -7, HIGH + high, z + 1, Stuff.GROK_WALL);
                s.box(8, HIGH - 5, z, 10, HIGH + 11 - high, z + 1, Stuff.GROK_WALL);
            }
        });
    }

    /** Five wide, from {@code from} north to {@code to}, with lamps at both ends and a rail of flowers. */
    private static void bridge(Sculpt s, int from, int to) {
        for (int z = to; z <= from; z++) {
            double t = (z - to) / (double) (from - to), under = 1 + Math.pow(2 * t - 1, 2) * 5;
            for (int x = -3; x <= 3; x++) {
                boolean edge = Math.abs(x) == 3;
                s.set(x, HIGH, z, edge ? Stuff.CLAUDE_EDGE : Stuff.CLAUDE_FLOOR);
                for (int d = 1; d < under; d++) s.set(x, HIGH - d, z, Stuff.CLAUDE_WALL);
            }
            if (Math.floorMod(z, 3) != 0) for (int x : new int[] {-3, 3}) s.set(x, HIGH + 1, z, Math.floorMod(z, 3) == 1 ? Onb.FLOWERS : Onb.LEAVES);
        }
        for (int x : new int[] {-3, 3}) for (int z : new int[] {from, to}) Stuff.claudeLamp(s, x, HIGH + 1, z);
    }

    /** Seven wide and dead flat. */
    private static void slab(Sculpt s, int from, int to) {
        s.box(-3, HIGH, to, 3, HIGH, from, Stuff.GROK_FLOOR);
        s.box(-3, HIGH, to, -3, HIGH, from, Stuff.GROK_EDGE);
        s.box(3, HIGH, to, 3, HIGH, from, Stuff.GROK_EDGE);
        s.box(-2, HIGH - 2, to, 2, HIGH - 1, from, Stuff.GROK_WALL);
        for (int z : new int[] {from, to}) Stuff.grokLamp(s, 3, HIGH + 1, z);
    }

    /** A wall right across with one door in it, {@code door} blocks off the middle, and one he put up on the second floor. */
    private static void wall(Sculpt s, int z, int door) {
        s.box(-6, HIGH + 1, z, 6, HIGH + 8, z, Stuff.GROK_WALL);
        s.box(-6, HIGH + 9, z, 4, HIGH + 9, z, Stuff.GROK_EDGE);
        s.clear(door - 1, HIGH + 1, z, door + 1, HIGH + 3, z);
        s.box(-4, HIGH + 6, z, -3, HIGH + 7, z, Stuff.COLD);
    }

    // ---- Room 2: plates -------------------------------------------------------------------------

    private static Seam.Plan second(Site site) {
        return new Seam.Plan(site, Direction.Axis.X, true, new int[] {-13, HIGH - 9, -111, 13, HIGH + 12, -67}, 0, s -> {
            // His ways over are all in the east, where at first the room is Grok's.
            for (int[] gap : new int[][] {{-67, -75}, {-85, -93}, {-103, -111}}) {
                for (int z = gap[1]; z <= gap[0]; z++) for (int x = 3; x <= 9; x++) s.set(x, HIGH, z, x == 3 || x == 9 ? Stuff.CLAUDE_EDGE : Stuff.CLAUDE_FLOOR);
                for (int z : gap) for (int x : new int[] {3, 9}) Stuff.claudeLamp(s, x, HIGH + 1, z);
                int mid = (gap[0] + gap[1]) / 2;
                Stuff.rock(s, -8, mid, HIGH - 3, 3);
                Stuff.birch(s, -8, HIGH - 2, mid, 6, mid == -89 ? Blocks.CHERRY_LEAVES : Blocks.BIRCH_LEAVES);
            }
        }, s -> {
            // Grok's are all in the west.
            for (int[] gap : new int[][] {{-67, -75}, {-85, -93}, {-103, -111}}) {
                int mid = (gap[0] + gap[1]) / 2;
                s.box(-9, HIGH, gap[1], -3, HIGH, gap[0], Stuff.GROK_FLOOR);
                s.box(-9, HIGH, gap[1], -9, HIGH, gap[0], Stuff.GROK_EDGE);
                s.box(-3, HIGH, gap[1], -3, HIGH, gap[0], Stuff.GROK_EDGE);
                s.box(-10, HIGH + 1, mid, -2, HIGH + 6, mid, Stuff.GROK_WALL);
                s.clear(-7, HIGH + 1, mid, -5, HIGH + 3, mid);
                s.set(-6, HIGH + 4, mid, Stuff.COLD);
                s.box(6, HIGH - 7, mid - 1, 8, HIGH + 7, mid + 1, Stuff.GROK_WALL);
                s.box(5, HIGH + 8, mid - 2, 9, HIGH + 8, mid + 2, Stuff.GROK_EDGE);
            }
        });
    }

    // ---- Room 3: only real on their own side ----------------------------------------------------

    private static final int SOUTH = -121, NORTH = -160;

    private static Seam.Plan third(Site site) {
        Sculpt s = site.sculpt;
        Stuff.island(s, -15, NORTH, 15, SOUTH, HIGH, (x, y, z, seed, depth) -> (Math.floorMod(x, 6) == 0 || Math.floorMod(z, 6) == 0 ? Blocks.POLISHED_DIORITE : Blocks.SMOOTH_QUARTZ).defaultBlockState(), Stuff.BOTH_EDGE, Onb.ROCK, 8);
        // The way on, and the end of the room round it.
        s.box(-15, HIGH + 1, NORTH, 15, HIGH + 7, NORTH, Blocks.QUARTZ_BRICKS);
        s.box(-15, HIGH + 8, NORTH, 15, HIGH + 8, NORTH, Blocks.CHISELED_QUARTZ_BLOCK);
        site.door("crash_gate", -2, HIGH + 1, NORTH, 2, HIGH + 5, NORTH, Blocks.TINTED_GLASS.defaultBlockState(), true);
        Stuff.island(s, -8, LongWay.CRASH + 1, 8, NORTH - 1, HIGH, Stuff.BOTH_FLOOR, Stuff.BOTH_EDGE, Onb.ROCK, 6);
        List<Site.Spawn> spawns = List.of(ground(-9, HIGH + 1, -130), ground(9, HIGH + 1, -130), ground(-9, HIGH + 1, -141), ground(9, HIGH + 1, -141), ground(0, HIGH + 1, -136), ground(0, HIGH + 1, -148),
                ground(-9, HIGH + 1, -152), ground(9, HIGH + 1, -152), Site.air(-6, HIGH + 6, -145), Site.air(6, HIGH + 6, -145));
        site.fights.add(new Site.Fight(FIGHT, box(-14, HIGH, -150, 14, HIGH + 8, -125), List.of(), List.of("crash_gate"), spawns, 26, 2, false, null, null).without(Tag.HEAVY));
        return new Seam.Plan(site, Direction.Axis.X, true, new int[] {-14, HIGH + 1, -156, 14, HIGH + 9, -124}, 0, c -> {
            for (int z : new int[] {-128, -150}) for (int x : new int[] {-12, 11}) Stuff.birch(c, x, HIGH + 1, z, 6, z == -128 ? Blocks.BIRCH_LEAVES : Blocks.CHERRY_LEAVES);
            for (int x : new int[] {-6, 4}) {
                c.box(x, HIGH + 1, -139, x + 2, HIGH + 1, -138, Blocks.MOSS_BLOCK);
                c.box(x, HIGH + 2, -139, x + 2, HIGH + 2, -138, Onb.FLOWERS);
            }
            for (int x : new int[] {-13, 13}) for (int z : new int[] {-135, -145}) Stuff.claudeLamp(c, x, HIGH + 1, z);
        }, g -> {
            for (int side = -1; side <= 1; side += 2) {
                g.box(side * 12, HIGH + 1, -134, side * 7, HIGH + 3, -134, Stuff.GROK_WALL);
                g.box(side * 11, HIGH + 1, -147, side * 4, HIGH + 3, -147, Stuff.GROK_WALL);
                g.box(side * 13, HIGH + 1, -140, side * 13, HIGH + 7, -139, Stuff.GROK_EDGE);
                g.set(side * 13, HIGH + 8, -140, Stuff.COLD);
                // Stairs into nothing.
                for (int i = 0; i < 5; i++) g.box(side * 12, HIGH + 1, -156 + i, side * 10, HIGH + 1 + i, -156 + i, Stuff.GROK_WALL);
            }
        });
    }

    /** Middle of the arena, for whoever is brought into its fight. */
    static Vec3 arena() {
        return new Vec3(0.5, HIGH + 1, SOUTH - 3 + 0.5);
    }
}
