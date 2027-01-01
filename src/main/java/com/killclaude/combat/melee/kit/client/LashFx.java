package com.killclaude.combat.melee.kit.client;

import static com.killclaude.combat.melee.kit.client.Voxels.X;
import static com.killclaude.combat.melee.kit.client.Voxels.Y;
import static com.killclaude.combat.melee.kit.client.Voxels.snap;

import com.killclaude.combat.melee.kit.Fx;
import com.killclaude.combat.melee.kit.MeleeFxPayload;
import com.killclaude.combat.melee.kit.Palette;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A whip of square pieces: it unrolls from the hand with its tip lagging behind, cracks at the end of the stroke and hangs a moment. */
final class LashFx {
    private LashFx() {}

    private static final int PIECES = 30;
    /** In ticks: how long a point takes over the stroke, and how much later than the hand the tip starts. */
    private static final double SWEEP = 2.6, LAG = 1.8;

    private record Stroke(Vec3 middle, Vec3 ahead, Vec3 right, Vec3 hand, double reach, double arc, Fx.Stroke stroke) {
        /** The point {@code s} of the way from the hand to the tip, {@code t} ticks in. */
        Vec3 at(double s, double t) {
            double u = Mth.clamp((t - s * LAG) / SWEEP, 0, 1), eased = u * u * (3 - 2 * u);
            double grown = Math.min(1, 0.35 + t / 3.0);
            double r = s * reach * grown;
            Vec3 point;
            if (stroke == Fx.Stroke.OVERHEAD) {
                double angle = Math.toRadians(125 - 137 * eased);
                point = middle.add(ahead.scale(Math.cos(angle) * r)).add(0, Math.sin(angle) * r, 0).add(right.scale(0.35 * (1 - s * 0.6)));
            } else if (stroke == Fx.Stroke.STRAIGHT) {
                // A wave that runs out along it and is gone when it is stretched.
                double wave = Math.sin(s * 9 - t * 3.2) * 0.45 * (1 - eased) * s;
                point = middle.add(ahead.scale(s * reach * Math.min(1, t / 3.0))).add(0, wave, 0);
            } else {
                int side = stroke == Fx.Stroke.FROM_RIGHT ? 1 : -1;
                double angle = Math.toRadians(side * (arc * eased - arc / 2));
                Vec3 way = ahead.yRot((float) angle);
                point = middle.add(way.scale(r)).add(0, -0.1 * s + Math.sin(s * Math.PI) * (0.6 - 0.3 * eased) - 0.1 * (1 - eased), 0);
            }
            return hand.lerp(point, Math.min(1, s * 2.6));
        }
    }

    static void draw(Voxels v, MeleeFxPayload p, Vec3 middle, float t, float alpha) {
        int variant = p.variant();
        Fx.Lash lash = Fx.Lash.values()[variant & 3];
        Fx.Stroke stroke = Fx.Stroke.values()[variant >> 2 & 3];
        boolean big = (variant & 16) != 0;
        Vec3 toward = p.b().normalize();
        Vec3 flat = new Vec3(toward.x, 0, toward.z);
        Vec3 level = flat.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 right = new Vec3(-level.z, 0, level.x);
        Vec3 hand = middle.add(right.scale(0.42)).add(level.scale(0.45)).add(0, -0.12, 0);
        Stroke s = new Stroke(middle, toward, right, hand, p.size(), variant >> 5, stroke);
        Palette c = p.palette();

        Vec3 last = hand;
        for (int i = 1; i <= PIECES; i++) {
            double f = i / (double) PIECES;
            Vec3 next = s.at(f, t);
            piece(v, lash, c, last, next, i, f, big, alpha);
            last = next;
        }
        head(v, lash, c, last, last.subtract(s.at(1 - 1.5 / PIECES, t)), big, alpha);

        // Where the tip has just been: squares, the newest largest and lightest.
        if (stroke != Fx.Stroke.STRAIGHT && t < 7) {
            for (int k = 1; k <= 14; k++) {
                double before = t - k * 0.2;
                if (before < LAG * 0.6) break;
                Vec3 was = s.at(1, before);
                double half = snap((big ? 0.19 : 0.13) * (1 - k / 17.0));
                if (half < 0.03) continue;
                v.cube(was, half, k < 4 ? c.core : k < 9 ? c.body : c.edge, alpha * (1 - k / 18f));
                Vec3 inner = s.at(0.93, before);
                if (k % 2 == 0) v.cube(inner, half * 0.6, k < 6 ? c.body : c.edge, alpha * (1 - k / 18f));
            }
        }
        // The crack.
        double when = stroke == Fx.Stroke.STRAIGHT ? 3 : LAG + SWEEP - 0.6;
        if (t >= when && t < when + 3.5) crack(v, c, s.at(1, when + 0.8), (t - when) / 3.5, big ? 1.5 : 1, alpha);
    }

    /** One piece of the whip from {@code a} to {@code b}. */
    private static void piece(Voxels v, Fx.Lash lash, Palette c, Vec3 a, Vec3 b, int i, double f, boolean big, float alpha) {
        Vec3 way = b.subtract(a);
        double length = way.length();
        if (length < 1e-4) return;
        Vec3 dir = way.scale(1 / length);
        Vec3 x = dir.cross(Math.abs(dir.y) > 0.9 ? X : Y).normalize(), y = x.cross(dir).normalize();
        Vec3 at = a.add(b).scale(0.5);
        double half = length / 2 + 0.012;
        switch (lash) {
            case CABLE -> {
                double thick = (f < 0.55 ? 0.085 : 0.068) * (big ? 1.3 : 1);
                v.box(at, x.scale(thick), y.scale(thick), dir.scale(half), i % 4 < 2 ? c.body : c.edge, alpha);
                v.box(at.add(y.scale(thick)), x.scale(thick * 0.45), y.scale(thick * 0.3), dir.scale(half), c.core, alpha);
            }
            case CORD -> {
                // Two strands wound round each other.
                double thick = 0.048 * (big ? 1.3 : 1);
                for (int k = -1; k <= 1; k += 2) {
                    Vec3 off = x.scale(Math.cos(i * 0.9) * thick * 1.3 * k).add(y.scale(Math.sin(i * 0.9) * thick * 1.3 * k));
                    v.box(at.add(off), x.scale(thick), y.scale(thick), dir.scale(half), k < 0 ? c.body : c.edge, alpha);
                }
                if (i % 6 == 0) v.cube(at, 0.085, c.core, alpha);
            }
            case LANTERN -> {
                boolean flat = i % 2 == 0;
                Vec3 wide = flat ? x : y, thin = flat ? y : x;
                v.box(at, wide.scale(0.12), thin.scale(0.035), dir.scale(half * 0.95), flat ? c.body : c.edge, alpha);
                if (i % 5 == 0) v.cube(at.add(wide.scale(0.13)), 0.04, c.core, alpha);
            }
            case DAISY -> {
                // None right in front of one's own eyes, where its pieces were great faded squares.
                if (v.ownEyes && at.distanceTo(v.eye) < 2.4) return;
                boolean flat = i % 2 == 0;
                Vec3 wide = flat ? x : y, thin = flat ? y : x;
                double k = big ? 1.3 : 1;
                v.box(at, wide.scale(0.11 * k), thin.scale(0.04 * k), dir.scale(half * 0.95), flat ? c.edge : 0x1F5E2A, alpha);
                // A daisy head every few links, turned to whoever looks: four petals, four between them and a yellow middle.
                if (i % 6 == 3) {
                    for (int p = 0; p < 8; p++) {
                        double turn = p * Math.PI / 4;
                        Vec3 out = v.left.scale(Math.cos(turn)).add(v.up.scale(Math.sin(turn)));
                        v.cube(at.add(out.scale((p % 2 == 0 ? 0.19 : 0.15) * k)), (p % 2 == 0 ? 0.07 : 0.055) * k, c.core, alpha);
                    }
                    Vec3 near = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(at).normalize();
                    v.cube(at.add(near.scale(0.07 * k)), 0.085 * k, c.body, alpha);
                }
            }
        }
    }

    private static void head(Voxels v, Fx.Lash lash, Palette c, Vec3 at, Vec3 going, boolean big, float alpha) {
        Vec3 dir = going.lengthSqr() < 1e-8 ? new Vec3(0, 0, 1) : going.normalize();
        Vec3 x = dir.cross(Math.abs(dir.y) > 0.9 ? X : Y).normalize(), y = x.cross(dir).normalize();
        double k = (big ? 1.4 : 1) * (lash == Fx.Lash.CABLE ? 1.3 : 1);
        switch (lash) {
            case CABLE -> {
                // A network plug: a clear block with its gold pins and a catch.
                v.box(at, x.scale(0.11 * k), y.scale(0.07 * k), dir.scale(0.16 * k), c.core, alpha);
                v.box(at.add(dir.scale(-0.17 * k)), x.scale(0.085 * k), y.scale(0.085 * k), dir.scale(0.06 * k), c.edge, alpha);
                for (int i = -1; i <= 1; i++) v.box(at.add(x.scale(i * 0.065 * k)).add(y.scale(0.075 * k)).add(dir.scale(0.07 * k)), x.scale(0.018), y.scale(0.014), dir.scale(0.08 * k), 0xF2C94C, alpha);
            }
            case CORD -> {
                // A hook with two barbs.
                v.box(at.add(dir.scale(0.1 * k)), x.scale(0.05 * k), y.scale(0.05 * k), dir.scale(0.2 * k), c.core, alpha);
                for (int side = -1; side <= 1; side += 2) {
                    Vec3 barb = x.scale(side * 0.15 * k);
                    v.box(at.add(dir.scale(0.16 * k)).add(barb.scale(0.6)), barb.normalize().scale(0.09 * k), y.scale(0.04), dir.scale(0.045), c.body, alpha);
                    v.box(at.add(dir.scale(0.06 * k)).add(barb), x.scale(0.04), y.scale(0.04), dir.scale(0.09 * k), c.edge, alpha);
                }
            }
            case LANTERN -> {
                double h = 0.26 * k;
                // A cage of dark corners round a light, with an eye that looks at whoever looks at it.
                for (int cx = -1; cx <= 1; cx += 2) for (int cz = -1; cz <= 1; cz += 2) {
                    v.box(at.add(cx * h, 0, cz * h), X.scale(0.04), Y.scale(h), new Vec3(0, 0, 0.04), c.edge, alpha);
                }
                for (int cy = -1; cy <= 1; cy += 2) v.box(at.add(0, cy * h, 0), X.scale(h + 0.05), Y.scale(0.055), new Vec3(0, 0, h + 0.05), c.edge, alpha);
                v.box(at.add(0, h + 0.1, 0), X.scale(h * 0.5), Y.scale(0.055), new Vec3(0, 0, h * 0.5), c.body, alpha);
                v.cube(at, h * 0.78, c.core, alpha);
                Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
                Vec3 look = camera.subtract(at).normalize();
                v.cube(at.add(look.scale(h * 0.92)), h * 0.42, c.body, alpha);
                v.cube(at.add(look.scale(h * 1.3)), h * 0.2, 0x0B0E15, alpha);
                for (int i = 0; i < 4; i++) v.cube(at.add((i % 2 == 0 ? 1 : -1) * h * 1.5, (i < 2 ? 1 : -1) * h * 1.2, 0), 0.04, c.body, alpha * 0.8f);
            }
            case DAISY -> {
                // The blade: a broad stepped point of white with a green spine.
                for (int s = 0; s < 5; s++) {
                    double wide = (0.2 - s * 0.04) * k;
                    v.box(at.add(dir.scale(s * 0.13 * k)), x.scale(wide), y.scale(0.04 * k), dir.scale(0.07 * k), s < 4 ? c.core : c.body, alpha);
                }
                v.box(at.add(dir.scale(0.2 * k)), x.scale(0.035 * k), y.scale(0.055 * k), dir.scale(0.27 * k), c.edge, alpha);
                v.box(at.add(dir.scale(-0.08 * k)), x.scale(0.24 * k), y.scale(0.06 * k), dir.scale(0.05 * k), c.body, alpha);
            }
        }
    }

    /** A star of squares that opens where the tip snaps, and is gone. */
    private static void crack(Voxels v, Palette c, Vec3 at, double part, double k, float alpha) {
        double open = (0.16 + part * 0.5) * k;
        float fade = alpha * (part > 0.6 ? (float) ((1 - part) / 0.4) : 1);
        v.cube(at, 0.13 * k * (1 - part), c.core, fade);
        Vec3 x = v.left, y = v.up;
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            Vec3 out = x.scale(Math.cos(a)).add(y.scale(Math.sin(a)));
            boolean main = i % 2 == 0;
            v.cube(at.add(out.scale(open * (main ? 1 : 0.62))), (main ? 0.085 : 0.06) * k, main ? c.core : c.body, fade);
            if (main) v.cube(at.add(out.scale(open * 1.75)), 0.05 * k, c.edge, fade);
        }
    }
}
