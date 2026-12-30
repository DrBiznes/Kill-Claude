package com.killclaude.rooms.content.onboarding.built.greenhouse;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.Site.SupplyKind;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Look;
import com.killclaude.rooms.style.Looks;
import com.killclaude.rooms.style.Onb;
import com.killclaude.rooms.style.Props;
import com.killclaude.rooms.style.WoolStand;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The Greenhouse, a wing that stands on the layer's own ground (docs/layers/onboarding/BRANCHES.md §5a). Under the dome is a pond with a round
 * garden in it, 28 across, where everything happens: {@link GardenerArena}. Beside it a flower the size of a house (STORY §5e)
 * grows out of the pond and leans over the garden. Its leaves are the stairs to the wool.
 */
public final class Greenhouse {
    private static final double OUTER = 27, BASIN = 19.9, GARDEN = 14;

    private final Site site;
    private final Sculpt s;
    /** The middle, the floor block outside, feet on the rim, feet in the garden, the pond's lowest water, and feet in the flower. */
    private final int x, z, floor, rim, garden, bottom, crown;

    private Greenhouse(Site site, Sculpt s, int x, int z, int floor) {
        this.site = site;
        this.s = s;
        this.x = x;
        this.z = z;
        this.floor = floor;
        this.rim = floor + 11;
        this.garden = rim - 6;
        this.bottom = garden - 4;
        this.crown = garden + 19;
    }

    /** Takes 31 blocks round (x, z), stairs west to x - 43, 3 down and 40 up. The door faces west. */
    public static void build(Site site, Sculpt s, int x, int z, int floor) {
        Look before = s.look;
        float depth = s.depth;
        s.look = Looks.GLASSHOUSE;
        s.depth = 0.2f;
        Greenhouse house = new Greenhouse(site, s, x, z, floor);
        house.shell();
        site.mapInsides.add(Site.box(x - 27, floor - 1, z - 27, x + 27, floor + 38, z + 27));
        house.entrance();
        house.pond();
        house.garden();
        house.flower();
        house.rim();
        site.hints("greenhouse")
                .step("flower_one", live -> live.facts().count("progress", "garden") < 1)
                .step("fight_one", live -> !live.isCleared("greenhouse"))
                .step("flower_two", live -> live.facts().count("progress", "garden") < 2)
                .step("fight_two", live -> !live.isCleared("greenhouse_2"))
                .step("flower_three", live -> live.facts().count("progress", "garden") < 3)
                .step("boss", live -> !live.isCleared("greenhouse_crown"))
                .step("wool", live -> true);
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
        // The pond's wall: mud brick with birch hoops at the heights the water stands at and comes to.
        s.fill(Sdf.cylinder(cx, cz, BASIN + 1, bottom, rim - 2).cut(Sdf.cylinder(cx, cz, BASIN, bottom, rim - 2)), (bx, y, bz, seed, depth) -> {
            int v = y - floor;
            if (v != garden - 1 - floor && v != garden + 3 - floor) return (y < garden - 2 ? Mix.patches(Blocks.MOSS_BLOCK, 2, Blocks.MUD_BRICKS, 3) : Mix.of(Blocks.MUD_BRICKS)).at(bx, y, bz, seed, depth);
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
    }

    private void pond() {
        for (int y = bottom; y < garden; y++) {
            for (int px = x - 20; px <= x + 20; px++) {
                for (int pz = z - 20; pz <= z + 20; pz++) if (away(px, pz) <= BASIN) s.set(px, y, pz, Blocks.WATER);
            }
        }
        // Ladders out, from the bottom to the rim.
        for (int side : new int[] {-1, 1}) {
            for (int y = bottom; y < rim; y++) {
                s.set(x, y, z + side * 19, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, side > 0 ? Direction.NORTH : Direction.SOUTH)
                        .setValue(net.minecraft.world.level.block.LadderBlock.WATERLOGGED, y < garden));
            }
        }
        site.supply("greenhouse_low", x - 12, bottom, z - 12, Direction.SOUTH, SupplyKind.MONEY);
        for (int px = x - 19; px <= x + 19; px++) {
            for (int pz = z - 19; pz <= z + 19; pz++) {
                if (away(px, pz) > GARDEN + 1 && away(px, pz) < BASIN - 1 && s.roll(px, 0, pz, 64) < 0.2 && (px != x - 12 || pz != z - 12)) s.set(px, bottom, pz, Blocks.SEAGRASS);
            }
        }
    }

    private double away(int px, int pz) {
        return Math.hypot(px - x, pz - z);
    }

    /** The round garden in the pond: a bed in the middle where the boss grows, six paths, grass, and the way in from the rim. */
    private void garden() {
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, GARDEN, bottom, garden - 2), Mix.patches(Blocks.MUD_BRICKS, 4, Blocks.PACKED_MUD, 2, Blocks.MOSS_BLOCK, 2));
        for (int px = x - 14; px <= x + 14; px++) {
            for (int pz = z - 14; pz <= z + 14; pz++) {
                double r = away(px, pz), a = (Math.toDegrees(Math.atan2(pz - z, px - x)) + 360) % 60;
                if (r > GARDEN) continue;
                boolean path = r * Math.sin(Math.toRadians(Math.min(a, 60 - a))) < 1.1 || r > 6.4 && r < 7.6;
                int y = garden - 1;
                if (r > GARDEN - 1) s.set(px, y, pz, Math.floorMod(px * 3 + pz * 5, 11) == 0 ? s.look.light : Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState());
                else if (r > GARDEN - 2) s.set(px, y, pz, s.look.rim);
                else if (r < 3.2) s.set(px, y, pz, Mix.uniform(Blocks.ROOTED_DIRT, 3, Blocks.PODZOL, 1));
                else if (r < 4.2) s.set(px, y, pz, Blocks.STRIPPED_BIRCH_WOOD);
                else if (path) s.set(px, y, pz, s.look.floor);
                else s.set(px, y, pz, Blocks.MOSS_BLOCK);
            }
        }
        // Down from the rim, five wide.
        for (int i = 0; i < 5; i++) {
            int px = x - 15 - i;
            for (int w = -3; w <= 3; w++) {
                boolean cheek = Math.abs(w) == 3;
                s.box(px, bottom, z + w, px, garden - 1 + i, z + w, Blocks.MUD_BRICKS);
                s.set(px, garden + i, z + w, cheek ? Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState() : Sculpt.stairs(Blocks.MUD_BRICK_STAIRS, Direction.WEST, false));
            }
        }
        s.box(x - 21, garden, z - 3, x - 20, rim - 2, z + 3, Blocks.MUD_BRICKS);
        s.box(x - 21, rim - 1, z - 2, x - 20, rim - 1, z + 2, s.look.floor);
        GardenerArena.build(site, s, x, garden, z, BASIN, GARDEN, Site.box(x - 25, floor, z - 26, x + 26, rim + 30, z + 26), crown);
        site.labels.put("garden", new Vec3(x - 15.5, rim + 3, z + 0.5));
    }

    /** Where the flower's stem is at a height: straight up out of the pond, then over towards the garden's middle. */
    private double stem(double y) {
        double t = Math.max(0, Math.min(1, (y - rim) / (crown - rim)));
        return x + 0.5 + 17 - 5 * t * t * (3 - 2 * t);
    }

    /** The flower: leaves for steps, from the garden past the rim to its crown, where the wool is shut in a bud until the Gardener is free. */
    private void flower() {
        double cz = z + 0.5;
        for (int y = bottom; y < crown; y++) {
            double t = (y - bottom) / (double) (crown - bottom), thick = 1.5 + 1.3 * Math.pow(1 - t, 4) + 1.2 * Math.pow(t, 8);
            s.fill(Sdf.cylinder(stem(y), cz + Math.cos(t * 7) * 0.7 * (1 - t), thick, y, y), Mix.uniform(Blocks.MOSS_BLOCK, 3, Blocks.GREEN_TERRACOTTA, 2));
        }
        int cx = x + 12;
        Props.flowerCrown(s, cx, z, crown, 8, Blocks.PINK_CONCRETE, Blocks.CHERRY_PLANKS);
        // One petal has fallen: that is the way in, over the two highest leaves.
        for (int px = cx - 11; px <= cx + 11; px++) {
            for (int pz = z - 11; pz <= z + 11; pz++) {
                double r = Math.hypot(px - cx, pz - z), a = Math.toDegrees(Math.atan2(pz - z, px - cx)) + 360;
                if (r > 4.2 && Math.abs(a - 290) < 23) s.clear(px, crown - 2, pz, px, crown + 4, pz);
            }
        }
        int[] angles = {220, 285, 350, 55, 120, 185, 240, 275, 305};
        for (int i = 0; i < angles.length; i++) Props.leaf(s, stem(garden + 1 + i * 2), cz, angles[i], 1.2, 5.6, garden + 1 + i * 2);
        // With the Gardener free they light the way up.
        site.stage("leaves_lit", o -> {
            for (int i = 0; i < angles.length; i++) Props.leafRib(o, stem(garden + 1 + i * 2), cz, angles[i], 1.2, 5.6, garden + 1 + i * 2, Blocks.VERDANT_FROGLIGHT);
        });

        WoolStand.build(site, s, "greenhouse", cx, crown, z + 2, Direction.NORTH);
        BlockPos wool = site.wools.get("greenhouse");
        List<BlockPos> bud = new java.util.ArrayList<>();
        for (BlockPos at : BlockPos.betweenClosed(wool.offset(-1, -1, -1), wool.offset(1, 1, 1))) {
            if (!at.equals(wool) && s.v.isAir(at.getX(), at.getY(), at.getZ())) bud.add(at.immutable());
        }
        site.doors.put("bud", new Site.Door("bud", bud, Blocks.MAGENTA_CONCRETE.defaultBlockState(), true));
        for (BlockPos at : bud) s.set(at.getX(), at.getY(), at.getZ(), Blocks.MAGENTA_CONCRETE);
        site.supply("greenhouse", x - 22, rim, z - 3, Direction.EAST);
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
        site.camera("dome", x - 52, floor + 16, z + 36, x, rim + 4, z).camera("dome_in", x - 22, rim + 3, z + 1, x + 4, garden + 4, z).camera("dome_garden", x - 9, garden + 5, z + 12, x + 3, garden + 1, z - 3)
                .camera("dome_flower", x - 14, rim + 3, z + 15, x + 13, rim + 7, z).camera("dome_leaves", x + 6, crown - 5, z - 18, x + 13, crown - 4, z).camera("dome_wool", x + 12.5, crown + 2.2, z - 5, x + 12.5, crown + 1.5, z + 3)
                .camera("dome_down", x + 4, crown + 3, z - 10, x - 2, garden, z + 2).camera("dome_door", x - 56, floor + 6, z + 6, x - 20, rim + 6, z);
    }
}
