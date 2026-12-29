package com.killclaude.rooms.content.sandbox;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Beach;
import com.killclaude.rooms.style.Canteen;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.zip.ZipLine;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The small places of The Sandbox (docs/layers/sandbox/PLACES.md §3): the lemonade stand, the shrines and the big chest. Each goes by its plot. */
final class Places {
    private Places() {}

    private static final Canteen.Look LEMONADE = new Canteen.Look(Blocks.STRIPPED_ACACIA_WOOD.defaultBlockState(), Sculpt.slab(Blocks.BIRCH_SLAB, true), Blocks.STRIPPED_ACACIA_LOG.defaultBlockState(),
            Blocks.ACACIA_FENCE.defaultBlockState(), Blocks.WHITE_WOOL, Blocks.YELLOW_WOOL, Blocks.BIRCH_PLANKS);

    static void build(Site site, Sculpt s) {
        lemonade(site, s);
        combat(site, s);
        mountain(site, s);
        reroll(site, s);
        bigChest(site, s);
        shrineLine(site, s);
    }

    /**
     * A zipline from the rim beside the mountain shrine down into the canyon, to the door in its west wall (james, playtest of
     * 2026-12-28). It starts south of the little mountains and passes them, over the ledge half way down.
     */
    private static void shrineLine(Site site, Sculpt s) {
        BlockPos from = new BlockPos(-39, s.top(-39, 30, 90, 40) + 1, 30), to = new BlockPos(-96, s.top(-96, 31, 60, 20) + 1, 31);
        ZipLine.build(site, s, from, to, Blocks.STRIPPED_ACACIA_WOOD);
        site.route(from.getX() + 1, from.getY(), from.getZ(), to.getX() + 1, to.getY(), to.getZ());
        site.camera("shrine_line", -30, from.getY() + 5, 38, -60, 52, 30).camera("shrine_line_end", -86, 34, 40, -90, 34, 30);
    }

    /** A round of paving in the ground. */
    private static void paving(Sculpt s, Spot p, double r) {
        double cx = p.plot().x() + 0.5, cz = p.plot().z() + 0.5;
        s.fill(Sdf.cylinder(cx, cz, r, p.plot().y(), p.plot().y()), (x, y, z, seed, depth) -> Math.hypot(x + 0.5 - cx, z + 0.5 - cz) > r - 1.1 ? Blocks.CUT_RED_SANDSTONE.defaultBlockState() : Beach.PATH.at(x, y, z, seed, depth));
    }

    // ---- Food --------------------------------------------------------------------------------------

    /** The stand, and behind it a glass so big that you know from the way in what they sell. */
    private static void lemonade(Site site, Sculpt s) {
        Spot p = Spot.of("canteen");
        int f = p.feet();
        Canteen.build(site, s, p.plot().x(), f, p.plot().z(), p.faces(), LEMONADE);
        Vec3 at = p.mid(-6, 0, 0);
        int gx = (int) Math.floor(at.x), gz = (int) Math.floor(at.z);
        for (int x = gx - 4; x <= gx + 4; x++) for (int z = gz - 4; z <= gz + 4; z++) if (Math.hypot(x - gx, z - gz) < 3.6) {
            for (int y = f; y <= f + 14; y++) s.set(x, y, z, Sculpt.AIR);
            for (int y = f - 1; y > f - 8 && s.v.isAir(x, y, z); y--) s.set(x, y, z, Beach.SOIL);
            s.set(x, f - 1, z, Beach.PATH_EDGE);
        }
        Sdf glass = Sdf.cone(at.x, at.z, 2.5, 3.5, f, f + 11);
        s.fill(glass, Mix.of(Blocks.GLASS));
        s.fill(Sdf.cone(at.x, at.z, 1.7, 2.4, f + 1, f + 8), Mix.of(Blocks.YELLOW_STAINED_GLASS));
        s.carve(Sdf.cone(at.x, at.z, 2.5, 2.6, f + 9, f + 11));
        for (int[] ice : new int[][] {{-1, 8, 0}, {1, 9, 1}, {0, 9, -1}}) s.set(gx + ice[0], f + ice[1], gz + ice[2], Blocks.WHITE_STAINED_GLASS);
        // A straw with a bend, and half a lemon on the rim.
        Vec3 foot = new Vec3(at.x, f + 2, at.z), knee = at.add(p.faces().getStepX() * 1.5, 14, p.faces().getStepZ() * 1.5), tip = knee.add(p.faces().getStepX() * 3.5, 1.2, p.faces().getStepZ() * 3.5);
        s.fill(Sdf.tube(0.6, foot, knee, tip), (x, y, z, seed, depth) -> (Math.floorMod(y + x + z, 4) < 2 ? Blocks.WHITE_CONCRETE : Blocks.ORANGE_TERRACOTTA).defaultBlockState());
        Vec3 lemon = p.mid(-6, 11, 4);
        int lx = (int) Math.floor(lemon.x), lz = (int) Math.floor(lemon.z);
        for (int right = -4; right <= 4; right++) for (int up = -4; up <= 4; up++) {
            double d = Math.hypot(right, up);
            if (d > 4.4) continue;
            int x = lx + p.side().getStepX() * right, z = lz + p.side().getStepZ() * right, y = f + 11 + up;
            s.set(x, y, z, d > 3.5 ? Blocks.YELLOW_CONCRETE : d > 2.9 || Math.abs(right) == Math.abs(up) || right == 0 && Math.abs(up) > 1 ? Blocks.WHITE_CONCRETE : Blocks.YELLOW_WOOL);
        }
        Vec3 eye = p.mid(15, 5, 6);
        site.camera("stand", eye.x, eye.y, eye.z, at.x + 4, f + 4, at.z);
    }

    // ---- Shrines ------------------------------------------------------------------------------------

    /** A ring drawn in the sand, with small castles for spectators. */
    private static void combat(Site site, Sculpt s) {
        Spot p = Spot.of("combat_shrine");
        int g = p.plot().y(), f = p.feet(), px = p.plot().x(), pz = p.plot().z();
        double cx = px + 0.5, cz = pz + 0.5;
        s.fill(Sdf.cylinder(cx, cz, 10.6, g, g).cut(Sdf.cylinder(cx, cz, 9.6, g, g)), Mix.of(Blocks.SMOOTH_RED_SANDSTONE));
        paving(s, p, 3.4);
        for (int i = 0; i < 9; i++) {
            double a = (i + 0.5) * Math.PI * 2 / 9;
            // Open towards the road.
            if (Math.cos(a) * p.faces().getStepX() + Math.sin(a) * p.faces().getStepZ() > 0.8) continue;
            int x = px + (int) Math.round(Math.cos(a) * 13), z = pz + (int) Math.round(Math.sin(a) * 13);
            if (!Finds.near(x, z)) smallCastle(s, x, z, 3 + i % 2);
        }
        List<Site.Spawn> spawns = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + 0.3;
            int x = px + (int) Math.round(Math.cos(a) * 8), z = pz + (int) Math.round(Math.sin(a) * 8);
            spawns.add(i % 4 == 3 ? Site.air(x, g + 6, z) : Site.ground(x, f, z));
        }
        site.combatShrine("combat", px, f, pz, p.faces(), spawns);
        Vec3 eye = p.mid(17, 5, 5);
        site.camera("combat", eye.x, eye.y, eye.z, px, f, pz);
    }

    /** One small bucketful, on whatever ground there is, with a stick for a flagpole. */
    static void smallCastle(Sculpt s, int x, int z, int high) {
        int y = s.top(x, z, 90, 40);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            double d = Math.hypot(dx, dz);
            if (d > 2.4) continue;
            int top = d < 1.6 ? high : 1;
            for (int h = y + top; h >= y - 4; h--) if (h > y || s.v.isAir(x + dx, h, z + dz)) s.set(x + dx, h, z + dz, Blocks.SMOOTH_SANDSTONE);
            if (Math.abs(dx) == 1 && Math.abs(dz) == 1) s.set(x + dx, y + high + 1, z + dz, Beach.CROWN);
        }
        s.set(x, y + high + 1, z, Blocks.ACACIA_FENCE);
        s.set(x, y + high + 2, z, Blocks.ACACIA_FENCE);
    }

    /** What else: a mountain, as somebody made it with both hands. */
    private static void mountain(Site site, Sculpt s) {
        Spot p = Spot.of("mountain_shrine");
        int f = p.feet();
        paving(s, p, 3.4);
        double[][] peaks = {{-8, -1, 5, 9}, {-7.5, 4, 3.6, 5}, {-7, -5, 3.2, 4}};
        for (double[] k : peaks) {
            Vec3 at = p.mid(k[0], 0, k[1]);
            s.fill(Sdf.lathe(at.x, at.z, k[2] + 1, f - 3, f + k[3], h -> Math.max(0.6, k[2] * (1 - Math.max(0, h - f) / (k[3] + 1.0)))),
                    (x, y, z, seed, depth) -> (y > f + k[3] * 0.72 ? Blocks.WHITE_CONCRETE : y > f + k[3] * 0.4 ? Blocks.SMOOTH_SANDSTONE : Blocks.SMOOTH_RED_SANDSTONE).defaultBlockState());
        }
        Vec3 top = p.mid(-8, 9, -1);
        int x = (int) Math.floor(top.x), z = (int) Math.floor(top.z);
        s.box(x, f + 9, z, x, f + 12, z, Blocks.ACACIA_FENCE);
        for (int k = 1; k <= 2; k++) s.set(x + p.side().getStepX() * k, f + 12, z + p.side().getStepZ() * k, Blocks.ORANGE_TERRACOTTA);
        site.mountainShrine("mountain", p.plot().x(), f, p.plot().z(), p.faces());
        Vec3 eye = p.mid(9, 3, 4);
        site.camera("mountain", eye.x, eye.y, eye.z, p.plot().x(), f + 2, p.plot().z());
    }

    /** The weapon shrine, in the shade of a beach umbrella. */
    private static void reroll(Site site, Sculpt s) {
        Spot p = Spot.of("reroll_shrine");
        int f = p.feet(), px = p.plot().x(), pz = p.plot().z();
        double cx = px + 0.5, cz = pz + 0.5;
        paving(s, p, 4.4);
        s.fill(Sdf.lathe(cx, cz, 6.5, f + 7, f + 10, h -> 5.8 - (h - f - 7) * 1.7), (x, y, z, seed, depth) -> {
            int wedge = (int) Math.floor((Math.atan2(z + 0.5 - cz, x + 0.5 - cx) / (Math.PI * 2) + 1) * 12);
            return (Math.floorMod(wedge, 2) == 0 ? Blocks.WHITE_WOOL : Blocks.ORANGE_TERRACOTTA).defaultBlockState();
        });
        s.carve(Sdf.lathe(cx, cz, 6, f + 7, f + 8, h -> 4.7 - (h - f - 7) * 1.7));
        s.fill(Sdf.capsule(p.mid(-3, 0, 0), p.mid(0, 11, 0), 0.5), Mix.of(Blocks.STRIPPED_BIRCH_WOOD));
        Halls.weaponShrine(site, s, px, f, pz, p.faces(), Blocks.CHISELED_SANDSTONE);
        BlockPos note = p.at(0, 0, 4);
        s.sign(note.getX(), note.getY(), note.getZ(), p.faces(), "killclaude.sign.shrine", 3);
        // Somebody's towel.
        p.each(-1, 0, -5, 2, 0, -4, (x, y, z, out, up, right) -> s.set(x, y, z, Math.floorMod(out, 2) == 0 ? Blocks.WHITE_CARPET : Blocks.YELLOW_CARPET));
        Vec3 eye = p.mid(11, 6, -5);
        site.camera("reroll", eye.x, eye.y, eye.z, px, f + 4, pz);
    }

    // ---- The big chest -------------------------------------------------------------------------------

    /** Free, once the first wool is in. X marks the spot. */
    private static void bigChest(Site site, Sculpt s) {
        Spot p = Spot.of("big_chest");
        int g = p.plot().y(), f = g + 1, px = p.plot().x(), pz = p.plot().z();
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
            if (Math.abs(Math.abs(dx) - Math.abs(dz)) > 1 || Math.hypot(dx, dz) > 5) continue;
            s.set(px + dx, g, pz + dz, Blocks.SMOOTH_RED_SANDSTONE);
        }
        s.box(px - 1, f, pz - 1, px + 1, f, pz + 1, Blocks.CHISELED_SANDSTONE);
        s.set(px, f + 1, pz, Sculpt.facing(Blocks.ENDER_CHEST, p.faces()));
        site.bigChest = new BlockPos(px, f + 1, pz);
        Vec3 eye = p.mid(9, 6, 4);
        site.camera("big_chest", eye.x, eye.y, eye.z, px, f, pz);
    }
}
