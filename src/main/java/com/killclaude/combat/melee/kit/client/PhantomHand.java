package com.killclaude.combat.melee.kit.client;

import static com.killclaude.combat.melee.kit.client.Voxels.Y;

import com.killclaude.combat.melee.kit.Fx;
import com.killclaude.combat.melee.kit.MeleeFxPayload;
import com.killclaude.combat.melee.kit.Palette;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A hand of flat blocks, from the size of a fist to the size of a house ({@link Fx#hand}): a forearm with a bracer, a palm with an eye in it,
 * four fingers and a thumb that bend in two joints. It is measured in sixteenths of its own height, so it looks like a pixel model at any size.
 */
final class PhantomHand {
    private PhantomHand() {}

    static void draw(Voxels v, MeleeFxPayload p, float t) {
        int bits = p.variant();
        double yaw = Math.toRadians(bits & 511);
        Fx.Reach reach = Fx.Reach.values()[bits >> 9 & 3];
        boolean left = (bits >> 11 & 1) != 0, clip = (bits >> 16 & 1) != 0, ghost = (bits >> 17 & 1) != 0, fade = (bits >> 18 & 1) != 0;
        double part = Mth.clamp(t / p.ticks(), 0, 1), ease = part * part * (3 - 2 * part);
        double curl = Mth.lerp(ease, bits >> 12 & 3, bits >> 14 & 3) / 3.0;
        Vec3 facing = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        Vec3 up = reach == Fx.Reach.UP ? Y : reach == Fx.Reach.DOWN ? Y.scale(-1) : facing;
        Vec3 palm = reach == Fx.Reach.FORWARD ? Y.scale(-1) : facing;
        Vec3 right = up.cross(palm).normalize();
        if (left) right = right.scale(-1);
        float alpha = ghost ? 0.78f : 1;
        if (fade && part > 0.7) alpha *= (float) ((1 - part) / 0.3);
        double floor = clip ? Math.max(p.a().y, p.b().y) - 0.05 : -1e9;
        new Hand(v, p.a().lerp(p.b(), ease), right, up, palm, p.size() / 16, p.palette(), alpha, floor).build(curl, t);
    }

    private record Hand(Voxels v, Vec3 wrist, Vec3 r, Vec3 u, Vec3 n, double unit, Palette c, float alpha, double floor) {
        private Vec3 at(double x, double y, double z) {
            return wrist.add(r.scale(x * unit)).add(u.scale(y * unit)).add(n.scale(z * unit));
        }

        /** A block along the hand's own axes, in units. */
        private void box(double x, double y, double z, double hx, double hy, double hz, int rgb) {
            put(at(x, y, z), r.scale(hx * unit), u.scale(hy * unit), n.scale(hz * unit), rgb);
        }

        private void put(Vec3 middle, Vec3 x, Vec3 y, Vec3 z, int rgb) {
            if (middle.y < floor) return;
            v.box(middle, x, y, z, rgb, alpha);
        }

        void build(double curl, float t) {
            // The arm ends in nothing: smaller and smaller pieces of it, drifting.
            box(0, 1.6, 0, 2.6, 1.6, 1.5, c.edge);
            for (int i = 0; i < 9; i++) {
                double side = ((i * 37) % 11 - 5) * 0.6, low = -0.6 - (i * 53 % 7) * 0.45 - (t * 0.12 + i * 0.4) % 1.6;
                double half = 0.65 - (i % 3) * 0.16;
                box(side, low, ((i % 3) - 1) * 0.9, half, half, half, i % 3 == 0 ? c.body : c.edge);
            }
            // The bracer, with a band of light.
            box(0, 3.7, 0, 3.4, 0.9, 2.2, c.body);
            box(0, 3.7, 0, 3.55, 0.25, 2.35, c.core);
            // The palm: broader towards the knuckles.
            box(0, 5.6, 0, 3.6, 1.2, 1.6, c.body);
            box(0, 8.0, 0, 4.5, 1.4, 1.7, c.body);
            box(0, 4.8, 0, 3.7, 0.2, 1.75, c.edge);
            // The eye in it, on both sides.
            for (int s = -1; s <= 1; s += 2) {
                box(0, 7.3, s * 1.8, 2.2, 0.35, 0.18, c.edge);
                box(0, 7.3, s * 1.85, 1.3, 1.1, 0.18, c.core);
                box(0, 7.3, s * 1.95, 0.45, 0.6, 0.18, c.edge);
            }
            double[] x = {3.35, 1.12, -1.12, -3.35}, length = {6.2, 7.0, 6.5, 5.0};
            for (int i = 0; i < 4; i++) {
                // The knuckle, then two joints that bend towards the palm; the little finger closes a bit first.
                box(x[i], 9.4, -1.5, 0.75, 0.55, 0.5, c.core);
                finger(at(x[i], 9.4, 0), length[i], Math.toRadians(curl * 82 + i * 3 * (1 - curl)), Math.toRadians(curl * 92 + 6), 0.98);
            }
            thumb(curl);
        }

        private void finger(Vec3 base, double length, double first, double second, double half) {
            Vec3 from = base;
            double angle = first;
            for (int joint = 0; joint < 2; joint++) {
                double seg = length * (joint == 0 ? 0.56 : 0.46) * unit;
                Vec3 along = u.scale(Math.cos(angle)).add(n.scale(Math.sin(angle)));
                Vec3 thick = n.scale(Math.cos(angle)).subtract(u.scale(Math.sin(angle)));
                double w = half * (joint == 0 ? 1 : 0.9) * unit;
                put(from.add(along.scale(seg / 2)), r.scale(w), along.scale(seg / 2 - 0.12 * unit), thick.scale(w * 1.1), c.body);
                // The dark joint, and light on the tip.
                put(from, r.scale(w * 0.85), along.scale(0.28 * unit), thick.scale(w * 0.95), c.edge);
                if (joint == 1) put(from.add(along.scale(seg)), r.scale(w * 0.9), along.scale(0.55 * unit), thick.scale(w), c.core);
                from = from.add(along.scale(seg));
                angle += second;
            }
        }

        private void thumb(double curl) {
            Vec3 open = u.scale(0.72).add(r.scale(0.7)), closed = u.scale(0.55).add(r.scale(-0.15)).add(n.scale(0.8));
            Vec3 first = open.lerp(closed, curl).normalize();
            Vec3 bent = first.lerp(u.scale(0.2).add(r.scale(-0.95)).add(n.scale(0.15)), curl * 0.85).normalize();
            Vec3 from = at(3.7, 5.6, 0.6 + curl * 0.9);
            Vec3 along = first;
            for (int joint = 0; joint < 2; joint++) {
                double seg = (joint == 0 ? 3.4 : 2.8) * unit, w = (joint == 0 ? 1.2 : 1.0) * unit;
                Vec3 side = along.cross(n).normalize(), thick = side.cross(along).normalize();
                if (side.lengthSqr() < 0.5) {
                    side = r;
                    thick = n;
                }
                put(from.add(along.scale(seg / 2)), side.scale(w), along.scale(seg / 2), thick.scale(w), c.body);
                put(from, side.scale(w * 0.9), along.scale(0.3 * unit), thick.scale(w * 0.9), c.edge);
                if (joint == 1) put(from.add(along.scale(seg)), side.scale(w * 0.9), along.scale(0.5 * unit), thick.scale(w * 0.9), c.core);
                from = from.add(along.scale(seg));
                along = bent;
            }
        }
    }
}
