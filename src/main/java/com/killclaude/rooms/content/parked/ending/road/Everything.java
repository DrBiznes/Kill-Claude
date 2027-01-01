package com.killclaude.rooms.content.parked.ending.road;

import static com.killclaude.rooms.content.parked.ending.road.LongWay.CRASH;
import static com.killclaude.rooms.content.parked.ending.road.LongWay.DEAD_END;
import static com.killclaude.rooms.content.parked.ending.road.LongWay.HIGH;
import static com.killclaude.rooms.content.parked.ending.road.LongWay.LOW;

import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.sculpt.Volume;
import com.killclaude.rooms.style.Frost;
import com.killclaude.rooms.style.Onb;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The second stretch (docs/FINALE.md §1b): six worlds that ran into one another, end to end, each a way of moving you know or see
 * at once. What is drawn into the road falls away behind the players; what stands beside it stays.
 */
final class Everything {
    private Everything() {}

    /** Where each world begins, going north. The last one ends at {@link LongWay#DEAD_END}. */
    static final int ICE = CRASH, SAND = -222, CAKE = -266, REEF = -306, FORGE = -352, FRAMES = -392;
    static final int SAND_FLOOR = 80;
    /** Half the width of the road, without what stands along it. */
    static final int HALF = 6;
    /** The inside of the drowned hall, which fills with water. */
    static final int HALL_HIGH = 7;

    static Falling build(Site site) {
        Sculpt road = new Sculpt(new Volume(), site.sculpt.seed), s = site.sculpt;
        ice(road, s);
        sand(road, s);
        cake(site, road, s);
        reef(road, s);
        forge(site, road, s);
        frames(road, s);
        road.connect();
        Falling falling = Falling.of(road.v);
        falling.rows().values().forEach(row -> row.forEach(p -> s.v.set(p.getX(), p.getY(), p.getZ(), road.v.get(p.getX(), p.getY(), p.getZ()))));
        site.camera("ice", 0.5, HIGH + 6, ICE + 4, 0, HIGH - 14, ICE - 34);
        site.camera("sand", 5, SAND_FLOOR + 6, SAND + 3, 0, SAND_FLOOR + 2, SAND - 30);
        site.camera("cake", 6, SAND_FLOOR + 6, CAKE + 6, 0, LOW, CAKE - 26);
        site.camera("reef", 0.5, LOW + 4, REEF + 3, 0, LOW + 3, REEF - 30);
        site.camera("forge", 0.5, LOW + 7, FORGE + 2, 0, LOW - 2, FORGE - 30);
        site.camera("frames", 0.5, LOW + 4, FRAMES + 1, 0, LOW + 4, FRAMES - 30);
        site.camera("side", 95, HIGH + 40, -250, 0, LOW, -310);
        return falling;
    }

    /** Down a glacier, 20 blocks in 40, with ice in the way. */
    private static void ice(Sculpt road, Sculpt s) {
        for (int z = ICE; z > SAND; z--) {
            int y = iceFloor(z);
            for (int x = -HALF; x <= HALF; x++) {
                int bank = Math.abs(x) == HALF ? 2 : Math.abs(x) == HALF - 1 && Math.floorMod(z, 5) != 0 ? 1 : 0;
                for (int d = 0; d < 4; d++) road.set(x, y - d, z, d == 0 && (Math.abs(x) >= HALF - 1 || z < ICE - 41) ? Frost.SNOW : Frost.GLACIER);
                for (int b = 1; b <= bank; b++) road.set(x, y + b, z, Frost.SNOW);
            }
        }
        // Teeth of ice to steer round, left and right in turn.
        for (int i = 0; i < 4; i++) {
            int z = ICE - 9 - i * 8, x = i % 2 == 0 ? -3 : 3, y = iceFloor(z);
            road.fill(Sdf.cone(x + 0.5, z + 0.5, 2.6, 0.8, y - 1, y + 7), Mix.of(Blocks.BLUE_ICE));
        }
        // An icebreaker stuck through the slope from the side, so you slide under its bow.
        Sdf hull = Sdf.capsule(new Vec3(8, HIGH - 1, ICE - 29), new Vec3(34, HIGH + 9, ICE - 40), 6);
        s.fill(hull, (x, y, z, seed, depth) -> (y > HIGH + 5 ? Frost.HULL_BLACK : Frost.HULL_RED).at(x, y, z, seed, depth));
        s.box(26, HIGH + 14, ICE - 38, 31, HIGH + 20, ICE - 34, Blocks.WHITE_CONCRETE);
        s.box(27, HIGH + 18, ICE - 38, 30, HIGH + 18, ICE - 34, Stuff.WARM);
        s.fill(Sdf.cone(-22, ICE - 16, 10, 2, HIGH - 22, HIGH + 18), Frost.GLACIER);
        s.fill(Sdf.cone(-17, ICE - 36, 7, 1, HIGH - 26, HIGH + 4), Frost.GLACIER);
        s.fill(Sdf.cone(18, ICE - 10, 7, 1, HIGH - 20, HIGH + 12), Frost.GLACIER);
    }

    private static int iceFloor(int z) {
        return HIGH - Math.clamp((ICE - 2 - z + 1) / 2, 0, HIGH - SAND_FLOOR);
    }

    /** Along the wall of the biggest sandcastle ever while it comes down. What falls is in {@link RoadShow}. */
    private static void sand(Sculpt road, Sculpt s) {
        Mix floor = Mix.patches(Blocks.SMOOTH_SANDSTONE, 4, Blocks.CUT_SANDSTONE, 2, Blocks.SANDSTONE, 1);
        for (int z = SAND; z > CAKE; z--) {
            for (int x = -HALF; x <= HALF; x++) {
                boolean edge = Math.abs(x) == HALF;
                road.set(x, SAND_FLOOR, z, floor);
                for (int d = 1; d < 4; d++) road.set(x, SAND_FLOOR - d, z, Mix.of(Blocks.TERRACOTTA));
                if (edge) road.box(x, SAND_FLOOR + 1, z, x, SAND_FLOOR + (Math.floorMod(z, 4) < 2 ? 2 : 1), z, floor);
            }
        }
        // Low walls to jump, never all the way across.
        road.box(-5, SAND_FLOOR + 1, SAND - 14, 1, SAND_FLOOR + 1, SAND - 14, BuildingBlocks.PANEL_SAND.get());
        road.box(-1, SAND_FLOOR + 1, SAND - 26, 5, SAND_FLOOR + 1, SAND - 26, BuildingBlocks.PANEL_SAND.get());
        for (int side = -1; side <= 1; side += 2) {
            int x = side * 16;
            s.fill(Sdf.cylinder(x, SAND - 6, 7, SAND_FLOOR - 22, SAND_FLOOR + 20), Mix.patches(Blocks.SMOOTH_SANDSTONE, 3, Blocks.CUT_SANDSTONE, 2));
            s.fill(Sdf.cone(x, SAND - 6, 9, 0.5, SAND_FLOOR + 21, SAND_FLOOR + 33), Mix.of(Blocks.TERRACOTTA));
            s.fill(Sdf.cylinder(x + side * 3, SAND - 30, 6, SAND_FLOOR - 20, SAND_FLOOR + 11), Mix.patches(Blocks.SMOOTH_SANDSTONE, 3, Blocks.CUT_SANDSTONE, 2));
        }
        // The arch between the two towers.
        s.box(-9, SAND_FLOOR + 14, SAND - 8, 9, SAND_FLOOR + 18, SAND - 4, Mix.patches(Blocks.SMOOTH_SANDSTONE, 3, Blocks.CUT_SANDSTONE, 2));
        for (int x = -9; x <= 9; x++) if (Math.floorMod(x, 4) < 2) s.box(x, SAND_FLOOR + 19, SAND - 8, x, SAND_FLOOR + 20, SAND - 4, Blocks.CUT_SANDSTONE);
        // A bucket the size of a house, tipped over the road: that is where it comes from.
        Sdf bucket = Sdf.capsule(new Vec3(3, SAND_FLOOR + 30, SAND - 24), new Vec3(-15, SAND_FLOOR + 37, SAND - 24), 8);
        s.fill(bucket.cut(Sdf.capsule(new Vec3(8, SAND_FLOOR + 28, SAND - 24), new Vec3(-13, SAND_FLOOR + 36, SAND - 24), 6.6)).cut(Sdf.box(4, SAND_FLOOR + 10, SAND - 40, 20, SAND_FLOOR + 60, SAND - 8)), Mix.of(Blocks.RED_CONCRETE));
    }

    /** Up a town made of cake. The jelly throws you; the wafers beside it are stairs. */
    private static void cake(Site site, Sculpt road, Sculpt s) {
        Mix dough = Mix.of(Blocks.BROWN_TERRACOTTA), icing = Mix.of(Blocks.PINK_CONCRETE), cream = Mix.of(Blocks.WHITE_CONCRETE);
        int[] from = {CAKE, CAKE - 14, CAKE - 28}, y = {SAND_FLOOR, SAND_FLOOR + 4, LOW};
        for (int i = 0; i < 3; i++) {
            int to = i == 2 ? REEF + 1 : from[i + 1] + 1;
            for (int z = from[i]; z >= to; z--) for (int x = -HALF - 1; x <= HALF + 1; x++) {
                road.set(x, y[i], z, icing);
                road.set(x, y[i] - 1, z, cream);
                for (int d = 2; d < 6; d++) road.set(x, y[i] - d, z, dough);
                // Icing runs over the edge.
                if (Math.abs(x) == HALF + 1 && road.roll(x, i, z, 5) < 0.5) road.box(x, y[i] - 3, z, x, y[i] - 1, z, icing);
            }
            if (i == 2) continue;
            // Four up to the next tier: stairs in the west, and jelly in the middle.
            int next = from[i + 1];
            for (int k = 0; k < 4; k++) road.box(-HALF, y[i] + 1, next + 4 - k, -HALF + 2, y[i] + 1 + k, next + 4 - k, Blocks.CUT_SANDSTONE);
            road.box(-1, y[i], next + 3, 3, y[i], next + 6, Blocks.RED_CONCRETE);
            road.box(0, y[i], next + 4, 2, y[i], next + 5, Blocks.MAGENTA_CONCRETE);
            site.launches.add(new Site.Launch(new AABB(-1, y[i] + 1, next + 3, 4, y[i] + 1.6, next + 7), new Vec3(0, 1.05, -0.62)));
        }
        int[][] candles = {{-5, CAKE - 6, 0}, {5, CAKE - 6, 0}, {5, CAKE - 20, 1}, {-4, CAKE - 32, 2}, {4, CAKE - 32, 2}};
        for (int[] c : candles) {
            road.box(c[0], y[c[2]] + 1, c[1], c[0], y[c[2]] + 4, c[1], c[0] < 0 ? Blocks.LIGHT_BLUE_CONCRETE : Blocks.YELLOW_CONCRETE);
            road.set(c[0], y[c[2]] + 5, c[1], Blocks.SHROOMLIGHT);
        }
        Scraps.cake(s, -20, SAND_FLOOR + 3, CAKE - 10);
        Scraps.cake(s, 21, SAND_FLOOR + 9, CAKE - 24);
        // The jar, with a biscuit sticking out.
        s.fill(Sdf.cylinder(24, CAKE - 2, 7, SAND_FLOOR - 4, SAND_FLOOR + 12).cut(Sdf.cylinder(24, CAKE - 2, 6, SAND_FLOOR - 3, SAND_FLOOR + 20)), Mix.of(Blocks.WHITE_STAINED_GLASS));
        s.fill(Sdf.cylinder(24, CAKE - 2, 5.8, SAND_FLOOR - 3, SAND_FLOOR + 5), Mix.patches(Blocks.BROWN_TERRACOTTA, 2, Blocks.BROWN_CONCRETE, 1, Blocks.SMOOTH_SANDSTONE, 1));
    }

    /** Through a drowned hall with the tide coming in behind you. */
    private static void reef(Sculpt road, Sculpt s) {
        Mix floor = Mix.patches(Blocks.PRISMARINE_BRICKS, 4, Blocks.PRISMARINE, 2), wall = Mix.patches(Blocks.DARK_PRISMARINE, 3, Blocks.PRISMARINE_BRICKS, 2);
        for (int z = REEF; z > FORGE; z--) {
            boolean rib = Math.floorMod(z, 8) == 0;
            for (int x = -HALF - 2; x <= HALF + 2; x++) {
                int a = Math.abs(x);
                for (int d = 0; d < 3; d++) s.set(x, LOW - d, z, floor);
                // Round at the shoulders, glass in the roof.
                int top = a <= HALF - 3 ? HALL_HIGH + 1 : a <= HALF - 1 ? HALL_HIGH : a == HALF ? HALL_HIGH - 1 : HALL_HIGH - 2;
                if (a <= HALF) s.set(x, LOW + top, z, rib ? Mix.of(Blocks.DARK_OAK_LOG) : a <= HALF - 2 ? Mix.of(Blocks.LIGHT_BLUE_STAINED_GLASS) : wall);
                if (a > HALF) s.box(x, LOW + 1, z, x, LOW + HALL_HIGH - 1, z, rib ? Mix.of(Blocks.DARK_OAK_LOG) : wall);
                if (a == HALF) for (int y = LOW + 1; y < LOW + HALL_HIGH - 1; y++) if (y > LOW + 4 && !rib) s.set(x, y, z, wall);
            }
            if (Math.floorMod(z, 8) == 4) for (int x : new int[] {-HALF - 1, HALF + 1}) s.set(x, LOW + 3, z, Blocks.VERDANT_FROGLIGHT);
        }
        // Things that were stored here, to hop over or run round.
        int[][] heaps = {{-6, -1, REEF - 9}, {1, 6, REEF - 17}, {-6, 0, REEF - 26}, {0, 6, REEF - 34}};
        for (int[] h : heaps) {
            s.box(h[0], LOW + 1, h[2] - 1, h[1], LOW + 1, h[2], Blocks.DARK_OAK_PLANKS);
            int goldAt = h[0] < -1 ? h[0] : h[1] - 1;
            s.box(goldAt, LOW + 2, h[2] - 1, goldAt + 1, LOW + 2, h[2], Blocks.RAW_GOLD_BLOCK);
        }
        // The road has to know this part too, or nobody could be put back into it.
        for (int z = REEF; z > FORGE; z--) for (int x = -2; x <= 2; x++) road.set(x, LOW, z, floor);
        for (int[] h : heaps) road.box(Math.max(-2, h[0]), LOW + 1, h[2] - 1, Math.min(2, h[1]), LOW + 1, h[2], Blocks.DARK_OAK_PLANKS);
    }

    /** Over a crater on plates of basalt. Every bellows gives you a push to the next. */
    private static void forge(Site site, Sculpt road, Sculpt s) {
        Mix floor = Mix.patches(Blocks.SMOOTH_BASALT, 4, Blocks.POLISHED_BASALT, 1), under = Mix.patches(Blocks.BLACKSTONE, 2, Blocks.SMOOTH_BASALT, 2, Blocks.MAGMA_BLOCK, 1);
        int[][] plates = {{FORGE, FORGE - 9}, {FORGE - 13, FORGE - 22}, {FORGE - 26, FRAMES + 1}};
        for (int[] p : plates) {
            Stuff.island(road, -HALF, p[1], HALF, p[0], LOW, floor, Mix.of(Blocks.WAXED_CUT_COPPER), under, 4);
        }
        for (int i = 0; i < 2; i++) {
            int z = plates[i][1];
            for (int x : new int[] {-4, 3}) {
                road.box(x, LOW, z + 1, x + 1, LOW, z + 2, Blocks.WAXED_COPPER_GRATE);
                site.launches.add(new Site.Launch(new AABB(x, LOW + 1, z + 1, x + 2, LOW + 1.6, z + 3), new Vec3(0, 0.75, -1.0)));
            }
        }
        // The crater: a ring of cliffs round a lake of lava. It hangs in the air like everything else here.
        double cz = FORGE - 20;
        // Nobody walks about down there.
        site.pits.add(new AABB(-60, LOW - 40, cz - 50, 60, LOW - 7, cz + 36));
        s.fill(Sdf.lathe(0.5, cz, 34, LOW - 20, LOW + 14, y -> 27 + Math.abs(y - (LOW - 10)) * 0.12).cut(Sdf.cylinder(0.5, cz, 21, LOW - 14, LOW + 40)).cut(Sdf.box(-11, LOW - 3, cz - 60, 12, LOW + 40, cz + 60)).rough(s.seed, 5, 2.5), under);
        s.fill(Sdf.cylinder(0.5, cz, 22, LOW - 15, LOW - 13), Mix.of(Blocks.SMOOTH_BASALT));
        s.fill(Sdf.cylinder(0.5, cz, 19, LOW - 13, LOW - 13), Mix.of(Blocks.SHROOMLIGHT));
    }

    /** Lawn, and three pictures you run through. Outside them Grok has already been. */
    private static void frames(Sculpt road, Sculpt s) {
        for (int z = FRAMES; z > DEAD_END; z--) {
            int part = (FRAMES - z) / 8;
            for (int x = -HALF; x <= HALF; x++) {
                Mix top = part % 2 == 0 ? Mix.of(Blocks.SMOOTH_STONE) : Onb.GROUND;
                road.set(x, LOW, z, top);
                road.box(x, LOW - 3, z, x, LOW - 1, z, part % 2 == 0 ? Mix.of(Blocks.STONE) : Onb.SOIL);
            }
            if (part % 2 == 1 && Math.floorMod(z, 3) == 0) for (int x : new int[] {-HALF, HALF}) road.set(x, LOW + 1, z, Onb.FLOWERS);
        }
        for (int i = 0; i < 3; i++) Scraps.frame(road, 0, LOW + 1, FRAMES - 8 - i * 8, 5, 8, i % 2 == 0 ? Blocks.CUT_SANDSTONE : Blocks.CHERRY_PLANKS);
        // Nobody trips over a frame.
        for (int i = 0; i < 3; i++) for (int x = -4; x <= 4; x++) road.set(x, LOW + 1, FRAMES - 8 - i * 8, Sculpt.AIR);
        for (int side = -1; side <= 1; side += 2) {
            Stuff.rock(s, side * 17, FRAMES - 12, LOW - 2, 8);
            Stuff.birch(s, side * 15, LOW - 1, FRAMES - 10, 7, side < 0 ? Blocks.CHERRY_LEAVES : Blocks.BIRCH_LEAVES);
            Stuff.birch(s, side * 20, LOW - 1, FRAMES - 15, 6, side < 0 ? Blocks.BIRCH_LEAVES : Blocks.CHERRY_LEAVES);
        }
    }
}
