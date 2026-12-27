package com.killclaude.rooms.content.onboarding;

import static com.killclaude.rooms.level.Site.air;

import com.killclaude.director.LootRolls.Source;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Onb;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The Greenhouse, a wing that stands on the Campus (FIRST_PLAYABLE §3). Under the dome is a basin with
 * islands at different heights. Three valves raise the water, and each time it carries you to the next.
 */
final class Greenhouse {
    private Greenhouse() {}

    static final int X = 66, Z = 46, FLOOR = 36;
    /** Feet on the rim, the basin's lowest block, and the water it starts with. */
    private static final int RIM = 47, BOTTOM = 28, WATER = 31;
    private static final double OUTER = 27, BASIN = 19.9;

    static void build(Site site, Sculpt s) {
        s.depth = 0.45f;
        s.fill(Sdf.cylinder(X + 0.5, Z + 0.5, 30, FLOOR, FLOOR), Onb.PATH);
        // The drum the dome stands on.
        s.fill(Sdf.cylinder(X + 0.5, Z + 0.5, OUTER, BOTTOM - 3, RIM - 1), (x, y, z, seed, depth) -> {
            double a = (Math.atan2(z - Z, x - X) / (Math.PI * 2) + 1) * 20;
            boolean fin = Math.abs(a - Math.round(a)) < 0.1;
            return (y == RIM - 1 || y == FLOOR + 1 ? Onb.BASE : fin || y == RIM - 2 ? Onb.PANEL : Onb.WALL).at(x, y, z, seed, depth);
        });
        s.fill(Sdf.cylinder(X + 0.5, Z + 0.5, OUTER - 1, RIM - 1, RIM - 1), Onb.FLOOR);
        s.carve(Sdf.cylinder(X + 0.5, Z + 0.5, BASIN, BOTTOM, RIM + 2));
        s.fill(Sdf.cylinder(X + 0.5, Z + 0.5, BASIN + 1, RIM - 1, RIM - 1).cut(Sdf.cylinder(X + 0.5, Z + 0.5, BASIN, RIM - 1, RIM - 1)), Onb.METAL);
        s.fill(Sdf.cylinder(X + 0.5, Z + 0.5, BASIN, BOTTOM - 1, BOTTOM - 1), Mix.patches(Blocks.MOSS_BLOCK, 4, Blocks.CALCITE, 3, Blocks.CLAY, 2));
        // Marks on the wall at the heights the water will come to.
        for (int y : new int[] {36, 42, 45}) {
            s.fill(Sdf.cylinder(X + 0.5, Z + 0.5, BASIN + 0.9, y, y).cut(Sdf.cylinder(X + 0.5, Z + 0.5, BASIN, y, y)), Mix.uniform(Blocks.GRAY_CONCRETE, 5, Blocks.SEA_LANTERN, 1));
        }

        // The dome.
        Sdf dome = Sdf.sphere(X + 0.5, RIM - 1, Z + 0.5, OUTER).cut(Sdf.box(X - 40, 0, Z - 40, X + 40, RIM - 1, Z + 40));
        s.carve(dome);
        s.fill(Sdf.of(dome.bounds(), (x, y, z) -> {
            double d = Math.sqrt((x - X - 0.5) * (x - X - 0.5) + (y - RIM + 1) * (y - RIM + 1) + (z - Z - 0.5) * (z - Z - 0.5));
            return Math.max(RIM - y, Math.max(d - OUTER, OUTER - 1.3 - d));
        }), (x, y, z, seed, depth) -> {
            double a = (Math.atan2(z - Z, x - X) / (Math.PI * 2) + 1) * 20, r = Math.hypot(x - X, z - Z);
            boolean rib = Math.abs(a - Math.round(a)) * Math.PI * 2 * r / 20 < 0.7 && r > 5 || (y - RIM) % 9 == 8 || r < 5;
            return rib ? Blocks.QUARTZ_BLOCK.defaultBlockState() : Blocks.GLASS.defaultBlockState();
        });

        // Up to the door.
        int f = FLOOR + 1;
        s.box(24, FLOOR, Z - 4, 40, FLOOR, Z + 4, Onb.FLOOR);
        s.clear(24, f, Z - 4, 38, f + 20, Z + 4);
        s.box(38, f, Z - 4, 41, RIM - 1, Z + 4, Onb.WALL);
        s.flight(28, f, Z - 2, Direction.EAST, 5, 10, Blocks.SMOOTH_QUARTZ_STAIRS, Onb.WALL);
        for (int i = 0; i < 10; i++) {
            for (int side : new int[] {-3, 3}) s.box(28 + i, f, Z + side, 28 + i, f + i + 1, Z + side, Onb.WALL);
            for (int y = f; y < f + i; y++) s.box(28 + i, y, Z - 2, 28 + i, y, Z + 2, Onb.STEEL);
        }
        s.box(38, RIM - 1, Z - 2, 46, RIM - 1, Z + 2, Onb.FLOOR);
        s.clear(38, RIM, Z - 2, 45, RIM + 3, Z + 2);
        Halls.gate(site, s, "gate_greenhouse", 40, RIM, Z, Direction.WEST, true);
        site.slots.add("greenhouse");
        site.arrival("gate_greenhouse", 25.5, f, Z + 0.5, 90);
        site.labels.put("gate_greenhouse", new Vec3(38.5, RIM + 6, Z + 0.5));
        s.sign(44, RIM, Z + 3, Direction.WEST, "killclaude.sign.greenhouse", 4);

        water(site, s, BOTTOM, WATER);
        // Islands: pale stems with a garden on top.
        island(s, -10, 7, 3.6, 32);
        island(s, 9, 8, 3.4, 37);
        island(s, 8, -10, 3.8, 43);
        island(s, 0, 0, 5.4, 46);
        valve(site, s, "valve1", -10, 7, 33, 36);
        valve(site, s, "valve2", 9, 8, 38, 42);
        valve(site, s, "valve3", 8, -10, 44, 45);
        // What the water will do, for the reachability check.
        site.route(X - 9, 33, Z + 7, X + 8, 38, Z + 7).route(X + 8, 38, Z + 8, X + 7, 44, Z - 9).route(X + 7, 44, Z - 10, X + 2, RIM, Z + 3);
        site.link(X + 2, RIM, Z + 3, X - 21, RIM, Z);

        // The tree in the middle, and steps up it.
        s.depth = 0;
        Onb.tree(s, X, RIM, Z, 19, 7.5);
        int[][] steps = {{3, -2, 1}, {0, -5, 3}, {-4, -2, 5}, {-3, 3, 7}, {2, 4, 9}};
        for (int[] p : steps) {
            s.clear(X + p[0] - 1, RIM + p[2] + 1, Z + p[1] - 1, X + p[0] + 1, RIM + p[2] + 5, Z + p[1] + 1);
            s.box(X + p[0] - 1, RIM + p[2], Z + p[1] - 1, X + p[0] + 1, RIM + p[2], Z + p[1] + 1, Onb.DECK);
        }
        s.clear(X - 1, RIM + 10, Z + 2, X + 5, RIM + 14, Z + 9);
        s.box(X, RIM + 9, Z + 2, X + 4, RIM + 9, Z + 9, Onb.DECK);
        com.killclaude.rooms.style.WoolStand.build(site, s, "greenhouse", X + 2, RIM + 10, Z + 4, Direction.SOUTH);
        site.chest("greenhouse", X - 3, RIM, Z - 2, Direction.SOUTH, Source.CHEST, 2, null);
        site.chest("greenhouse_low", X + 14, BOTTOM, Z - 2, Direction.WEST, Source.HIDDEN_CHEST, 1, null);
        s.box(X + 13, BOTTOM - 1, Z - 4, X + 17, BOTTOM - 1, Z, Onb.STEEL);

        // A ladder out, from the bottom to the rim.
        for (int y = BOTTOM; y < RIM; y++) s.set(X, y, Z + 19, y <= WATER ? Campus.ladder(Direction.NORTH).setValue(net.minecraft.world.level.block.LadderBlock.WATERLOGGED, true) : Campus.ladder(Direction.NORTH));
        for (int i = 0; i < 14; i++) {
            double a = i / 14.0 * Math.PI * 2 + 0.2;
            int x = (int) Math.floor(X + 0.5 + Math.cos(a) * 23.6), z = (int) Math.floor(Z + 0.5 + Math.sin(a) * 23.6);
            if (Math.abs(z - Z) < 5 && x < X || Math.abs(x - X) < 3) continue;
            if (i % 3 == 0) Onb.tree(s, x, RIM, z, 5, 2.6);
            else Onb.planter(s, x - 1, RIM, z - 1, x + 1, z + 1);
        }
        Onb.drips(s, X - 24, RIM + 6, Z - 24, X + 24, RIM + 26, Z + 24, 0.02);
        List<Site.Spawn> spawns = List.of(air(X - 14, RIM + 5, Z - 8), air(X + 14, RIM + 6, Z + 4), air(X - 4, RIM + 7, Z - 15), air(X - 12, RIM + 5, Z + 10));
        site.fights.add(new Site.Fight("greenhouse", Campus.NEVER, List.of(), List.of(), spawns, 9, 2, false, null, null));
        site.camera("dome", X - 52, FLOOR + 16, Z + 36, X, RIM + 4, Z).camera("dome_in", X - 23, RIM + 4, Z + 3, X + 6, RIM - 4, Z - 2).camera("dome_low", X - 12, 36, Z + 12, X + 8, 42, Z - 8);
        s.depth = 0;
    }

    private static void island(Sculpt s, int dx, int dz, double r, int top) {
        s.fill(Sdf.lathe(X + dx + 0.5, Z + dz + 0.5, r + 1, BOTTOM, top, y -> {
            double t = (y - BOTTOM) / (top + 1 - BOTTOM);
            return r * (0.55 + 0.45 * Math.pow(t, 4)) + 0.5 * Math.pow(1 - t, 6);
        }), (x, y, z, seed, depth) -> y == top ? Onb.MOSS.at(x, y, z, seed, depth) : y == top - 1 ? Onb.PANEL.at(x, y, z, seed, depth) : Onb.WALL.at(x, y, z, seed, depth));
    }

    /** Fills whatever is empty in the basin between two heights. */
    private static void water(Site site, Sculpt out, int y0, int y1) {
        for (int y = y0; y <= y1; y++) {
            for (int x = X - 20; x <= X + 20; x++) {
                for (int z = Z - 20; z <= Z + 20; z++) {
                    if (Math.hypot(x - X, z - Z) <= BASIN && site.volume.isAir(x, y, z)) out.set(x, y, z, Blocks.WATER);
                }
            }
        }
    }

    private static void valve(Site site, Sculpt s, String id, int dx, int dz, int feet, int level) {
        int x = X + dx, z = Z + dz;
        s.set(x, feet, z, Blocks.QUARTZ_PILLAR);
        s.set(x, feet + 1, z, Sculpt.facing(Blocks.POLISHED_BLACKSTONE_BUTTON, Direction.WEST).setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.ATTACH_FACE,
                net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
        s.box(x + 1, feet, z, x + 1, feet + 2, z, Onb.METAL);
        s.set(x + 1, feet + 3, z, Onb.LIGHT);
        site.interacts.add(new Site.Interact(id, new BlockPos(x, feet + 1, z), (live, player) -> turn(live, id, level)));
    }

    /** One layer every half second, so you see it come. */
    private static void turn(LiveSite live, String id, int level) {
        int from = (int) live.memory().getOrDefault("water", WATER);
        if (level <= from) return;
        live.memory().put("water", level);
        live.sound(new BlockPos(X, RIM, Z), SoundEvents.BUCKET_EMPTY, 2f, 0.6f);
        for (int y = from + 1; y <= level; y++) {
            int layer = y;
            live.after((y - from) * 10, () -> {
                for (int x = X - 20; x <= X + 20; x++) {
                    for (int z = Z - 20; z <= Z + 20; z++) {
                        BlockPos at = new BlockPos(x, layer, z);
                        if (Math.hypot(x - X, z - Z) > BASIN) continue;
                        var there = live.site.authored(at);
                        if (there.is(Blocks.LADDER)) live.set(at, there.setValue(net.minecraft.world.level.block.LadderBlock.WATERLOGGED, true));
                        else if (there.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty()) live.set(at, Blocks.WATER.defaultBlockState());
                    }
                }
                if (layer % 2 == 0) live.sound(new BlockPos(X, layer, Z), SoundEvents.BUCKET_EMPTY, 1.5f, 0.7f);
            });
        }
        if (id.equals("valve3")) live.after(30, () -> live.start("greenhouse"));
    }
}
