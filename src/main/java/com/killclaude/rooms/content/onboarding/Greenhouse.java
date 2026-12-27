package com.killclaude.rooms.content.onboarding;

import static com.killclaude.rooms.level.Site.air;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.Site.SupplyKind;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Look;
import com.killclaude.rooms.style.Looks;
import com.killclaude.rooms.style.Onb;
import com.killclaude.rooms.style.Props;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The Greenhouse, a wing that stands on the layer's own ground (FIRST_PLAYABLE §3). Under the dome is a basin with
 * islands at different heights. Three valves raise the water, and each time it carries you to the next. On the middle
 * island grows a flower the size of a house (STORY §5e).
 */
final class Greenhouse {
    private static final double OUTER = 27, BASIN = 19.9;

    private final Site site;
    private final Sculpt s;
    /** The middle, the floor block outside, feet on the rim, the basin's lowest block, and the water it starts with. */
    private final int x, z, floor, rim, bottom, water;

    private Greenhouse(Site site, Sculpt s, int x, int z, int floor) {
        this.site = site;
        this.s = s;
        this.x = x;
        this.z = z;
        this.floor = floor;
        this.rim = floor + 11;
        this.bottom = floor - 8;
        this.water = floor - 5;
    }

    /** Takes 31 blocks round (x, z), stairs west to x - 43, 13 down and 40 up. The door faces west. */
    static void build(Site site, Sculpt s, int x, int z, int floor) {
        Look before = s.look;
        float depth = s.depth;
        s.look = Looks.GLASSHOUSE;
        s.depth = 0.2f;
        Greenhouse house = new Greenhouse(site, s, x, z, floor);
        house.shell();
        site.mapInsides.add(Site.box(x - 27, floor - 9, z - 27, x + 27, floor + 38, z + 27));
        house.entrance();
        house.basin();
        house.flower();
        house.rim();
        s.look = before;
        s.depth = depth;
    }

    private void shell() {
        double cx = x + 0.5, cz = z + 0.5;
        s.fill(Sdf.cylinder(cx, cz, 30, floor, floor), s.look.floor);
        // The drum the dome stands on: brick, with buttresses, and a birch belt with lamps in it.
        s.fill(Sdf.cylinder(cx, cz, OUTER + 1.5, floor + 1, rim - 2), (bx, y, bz, seed, depth) -> {
            double a = (Math.atan2(bz - z, bx - x) / (Math.PI * 2) + 1) * 20;
            boolean fin = Math.abs(a - Math.round(a)) < 0.09;
            return fin ? y == floor + 6 ? s.look.light : Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState() : Sculpt.AIR;
        });
        s.fill(Sdf.cylinder(cx, cz, OUTER, bottom - 3, rim - 1), (bx, y, bz, seed, depth) -> {
            int v = y - floor;
            double a = (Math.atan2(bz - z, bx - x) / (Math.PI * 2) + 1) * 20, t = Math.abs(a - Math.round(a)) * 2;
            if (v >= 3 && v <= 7 && t > 0.45 && (v < 7 || t > 0.7)) return Blocks.WHITE_STAINED_GLASS.defaultBlockState();
            return v == 10 || v == 2 || v == 8 ? Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState() : v > 2 ? Blocks.SMOOTH_SANDSTONE.defaultBlockState() : Blocks.MUD_BRICKS.defaultBlockState();
        });
        s.fill(Sdf.cylinder(cx, cz, OUTER - 1, floor + 2, floor + 8).cut(Sdf.cylinder(cx, cz, OUTER - 2, floor + 2, floor + 8)), Mix.uniform(Blocks.OCHRE_FROGLIGHT, 1, Blocks.SMOOTH_SANDSTONE, 2));
        s.fill(Sdf.cylinder(cx, cz, OUTER - 1, rim - 1, rim - 1), s.look.floor);
        s.carve(Sdf.cylinder(cx, cz, BASIN, bottom, rim + 2));
        s.fill(ring(BASIN + 1, BASIN, rim - 1), s.look.rim);
        s.fill(ring(BASIN + 2, BASIN + 1, rim - 1), s.look.border);
        s.fill(Sdf.cylinder(cx, cz, BASIN, bottom - 1, bottom - 1), Mix.patches(Blocks.MOSS_BLOCK, 4, Blocks.PACKED_MUD, 3, Blocks.CLAY, 2));
        // The basin's wall: mud brick with birch hoops at the heights the water will come to.
        s.fill(Sdf.cylinder(cx, cz, BASIN + 1, bottom, rim - 2).cut(Sdf.cylinder(cx, cz, BASIN, bottom, rim - 2)), (bx, y, bz, seed, depth) -> {
            int v = y - floor;
            if (v != 0 && v != 6 && v != 9) return (v < -2 ? Mix.patches(Blocks.MOSS_BLOCK, 2, Blocks.MUD_BRICKS, 3) : Mix.of(Blocks.MUD_BRICKS)).at(bx, y, bz, seed, depth);
            return Mix.unit(Mix.hash(seed, bx, y, bz)) < 0.2 ? s.look.light : Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState();
        });

        Sdf dome = Sdf.sphere(cx, rim - 1, cz, OUTER).cut(Sdf.box(x - 40, floor - 40, z - 40, x + 40, rim - 1, z + 40));
        s.carve(dome);
        s.fill(Sdf.of(dome.bounds(), (px, y, pz) -> {
            double d = Math.sqrt((px - cx) * (px - cx) + (y - rim + 1) * (y - rim + 1) + (pz - cz) * (pz - cz));
            return Math.max(rim - y, Math.max(d - OUTER, OUTER - 1.3 - d));
        }), (bx, y, bz, seed, depth) -> {
            double a = (Math.atan2(bz - z, bx - x) / (Math.PI * 2) + 1) * 20, r = Math.hypot(bx - x, bz - z);
            boolean rib = Math.abs(a - Math.round(a)) * Math.PI * 2 * r / 20 < 0.7 && r > 5, hoop = (y - rim) % 9 == 8;
            if (r < 5) return Blocks.WAXED_COPPER_BLOCK.defaultBlockState();
            return rib && hoop ? s.look.light : rib || hoop ? Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState() : Blocks.GLASS.defaultBlockState();
        });
        s.fill(Sdf.lathe(cx, cz, 5, rim + 26, rim + 31, y -> y < rim + 28 ? 3.4 : y < rim + 29 ? 2.4 : 0.8), Mix.of(Blocks.WAXED_COPPER_BLOCK));
    }

    private Sdf ring(double outer, double inner, int y) {
        return Sdf.cylinder(x + 0.5, z + 0.5, outer, y, y).cut(Sdf.cylinder(x + 0.5, z + 0.5, inner, y, y));
    }

    private void entrance() {
        int f = floor + 1, x0 = x - 42;
        s.box(x0, floor, z - 4, x0 + 16, floor, z + 4, s.look.floor);
        s.clear(x0, f, z - 4, x0 + 14, f + 20, z + 4);
        s.box(x0 + 14, f, z - 4, x0 + 17, rim - 1, z + 4, Blocks.MUD_BRICKS);
        s.flight(x0 + 4, f, z - 2, Direction.EAST, 5, 10, Blocks.MUD_BRICK_STAIRS, Mix.of(Blocks.MUD_BRICKS));
        for (int i = 0; i < 10; i++) {
            for (int side : new int[] {-3, 3}) {
                s.box(x0 + 4 + i, f, z + side, x0 + 4 + i, f + i, z + side, Blocks.MUD_BRICKS);
                s.set(x0 + 4 + i, f + i + 1, z + side, Sculpt.stairs(Blocks.BIRCH_STAIRS, Direction.EAST, false));
            }
            s.box(x0 + 4 + i, f, z - 2, x0 + 4 + i, f + i - 1, z + 2, Blocks.MUD_BRICKS);
            for (int w = -2; w <= 2; w++) s.set(x0 + 4 + i, f + i, z + w, Sculpt.stairs(Blocks.MUD_BRICK_STAIRS, Direction.EAST, false));
        }
        for (int side : new int[] {-1, 1}) {
            Props.lampPost(s, x0 + 3, f, z + side * 3, 3);
            int a = z + side * 4, b = z + side * 6;
            Props.flowerBed(s, x0 + 5, floor + 1, Math.min(a, b), x0 + 10, Math.max(a, b), side < 0 ? Blocks.PINK_TULIP : Blocks.DANDELION, Blocks.WHITE_TULIP);
        }
        s.box(x0 + 14, rim - 1, z - 2, x0 + 22, rim - 1, z + 2, s.look.floor);
        s.clear(x0 + 14, rim, z - 2, x0 + 21, rim + 3, z + 2);
        Halls.gate(site, s, "gate_greenhouse", x0 + 16, rim, z, Direction.WEST, true);
        site.slots.add("greenhouse");
        site.arrival("gate_greenhouse", x0 + 1.5, f, z + 0.5, 90);
        site.arrival("in_greenhouse", x - 21.5, rim, z + 0.5, -90);
        site.buildings.put("greenhouse", new Site.Building("greenhouse", List.of(Site.box(x - 25, bottom - 2, z - 26, x + 26, rim + 45, z + 26)),
                Site.box(x0 + 12, rim - 2, z - 2, x0 + 15, rim + 2, z + 2)));
        site.labels.put("gate_greenhouse", new Vec3(x0 + 14.5, rim + 6, z + 0.5));
        s.sign(x0 + 20, rim, z + 3, Direction.WEST, "killclaude.sign.greenhouse", 4);
    }

    private void basin() {
        water(s, bottom, water);
        island(-10, 7, 3.6, floor - 4);
        island(9, 8, 3.4, floor + 1);
        island(8, -10, 3.8, floor + 7);
        island(0, 0, 5.4, rim - 1);
        valve("valve1", -10, 7, floor - 3, floor);
        valve("valve2", 9, 8, floor + 2, floor + 6);
        valve("valve3", 8, -10, floor + 8, floor + 9);
        site.onSetup.add(this::refill);
        // What the water will do, for the reachability check.
        site.route(x - 9, floor - 3, z + 7, x + 8, floor + 2, z + 7).route(x + 8, floor + 2, z + 8, x + 7, floor + 8, z - 9).route(x + 7, floor + 8, z - 10, x + 3, rim, z + 3);
        site.link(x + 3, rim, z + 3, x - 21, rim, z);
        site.supply("greenhouse_low", x + 14, bottom, z - 2, Direction.WEST, SupplyKind.MONEY);
        s.box(x + 13, bottom - 1, z - 4, x + 17, bottom - 1, z, Blocks.PACKED_MUD);
        // A ladder out, from the bottom to the rim.
        for (int y = bottom; y < rim; y++) {
            s.set(x, y, z + 19, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.NORTH).setValue(net.minecraft.world.level.block.LadderBlock.WATERLOGGED, y <= water));
        }
        // Lily pads and reeds would stop the water rising: what grows here grows under it.
        for (int px = x - 19; px <= x + 19; px++) {
            for (int pz = z - 19; pz <= z + 19; pz++) {
                if (s.v.at(px, bottom, pz).is(Blocks.WATER) && s.v.isFull(px, bottom - 1, pz) && s.roll(px, 0, pz, 64) < 0.14) s.set(px, bottom, pz, Blocks.SEAGRASS);
            }
        }
    }

    /** The flower on the middle island: leaves for steps, and a crown where the branch's boss grows (docs/BOSSES.md). */
    private void flower() {
        double cx = x + 0.5, cz = z + 0.5;
        int crown = rim + 13;
        Props.giantFlower(s, x, rim, z, crown, 9.5, Blocks.PINK_CONCRETE, Blocks.CHERRY_PLANKS);
        // One petal has fallen: that is the way in, over the two highest leaves.
        for (int px = x - 13; px <= x + 13; px++) {
            for (int pz = z - 13; pz <= z + 13; pz++) {
                double r = Math.hypot(px - x, pz - z), a = Math.toDegrees(Math.atan2(pz - z, px - x)) + 360;
                if (r > 4.2 && Math.abs(a - 315) < 23) s.clear(px, crown - 2, pz, px, crown + 4, pz);
            }
        }
        double[][] leaves = {{20, 1}, {90, 3}, {160, 5}, {230, 7}, {300, 9}, {330, 11}};
        for (double[] l : leaves) Props.leaf(s, cx, cz, l[0], 1.2, 5.6, rim + (int) l[1]);
        // The crown stays shut until the last water comes: a fast player can jump to the leaves from the rim.
        GardenerArena.build(site, s, x, crown, z);
        site.supply("greenhouse", x - 3, rim, z - 3, Direction.SOUTH);
    }

    private void rim() {
        for (int i = 0; i < 14; i++) {
            double a = i / 14.0 * Math.PI * 2 + 0.2;
            int px = (int) Math.floor(x + 0.5 + Math.cos(a) * 23.6), pz = (int) Math.floor(z + 0.5 + Math.sin(a) * 23.6);
            if (Math.abs(pz - z) < 5 && px < x || Math.abs(px - x) < 3) continue;
            if (i % 3 == 0) {
                Onb.tree(s, px, rim, pz, 7, 3.2);
                s.fill(Sdf.cylinder(px + 0.5, pz + 0.5, 1.8, rim - 1, rim - 1), Mix.of(Blocks.MOSS_BLOCK));
            } else if (i % 3 == 1) {
                Props.flowerBed(s, px - 1, rim, pz - 1, px + 1, pz + 1, i % 2 == 0 ? Blocks.PINK_TULIP : Blocks.OXEYE_DAISY, Blocks.WHITE_TULIP);
            } else {
                Onb.planter(s, px - 1, rim, pz - 1, px + 1, pz + 1);
            }
        }
        Onb.drips(s, x - 24, rim + 6, z - 24, x + 24, rim + 26, z + 24, 0.035);
        List<Site.Spawn> spawns = List.of(air(x - 14, rim + 5, z - 8), air(x + 14, rim + 6, z + 4), air(x - 4, rim + 7, z - 15), air(x - 12, rim + 5, z + 10));
        site.fights.add(new Site.Fight("greenhouse", Site.NEVER, List.of(), List.of(), spawns, 9, 2, false, null, null));
        site.camera("dome", x - 52, floor + 16, z + 36, x, rim + 4, z).camera("dome_in", x - 23, rim + 4, z + 3, x + 6, rim + 4, z - 2).camera("dome_low", x - 12, floor, z + 12, x + 8, floor + 6, z - 8)
                .camera("dome_crown", x - 9, rim + 20, z + 10, x, rim + 12, z).camera("dome_wool", x + 0.5, rim + 15.2, z + 2, x + 0.5, rim + 15, z + 6).camera("dome_door", x - 56, floor + 6, z + 6, x - 20, rim + 6, z);
    }

    /** A stem of packed mud and roots with a garden on top. */
    private void island(int dx, int dz, double r, int top) {
        s.fill(Sdf.lathe(x + dx + 0.5, z + dz + 0.5, r + 1, bottom, top, y -> {
            double t = (y - bottom) / (top + 1 - bottom);
            return r * (0.55 + 0.45 * Math.pow(t, 4)) + 0.5 * Math.pow(1 - t, 6);
        }), (bx, y, bz, seed, depth) -> y == top ? Blocks.MOSS_BLOCK.defaultBlockState() : y == top - 1 ? Blocks.ROOTED_DIRT.defaultBlockState()
                : Mix.patches(Blocks.PACKED_MUD, 5, Blocks.MUDDY_MANGROVE_ROOTS, 2, Blocks.MOSS_BLOCK, 1).at(bx, y, bz, seed, depth));
    }

    /** Fills whatever is empty in the basin between two heights. */
    private void water(Sculpt out, int y0, int y1) {
        for (int y = y0; y <= y1; y++) {
            for (int px = x - 20; px <= x + 20; px++) {
                for (int pz = z - 20; pz <= z + 20; pz++) {
                    if (Math.hypot(px - x, pz - z) <= BASIN && site.volume.isAir(px, y, pz)) out.set(px, y, pz, Blocks.WATER);
                }
            }
        }
    }

    private void valve(String id, int dx, int dz, int feet, int level) {
        int px = x + dx, pz = z + dz;
        s.set(px, feet, pz, s.look.stand);
        s.set(px, feet + 1, pz, Sculpt.facing(Blocks.POLISHED_BLACKSTONE_BUTTON, Direction.WEST).setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.ATTACH_FACE,
                net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
        s.box(px + 1, feet, pz, px + 1, feet + 2, pz, Blocks.WAXED_COPPER_BLOCK);
        s.set(px + 1, feet + 3, pz, s.look.light);
        site.interacts.add(new Site.Interact(id, new BlockPos(px, feet + 1, pz), (live, player) -> turn(live, id, level)));
    }

    /** One layer every half second, so you see it come. */
    private void turn(LiveSite live, String id, int level) {
        // Nothing noted yet: as it was built.
        int from = live.facts().has("progress", "water") ? live.facts().count("progress", "water") : water;
        if (level <= from) return;
        live.facts().set("progress", "water", level);
        live.sound(new BlockPos(x, rim, z), SoundEvents.BUCKET_EMPTY, 2f, 0.6f);
        for (int y = from + 1; y <= level; y++) {
            int layer = y;
            live.after((y - from) * 10, () -> {
                flood(live, layer);
                if (layer % 2 == 0) live.sound(new BlockPos(x, layer, z), SoundEvents.BUCKET_EMPTY, 1.5f, 0.7f);
            });
        }
        if (id.equals("valve3")) {
            live.openDoor("crown");
            live.after(30, () -> live.start("greenhouse"));
        }
    }

    private void flood(LiveSite live, int layer) {
        for (int px = x - 20; px <= x + 20; px++) {
            for (int pz = z - 20; pz <= z + 20; pz++) {
                BlockPos at = new BlockPos(px, layer, pz);
                if (Math.hypot(px - x, pz - z) > BASIN) continue;
                var there = live.site.authored(at);
                if (there.is(Blocks.LADDER)) live.set(at, there.setValue(net.minecraft.world.level.block.LadderBlock.WATERLOGGED, true));
                else if (there.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty()) live.set(at, Blocks.WATER.defaultBlockState());
            }
        }
    }

    /** The water as high as it was when the run was left. */
    private void refill(LiveSite live) {
        int level = live.facts().count("progress", "water");
        if (level == floor + 9) {
            // The last valve also calls the fight. Left before that was won: it can be turned again.
            if (live.isCleared("greenhouse")) live.openDoor("crown");
            else live.facts().set("progress", "water", level = floor + 6);
        }
        for (int y = water + 1; y <= level; y++) flood(live, y);
    }
}
