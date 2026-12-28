package com.killclaude.rooms.content.cache;

import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.CachePalette;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * What whoever drained The Cache left behind (docs/layers/cache/README.md §5c): the round gate you arrive through, pipes along the walls,
 * and the drill that is still in the rock. Iron, copper and brass, as a steam engineer of 1870 would have it.
 */
final class CacheIron {
    private CacheIron() {}

    static void build(Site site, Sculpt s) {
        gate(site, s);
        pipes(s);
        drill(site, s);
    }

    // ---- The gate ----------------------------------------------------------------------------------

    private static final int GATE_Z = 115;
    private static final double GATE = 7.2;

    /** A round hatch as high as a house at the top of the ramp, standing open: the chest is right in the middle of it. */
    private static void gate(Site site, Sculpt s) {
        double cy = Cache.ENTRY + 5;
        for (int z = GATE_Z - 1; z <= GATE_Z + 1; z++) for (int x = -10; x <= 10; x++) for (int y = Cache.SAND; y <= cy + 10; y++) {
            double r = Math.hypot(x, y + 0.5 - cy);
            if (r <= GATE || r > GATE + 2.3) continue;
            if (Math.abs(x) <= 4 && y <= Cache.ENTRY + 3) continue;
            boolean bolt = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(y + 0.5 - cy, x)) / 7.5), 6) == 0;
            s.set(x, y, z, r <= GATE + 1.1 ? BuildingBlocks.PANEL_BRASS.get() : bolt ? Blocks.WAXED_COPPER_BLOCK : BuildingBlocks.HULL_PLATE.get());
        }
        // Feet down to the sand on both sides of the ramp.
        for (int side = -1; side <= 1; side += 2) s.box(side * 7, Cache.SAND, GATE_Z - 1, side * 8, (int) cy - 3, GATE_Z + 1, BuildingBlocks.HULL_PLATE.get());
        // Its door, swung right back.
        int dx = 11;
        double cz = GATE_Z - 2 - GATE;
        for (int z = (int) (cz - GATE); z <= cz + GATE; z++) for (int y = (int) (cy - GATE); y <= cy + GATE; y++) {
            double r = Math.hypot(z + 0.5 - cz, y + 0.5 - cy);
            if (r > GATE) continue;
            if (r < 2.7) s.set(dx, y, z, BuildingBlocks.SEA_GLASS.get());
            else for (int x = dx; x <= dx + (r < 3.8 || r > GATE - 1.1 ? 1 : 0); x++) s.set(x, y, z, r < 3.8 || r > GATE - 1.1 ? BuildingBlocks.PANEL_BRASS.get() : BuildingBlocks.HULL_PLATE.get());
        }
        s.box(9, (int) cy - 2, GATE_Z - 2, dx, (int) cy - 1, GATE_Z - 1, Blocks.POLISHED_DEEPSLATE);
        s.box(9, (int) cy + 1, GATE_Z - 2, dx, (int) cy + 2, GATE_Z - 1, Blocks.POLISHED_DEEPSLATE);
        // It is too heavy to hang in the air.
        s.box(dx, Cache.SAND, (int) cz, dx, (int) (cy - GATE), (int) cz, Blocks.POLISHED_DEEPSLATE);
        site.camera("gate", 26, 58, 88, 2, 60, 114);
    }

    // ---- Lamps -------------------------------------------------------------------------------------

    /** A copper post with a globe. {@code y} is the ground. */
    static void lamp(Sculpt s, int x, int y, int z) {
        s.set(x, y, z, Blocks.WAXED_CUT_COPPER);
        s.box(x, y + 1, z, x, y + 3, z, Blocks.POLISHED_DEEPSLATE_WALL);
        s.set(x, y + 4, z, Blocks.OCHRE_FROGLIGHT);
        s.set(x, y + 5, z, Sculpt.slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
    }

    // ---- Pipes -------------------------------------------------------------------------------------

    private static Vec3 round(double degrees, double r, double y) {
        double a = Math.toRadians(degrees);
        return new Vec3(Math.cos(a) * r, y, Math.sin(a) * r);
    }

    /** Where a pipe can lie flat against the rock at this height. */
    private static double face(Sculpt s, double degrees, int y) {
        double r = Cache.CAVERN_RADIUS + 4;
        while (r > 118) {
            Vec3 p = round(degrees, r, y);
            if (s.v.isAir((int) Math.floor(p.x), y, (int) Math.floor(p.z))) break;
            r -= 0.5;
        }
        return r;
    }

    /** Mains round the back of the cavern, each with risers up into the roof. Clear of doors, stairs and the crow's nest, which they would lead to. */
    private static void pipes(Sculpt s) {
        main(s, 197, 246, 72, new double[] {200, 222, 244});
        main(s, 131, 145, 66, new double[] {133, 143});
        main(s, 40, 52, 66, new double[] {42, 50});
        main(s, 98, 108, 74, new double[] {99, 107});
    }

    private static void main(Sculpt s, double from, double to, int y, double[] risers) {
        double nearest = 200;
        for (double a = from; a <= to; a++) nearest = Math.min(nearest, face(s, a, y));
        double r = nearest - 1.4;
        int n = 0;
        for (double a = from; a <= to; a += 0.35, n++) {
            Vec3 p = round(a, r, y);
            boolean flange = n % 18 == 0;
            s.fillAir(Sdf.sphere(p.x, p.y, p.z, flange ? 2.5 : 1.75), flange ? Mix.of(BuildingBlocks.HULL_PLATE.get()) : CachePalette.COPPER);
            // A bracket back to the rock under each flange.
            if (flange) for (double out = r; out < r + 12; out += 0.5) {
                Vec3 b = round(a, out, y - 2);
                if (s.v.isAir((int) Math.floor(b.x), y - 2, (int) Math.floor(b.z))) s.set((int) Math.floor(b.x), y - 2, (int) Math.floor(b.z), Blocks.POLISHED_DEEPSLATE);
            }
        }
        for (double a : risers) {
            Vec3 p = round(a, r, y);
            int top = Cache.ceilingY((int) p.x, (int) p.z) + 1;
            for (int h = y; h <= Math.min(top, Cache.OPEN_ROOF_Y + 40); h++) s.fillAir(Sdf.cylinder(p.x, p.z, h % 14 == 0 ? 2.3 : 1.6, h, h), h % 14 == 0 ? Mix.of(BuildingBlocks.HULL_PLATE.get()) : CachePalette.COPPER);
            // A gauge as big as a cart wheel, that looks into the cavern.
            Vec3 g = round(a, r - 2, y + 4);
            s.fillAir(Sdf.sphere(g.x, g.y, g.z, 1.6), Mix.of(BuildingBlocks.PANEL_BRASS.get()));
            Vec3 dial = round(a, r - 3.4, y + 4);
            s.set((int) Math.floor(dial.x), y + 4, (int) Math.floor(dial.z), Blocks.OCHRE_FROGLIGHT);
        }
    }

    // ---- The drill ---------------------------------------------------------------------------------

    /** As thick as a house and still in the hole it made. It got through to the sea, and that was that. */
    private static void drill(Site site, Sculpt s) {
        double turn = 254;
        Vec3 back = round(turn, 141, 55), front = round(turn, 122, 52), tip = round(turn, 109, 49.5), way = tip.subtract(back).normalize();
        // Solid behind it, or its hole would lead out of the world.
        s.fillAir(Sdf.tube(12, round(turn, 156, 57), round(turn, 143, 55)), CachePalette.ROCK);
        s.carve(Sdf.tube(8.4, round(turn, 134, 54), front));
        double shaft = front.distanceTo(back), all = tip.distanceTo(back);
        s.fill(Sdf.of(new double[] {Math.min(back.x, tip.x) - 9, 38, Math.min(back.z, tip.z) - 9, Math.max(back.x, tip.x) + 9, 66, Math.max(back.z, tip.z) + 9}, (x, y, z) -> {
            Vec3 d = new Vec3(x, y, z).subtract(back);
            double along = d.dot(way), off = d.subtract(way.scale(along)).length();
            double r = along < shaft - 1 ? 5.4 : along < shaft + 1 ? 7.6 : 6.8 * (all - along) / (all - shaft) + 0.4;
            // The thread winds round the cone.
            Vec3 across = new Vec3(-way.z, 0, way.x).normalize(), up = across.cross(way);
            double angle = Math.atan2(d.dot(up), d.dot(across));
            if (along > shaft + 1 && Mth.frac(along / 5.5 + angle / Mth.TWO_PI) < 0.36) r += 1.7;
            return Math.max(off - r, Math.max(-along, along - all));
        }), (x, y, z, seed, depth) -> {
            Vec3 d = new Vec3(x + 0.5, y + 0.5, z + 0.5).subtract(back);
            double along = d.dot(way), off = d.subtract(way.scale(along)).length();
            if (along < shaft - 1) return (Math.floorMod((int) along, 5) == 0 ? Blocks.POLISHED_DEEPSLATE : BuildingBlocks.HULL_PLATE.get()).defaultBlockState();
            if (along < shaft + 1) return BuildingBlocks.PANEL_BRASS.get().defaultBlockState();
            return (off > 6.8 * (all - along) / (all - shaft) + 0.75 ? Blocks.WAXED_CUT_COPPER : BuildingBlocks.HULL_PLATE.get()).defaultBlockState();
        });
        // What it threw out.
        for (int i = 0; i < 9; i++) {
            Vec3 p = round(turn + (i - 8) * 2.4, 107 + s.roll(i, 0, 0, 77) * 9, 0);
            int x = (int) p.x, z = (int) p.z, g = s.top(x, z, 47, 40);
            if (g > 40) s.fillAir(Sdf.sphere(x, g + 0.6, z, 1.1 + s.roll(i, 1, 0, 78) * 1.5).rough(79, 2, 0.6), CachePalette.ROCK);
        }
        site.camera("drill", -46, 54, -84, -34, 52, -118);
    }
}
