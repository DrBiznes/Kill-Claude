package com.killclaude.rooms.content.onboarding;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.director.LootRolls.Source;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Onb;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The Drop Tower, a wing that stands on the Campus (FIRST_PLAYABLE §3): a test rig built round
 * something shaped like a rocket. Up the inside of the frame, out onto the outside of it, and off the
 * top into the pool.
 */
final class DropTower {
    private DropTower() {}

    static final int X = 60, Z = -52, FLOOR = 37;
    private static final int F = FLOOR + 1, FRAME = 10, MID = F + 22, TOP = F + 46;

    static void build(Site site, Sculpt s) {
        s.depth = 0.2f;
        s.box(X - 13, FLOOR, Z - 13, X + 13, FLOOR, Z + 13, Onb.FLOOR);
        s.clear(X - 13, F, Z - 13, X + 13, F + 8, Z + 13);
        frame(s);
        // The thing being tested.
        s.fill(Sdf.lathe(X + 0.5, Z + 0.5, 4, F, TOP + 7, y -> y < F + 5 ? 3.7 : y > TOP - 6 ? 3.7 * Math.sqrt(Math.max(0, 1 - Math.pow((y - TOP + 6) / 14, 2))) : 3.4),
                (x, y, z, seed, depth) -> {
                    int v = Math.floorMod(y - F, 11);
                    return (v == 0 || v == 1 ? Onb.METAL : v == 6 ? Onb.PANEL : Onb.WALL).at(x, y, z, seed, depth);
                });

        // The base hall: walls between the legs, one way in.
        for (int i = -FRAME; i <= FRAME; i++) {
            for (int y = F; y < F + 7; y++) {
                for (int[] p : new int[][] {{i, -FRAME}, {i, FRAME}, {-FRAME, i}, {FRAME, i}}) {
                    boolean window = y >= F + 2 && y <= F + 4 && Math.floorMod(p[0] + p[1], 5) != 0;
                    s.set(X + p[0], y, Z + p[1], window ? Blocks.LIGHT_GRAY_STAINED_GLASS.defaultBlockState() : y == F + 6 ? Onb.PANEL.at(X + p[0], y, Z + p[1], s.seed, 0) : Onb.WALL.at(X + p[0], y, Z + p[1], s.seed, 0));
                }
            }
        }
        Halls.gate(site, s, "gate_drop_tower", X - FRAME, F, Z, Direction.WEST, true);
        site.slots.add("drop_tower");
        site.arrival("gate_drop_tower", X - 15 + 0.5, F, Z + 0.5, 90);
        site.labels.put("gate_drop_tower", new Vec3(X - FRAME - 0.8, F + 6, Z + 0.5));
        site.chest("drop_base", X + 7, F, Z + 7, Direction.WEST, Source.CHEST, 1, null);
        site.fights.add(new Site.Fight("drop_base", box(X - 8, F, Z - 9, X + 9, F + 3, Z + 9), List.of(), List.of(), List.of(ground(X + 7, F, Z - 7), ground(X, F, Z + 7), ground(X + 7, F, Z), ground(X, F, Z - 7),
                air(X, F + 10, Z - 7)), 6, 1, false, null, null));

        // Inside: a turn and a bit round the rocket.
        for (int i = 0; i < 10; i++) step(s, 180 + 45 * (i + 1), 7, F + 2 * (i + 1));
        int last = 180 + 45 * 10;
        s.fill(Sdf.box(X - 9, MID - 1, Z - 9, X + 9, MID - 1, Z + 9), (x, y, z, seed, depth) -> {
            double a = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(z - Z, x - X))) - last - 30, 360);
            var there = s.v.at(x, y, z);
            return !there.isAir() || a > 225 ? there : (Math.max(Math.abs(x - X), Math.abs(z - Z)) == 9 ? Onb.METAL : Onb.FLOOR).at(x, y, z, seed, depth);
        });
        site.chest("drop_mid", X + 7, MID, Z + 7, Direction.NORTH, Source.CHEST, 1, null);
        clearDeckSpot(s, X + 7, Z + 7);
        site.fights.add(new Site.Fight("drop_mid", box(X - 9, MID, Z - 9, X + 9, MID + 4, Z + 9), List.of(), List.of(),
                List.of(air(X + 16, MID + 5, Z), air(X, MID + 6, Z + 17), air(X - 16, MID + 5, Z + 2), air(X, MID + 5, Z - 16)), 9, 2, false, null, null));

        // Outside: the same again with nothing between you and the valley.
        int[][] out = {{-13, 8}, {-13, 2}, {-13, -3}, {-13, -8}, {-14, -14}, {-8, -13}, {-2, -13}, {3, -13}, {8, -13}, {14, -14}, {13, -8}};
        for (int i = 0; i < out.length; i++) {
            int x = X + out[i][0], z = Z + out[i][1], y = MID + 2 * (i + 1) - 1;
            s.box(x - 1, y, z - 1, x + 1, y, z + 1, Onb.DECK);
            s.set(x, y, z, Onb.LIGHT);
            // A strut under it, back to the legs or the rocket, so nothing hangs in the air.
            boolean alongX = Math.abs(out[i][0]) == 13;
            for (int k = 0; k < 13 - 3; k++) {
                int px = alongX ? x - Integer.signum(out[i][0]) * k : x, pz = alongX ? z : z - Integer.signum(out[i][1]) * k;
                if (k <= 4 && s.v.isAir(px, y - 1, pz)) s.set(px, y - 1, pz, Onb.STEEL);
            }
        }

        // The top, the wool and the way down.
        s.fill(Sdf.box(X - 9, TOP - 1, Z - 9, X + 9, TOP - 1, Z + 9), (x, y, z, seed, depth) -> {
            var there = s.v.at(x, y, z);
            return !there.isAir() ? there : (Math.max(Math.abs(x - X), Math.abs(z - Z)) == 9 ? Onb.METAL : Onb.FLOOR).at(x, y, z, seed, depth);
        });
        s.box(X - 1, TOP - 1, Z + 10, X + 1, TOP - 1, Z + 16, Onb.DECK);
        s.set(X, TOP - 1, Z + 16, Onb.LIGHT);
        s.set(X + 6, TOP, Z, Blocks.QUARTZ_PILLAR);
        s.set(X + 6, TOP - 1, Z, Onb.LIGHT);
        site.wools.put("drop_tower", new BlockPos(X + 6, TOP + 1, Z));
        site.chest("drop_top", X - 6, TOP, Z, Direction.EAST, Source.CHEST, 2, null);
        s.sign(X + 3, TOP, Z + 8, Direction.NORTH, "killclaude.sign.dive", 3);

        // The pool.
        int pz = Z + 22;
        s.fill(Sdf.cylinder(X + 0.5, pz + 0.5, 9.5, FLOOR - 7, FLOOR), Onb.BASE);
        s.carve(Sdf.cylinder(X + 0.5, pz + 0.5, 9.5, F, F + 6));
        s.fill(Sdf.cylinder(X + 0.5, pz + 0.5, 8, FLOOR - 6, FLOOR - 1), Mix(Blocks.WATER));
        s.carve(Sdf.cylinder(X + 0.5, pz + 0.5, 8, FLOOR, FLOOR));
        s.fill(Sdf.cylinder(X + 0.5, pz + 0.5, 2, FLOOR - 7, FLOOR - 7), Mix(Blocks.SEA_LANTERN));
        site.camera("rig", X - 34, F + 14, Z + 34, X, F + 26, Z).camera("rig_in", X - 7, F + 3, Z + 8, X + 2, F + 14, Z - 4).camera("rig_top", X - 8, TOP + 3, Z - 8, X + 4, TOP, Z + 8)
                .camera("rig_mid", X - 8, MID + 3, Z + 8, X + 6, MID + 1, Z - 6);
        s.depth = 0;
    }

    private static com.killclaude.rooms.kit.Mix Mix(net.minecraft.world.level.block.Block block) {
        return com.killclaude.rooms.kit.Mix.of(block);
    }

    private static void clearDeckSpot(Sculpt s, int x, int z) {
        s.set(x, MID - 1, z, Onb.FLOOR);
        s.clear(x, MID, z, x, MID + 1, z);
    }

    /** A plate three across whose top a player stands on at {@code feet}. */
    private static void step(Sculpt s, double degrees, double r, int feet) {
        double a = Math.toRadians(degrees);
        int x = (int) Math.floor(X + 0.5 + Math.cos(a) * r), z = (int) Math.floor(Z + 0.5 + Math.sin(a) * r);
        s.box(x - 1, feet - 1, z - 1, x + 1, feet - 1, z + 1, Onb.DECK);
        s.set(x, feet - 1, z, Onb.LIGHT);
    }

    private static void frame(Sculpt s) {
        for (int cx = -1; cx <= 1; cx += 2) {
            for (int cz = -1; cz <= 1; cz += 2) {
                int x = X + cx * FRAME, z = Z + cz * FRAME;
                s.box(x, F, z, x + cx, TOP + 4, z + cz, (bx, y, bz, seed, depth) -> (y - F) % 12 < 2 ? Onb.METAL.at(bx, y, bz, seed, depth) : Onb.STEEL.at(bx, y, bz, seed, depth));
            }
        }
        for (int y : new int[] {F + 10, F + 22, F + 34, TOP + 4}) {
            for (int i = -FRAME; i <= FRAME; i++) {
                s.set(X + i, y, Z - FRAME, Onb.STEEL);
                s.set(X + i, y, Z + FRAME, Onb.STEEL);
                s.set(X - FRAME, y, Z + i, Onb.STEEL);
                s.set(X + FRAME, y, Z + i, Onb.STEEL);
            }
        }
        // Cross bracing on the two sides nobody climbs through.
        for (int y0 = F + 10; y0 < TOP - 8; y0 += 12) {
            for (int i = 0; i <= 20; i++) {
                int y = y0 + i * 12 / 20;
                s.set(X - FRAME + i, y, Z - FRAME, Blocks.IRON_BARS);
                s.set(X + FRAME - i, y, Z - FRAME, Blocks.IRON_BARS);
            }
        }
    }
}
