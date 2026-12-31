package com.killclaude.combat.melee.kit.client;

import static com.killclaude.combat.melee.kit.client.Voxels.X;
import static com.killclaude.combat.melee.kit.client.Voxels.Y;
import static com.killclaude.combat.melee.kit.client.Voxels.Z;
import static com.killclaude.combat.melee.kit.client.Voxels.snap;

import com.killclaude.combat.melee.kit.MeleeFxPayload;
import com.killclaude.combat.melee.kit.Palette;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** The living wood of {@code Fx.tree}, {@code Fx.root} and {@code Fx.leaves}: square blocks in a few flat browns and greens. */
final class TreeFx {
    private TreeFx() {}

    private static final int BARK_DARK = 0x3A2412, BARK = 0x5E3D20, BARK_LIGHT = 0x8A6034, HEART = 0xB98C52;

    private static double ease(double f) {
        f = Mth.clamp(f, 0, 1);
        return 1 - (1 - f) * (1 - f);
    }

    static void tree(Voxels v, MeleeFxPayload p, float t) {
        Palette c = p.palette();
        int total = p.variant() >> 12;
        double age = (p.variant() & 4095) + t;
        Vec3 foot = p.a();
        double height = p.size(), spread = p.b().x;
        RandomSource random = RandomSource.create(Double.doubleToLongBits(foot.x * 17 + foot.z));
        double up = ease(age / 15.0);
        // At the end the leaves shrink away and the trunk sinks back into the floor.
        double left = Mth.clamp((total - age) / 16.0, 0, 1);
        double sunk = (1 - left) * (1 - left) * height;
        // It never stands between the eye and what one looks at: ghostly when close, or when looked straight at.
        Vec3 to = new Vec3(foot.x - v.eye.x, 0, foot.z - v.eye.z);
        double far = to.length();
        double facing = far < 0.1 ? 1 : to.normalize().dot(new Vec3(v.look.x, 0, v.look.z).normalize());
        float wood = (float) Math.min(Mth.clamp((far - 3) / 9, 0.3, 1), facing > 0.985 ? 0.5 : facing > 0.965 ? 0.75 : 1);

        double trunk = height * 0.64 * up;
        // Roots that flare out at the foot, in steps.
        for (int i = 0; i < 7; i++) {
            double a = Math.PI * 2 * i / 7 + random.nextDouble() * 0.5, long_ = 3.4 + random.nextDouble() * 2;
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
            for (int s = 0; s < 5; s++) {
                double f = s / 5.0;
                if (f > age / 14.0) break;
                double half = snap(0.62 * (1 - f * 0.7)), tall = snap(1.5 * (1 - f) * (1 - f) + 0.25);
                Vec3 at = foot.add(out.scale(1.5 + long_ * f)).add(0, tall / 2 - Math.min(sunk, tall), 0);
                v.cube(at.add(0, -tall / 2 + half, 0), half, s % 2 == 0 ? BARK_DARK : BARK, wood);
                if (tall > half * 2) v.box(at, X.scale(half * 0.7), Y.scale(tall / 2), Z.scale(half * 0.7), BARK, wood);
            }
        }
        // The trunk: stacked blocks, each turned a little further than the last, with ridges of bark on them.
        int n = (int) Math.ceil(trunk);
        double[] sway = new double[20];
        for (int i = 0; i < sway.length; i++) sway[i] = random.nextDouble() * 0.36 - 0.18;
        for (int i = 0; i < n; i++) {
            double f = i / (height * 0.64);
            double y = i + 0.5 - sunk;
            if (y < -0.4) continue;
            double half = snap(2.0 - 1.0 * Math.min(1, f));
            double turn = i * 0.16;
            Vec3 x = new Vec3(Math.cos(turn), 0, Math.sin(turn)), z = new Vec3(-x.z, 0, x.x);
            Vec3 at = foot.add(sway[i % 20], y, sway[(i + 7) % 20]);
            v.box(at, x.scale(half), Y.scale(0.52), z.scale(half), i % 3 == 0 ? BARK_DARK : BARK, wood);
            for (int side = 0; side < 4; side++) {
                Vec3 out = side % 2 == 0 ? x.scale(side == 0 ? 1 : -1) : z.scale(side == 1 ? 1 : -1);
                Vec3 along = side % 2 == 0 ? z : x;
                double off = ((i * 7 + side * 3) % 5 - 2) * half * 0.3;
                v.box(at.add(out.scale(half + 0.05)).add(along.scale(off)), along.scale(0.13), Y.scale(0.5), out.scale(0.09), (i + side) % 4 == 0 ? HEART : BARK_LIGHT, wood);
            }
            // A knot that glows, here and there: the sap in it.
            if (i % 4 == 2) v.cube(at.add(x.scale(i % 8 == 2 ? half + 0.1 : -half - 0.1)), 0.22, c.body, wood);
        }
        // Boughs, in stair steps, and at the end of each a cluster of leaves.
        int boughs = 7;
        double[][] ends = new double[boughs + 1][];
        for (int i = 0; i < boughs; i++) {
            double a = Math.PI * 2 * i / boughs + random.nextDouble() * 0.4;
            double from = height * (0.40 + 0.2 * random.nextDouble()), reach = spread * (0.62 + 0.38 * random.nextDouble());
            double rise = height * (0.20 + 0.18 * random.nextDouble());
            double grown = ease((age - 7 - i * 0.6) / 13.0);
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
            int steps = 11;
            for (int s = 1; s <= steps * grown; s++) {
                double f = s / (double) steps;
                Vec3 at = foot.add(out.scale(reach * f)).add(0, snap(from + rise * Math.sin(f * Math.PI / 2)) - sunk, 0);
                double half = snap(0.8 - 0.5 * f);
                v.cube(at, half, s % 2 == 0 ? BARK : BARK_DARK, wood);
                v.cube(at.add(0, half, 0).subtract(out.scale(half * 0.5)), half * 0.55, BARK_LIGHT, wood);
                // A vine with a commit of light on it, hanging.
                if (s % 5 == 3 && grown >= 1) {
                    double long_ = 1.2 + (i + s) % 3 * 0.7, bob = Math.sin(age * 0.12 + i * 2 + s) * 0.12;
                    for (double d = 0.3; d < long_; d += 0.3) v.cube(at.add(0, -d, 0), 0.07, 0x2A6B2C, wood * (float) left);
                    v.cube(at.add(0, -long_ - 0.2 + bob, 0), 0.24, c.body, wood * (float) left);
                    v.cube(at.add(0, -long_ - 0.2 + bob, 0), 0.13, c.core, (float) left);
                }
            }
            ends[i] = new double[] {out.x * reach, from + rise, out.z * reach, 1.0 + 0.45 * random.nextDouble()};
        }
        ends[boughs] = new double[] {0, height * 0.86, 0, 2.0};
        float leaf = wood >= 1 ? 1 : wood + 0.1f;
        for (int i = 0; i < ends.length; i++) {
            double grown = ease((age - 13 - i) / 13.0) * left;
            if (grown <= 0.02) continue;
            double[] e = ends[i];
            cluster(v, foot.add(e[0], e[1] - sunk * 0.5, e[2]), e[3] * 1.15 * grown, RandomSource.create(i * 91L + 5), c, leaf, age);
            // And halfway along, a smaller one, so that the crown is closed.
            if (i < boughs) cluster(v, foot.add(e[0] * 0.55, e[1] + 0.8 - sunk * 0.5, e[2] * 0.55), e[3] * 0.85 * grown, RandomSource.create(i * 37L + 11), c, leaf, age);
        }
    }

    /** A clump of leaf blocks: dark underneath, light on top, sprigs standing out. */
    private static void cluster(Voxels v, Vec3 at, double k, RandomSource random, Palette c, float alpha, double age) {
        double sway = Math.sin(age * 0.07 + random.nextDouble() * 6) * 0.08;
        at = at.add(sway, 0, -sway);
        v.box(at, X.scale(snap(1.7 * k)), Y.scale(snap(0.8 * k)), Z.scale(snap(1.7 * k)), c.edge, alpha);
        v.box(at.add(0, 0.8 * k, 0), X.scale(snap(1.15 * k)), Y.scale(snap(0.45 * k)), Z.scale(snap(1.15 * k)), 0x4E9A3A, alpha);
        for (int i = 0; i < 16; i++) {
            double a = random.nextDouble() * Math.PI * 2, h = random.nextDouble() * 2 - 0.8;
            double r = (h > 0.6 ? 1.0 : 1.75) * k;
            Vec3 o = new Vec3(Math.cos(a) * r, h * k, Math.sin(a) * r);
            int colour = h > 0.7 ? c.body : h > 0 ? 0x4E9A3A : c.edge;
            double half = snap((0.34 + 0.3 * random.nextDouble()) * k);
            v.cube(at.add(o), half, colour, alpha);
            if (i % 4 == 0) v.cube(at.add(o).add(0, half + 0.1, 0), half * 0.45, h > 0 ? 0xC8F07A : c.body, alpha);
        }
    }

    static void root(Voxels v, MeleeFxPayload p, float t, float alpha) {
        Palette c = p.palette();
        Vec3 way = p.b().subtract(p.a());
        double length = way.horizontalDistance();
        int grow = Math.max(1, p.variant());
        RandomSource random = RandomSource.create(Double.doubleToLongBits(p.b().x * 13 + p.b().z));
        double sink = Mth.clamp((p.ticks() - t) / 6.0, 0, 1);
        if (length > 0.8) {
            Vec3 dir = new Vec3(way.x, 0, way.z).scale(1 / length), side = new Vec3(-dir.z, 0, dir.x);
            double head = length * Math.min(1, t / grow);
            double bend = random.nextDouble() * 6;
            for (double d = 0.4; d < head; d += 0.34) {
                double f = d / length;
                Vec3 at = p.a().lerp(p.b(), f).add(side.scale(Math.sin(f * 9 + bend) * 0.45 * Math.sin(f * Math.PI)));
                // Thick at its root, thin at its tip, and thin wherever it is close to the eye.
                double half = snap(Math.min(0.34 - 0.2 * f, 0.04 + at.distanceTo(v.eye) * 0.035));
                // It dives into the floor and breaks out again.
                double hump = Math.abs(Math.sin(d * 1.7 + bend)) * 0.3 - (1 - sink) * 0.6;
                v.cube(at.add(0, hump + half * 0.3, 0), half, (int) (d * 3) % 2 == 0 ? BARK_DARK : BARK, 1);
                v.cube(at.add(0, hump + half * 1.3, 0), half * 0.45, BARK_LIGHT, 1);
                if ((int) (d / 0.34) % 6 == 4) v.cube(at.add(side.scale(half + 0.12)).add(0, hump + half + 0.1, 0), 0.11, c.body, 1);
            }
        }
        double born = t - grow;
        if (born < 0) return;
        double rise = Math.min(1, born / 2.0) * sink, tall = p.size();
        // Sharpened wood: one in the middle and three round it that lean in.
        for (int i = 0; i < 4; i++) {
            double a = Math.PI * 2 * i / 3 + random.nextDouble();
            Vec3 out = i == 3 ? Vec3.ZERO : new Vec3(Math.cos(a), 0, Math.sin(a));
            double h = tall * (i == 3 ? 1.15 : 0.6 + 0.2 * random.nextDouble()) * rise;
            Vec3 base = p.b().add(out.scale(0.75));
            for (int s = 0; s < 5; s++) {
                double seg = h / 5, half = snap((i == 3 ? 0.27 : 0.21) * (1 - s * 0.19));
                Vec3 at = base.subtract(out.scale(0.09 * s)).add(0, seg * (s + 0.5), 0);
                v.box(at, X.scale(half), Y.scale(seg / 2 + 0.01), Z.scale(half), s == 4 ? 0xE9D29A : s == 3 ? HEART : s % 2 == 0 ? BARK_DARK : BARK, alpha);
                if (s == 2 && i != 3) v.cube(at.add(out.scale(half + 0.14)), 0.13, i % 2 == 0 ? c.body : c.edge, alpha);
            }
        }
    }

    static void leaves(Voxels v, MeleeFxPayload p, float now, float t) {
        Palette c = p.palette();
        RandomSource random = RandomSource.create(Double.doubleToLongBits(p.a().x + p.a().z * 3));
        double height = p.b().y, radius = p.size();
        for (int i = 0; i < p.variant(); i++) {
            double a = random.nextDouble() * Math.PI * 2, d = Math.sqrt(random.nextDouble()) * radius;
            double offset = random.nextDouble() * height, speed = 0.06 + random.nextDouble() * 0.07;
            double y = height - (now * speed + offset) % height;
            double swing = now * 0.09 + i;
            Vec3 at = p.a().add(Math.cos(a) * d + Math.sin(swing) * 0.5, y, Math.sin(a) * d + Math.cos(swing * 0.7) * 0.5);
            // Flat squares that tumble, in steps of an eighth of a turn.
            double turn = Math.floor(swing * 3) * Math.PI / 4;
            Vec3 x = new Vec3(Math.cos(turn), Math.sin(turn) * 0.6, Math.sin(turn)).normalize(), z = x.cross(Y).normalize();
            int rgb = i % 4 == 0 ? 0xC8F07A : i % 4 == 1 ? c.body : i % 4 == 2 ? 0x4E9A3A : c.edge;
            double half = i % 3 == 0 ? 0.13 : 0.09;
            float alpha = y < 0.4 ? 0.6f : 1;
            v.sheet(at.subtract(x.scale(half)), at.add(z.scale(half * 0.7)), at.add(x.scale(half)), at.subtract(z.scale(half * 0.7)), rgb, alpha);
        }
    }
}
