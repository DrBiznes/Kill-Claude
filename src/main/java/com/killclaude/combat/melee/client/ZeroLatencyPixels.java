package com.killclaude.combat.melee.client;

import com.killclaude.combat.spell.client.FxCanvas;
import com.killclaude.combat.spell.client.FxCanvas.Cell;
import com.killclaude.combat.spell.client.FxCanvas.Layer;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * What Zero Latency is drawn with (docs/m1b/melee/zero_latency.md): solid squares of one flat colour. Nothing see-through, nothing that glows;
 * what goes away gets smaller or loses pixels, in steps. A frame is {@link #begin}, shapes, {@link #end}.
 */
final class ZeroLatencyPixels {
    /** From light to dark. Never enemy orange, never parry purple. */
    static final int WHITE = 0xFFFFFF, PALE = 0xC9FFF6, TEAL = 0x2CF5DE, MID = 0x13BDB4, DEEP = 0x0B7C86, INK = 0x05303A;
    static final Vec3 UP = new Vec3(0, 1, 0);

    private final FxCanvas canvas = new FxCanvas();
    Vec3 eye = Vec3.ZERO, right = new Vec3(1, 0, 0), up = UP;

    void begin(Camera camera) {
        eye = camera.getPosition();
        right = new Vec3(camera.getLeftVector()).scale(-1);
        up = new Vec3(camera.getUpVector());
        canvas.begin(camera);
    }

    void end() {
        canvas.end();
    }

    /** 0 for what is so near the eye that it would hide the fight, 1 from {@code full} blocks on. */
    double clear(Vec3 at, double none, double full) {
        return Mth.clamp((eye.distanceTo(at) - none) / (full - none), 0, 1);
    }

    /** A number from 0 to 1 that stays the same for the same n. */
    static double hash(int n) {
        double s = Math.sin(n * 12.9898) * 43758.547;
        return s - Math.floor(s);
    }

    /** To the nearest sixteenth of a block, one pixel of the game. */
    static double snap(double v) {
        return Math.round(v * 16) / 16.0;
    }

    void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int rgb) {
        canvas.quad(Layer.SOLID, Cell.WHITE, a, b, c, d, rgb, 1, rgb, 1);
    }

    /** A square facing the camera. */
    void pixel(Vec3 at, double half, int rgb) {
        if (half < 0.008 || eye.distanceToSqr(at) < 1) return;
        Vec3 x = right.scale(half), y = up.scale(half);
        quad(at.subtract(x).subtract(y), at.add(x).subtract(y), at.add(x).add(y), at.subtract(x).add(y), rgb);
    }

    /** A block with the three half edges x, y and z, shaded by face as the game's blocks are. */
    void box(Vec3 at, Vec3 x, Vec3 y, Vec3 z, int rgb) {
        face(at, x, y, z, shade(rgb, 0.8));
        face(at, x.scale(-1), y, z, shade(rgb, 0.8));
        face(at, y, x, z, rgb);
        face(at, y.scale(-1), x, z, shade(rgb, 0.6));
        face(at, z, x, y, shade(rgb, 0.9));
        face(at, z.scale(-1), x, y, shade(rgb, 0.9));
    }

    private void face(Vec3 at, Vec3 out, Vec3 a, Vec3 b, int rgb) {
        Vec3 middle = at.add(out);
        if (out.dot(eye.subtract(middle)) <= 0) return;
        quad(middle.subtract(a).subtract(b), middle.add(a).subtract(b), middle.add(a).add(b), middle.subtract(a).add(b), rgb);
    }

    void cube(Vec3 at, double half, int rgb) {
        if (half < 0.008 || eye.distanceToSqr(at) < 1) return;
        box(at, new Vec3(half, 0, 0), new Vec3(0, half, 0), new Vec3(0, 0, half), rgb);
    }

    static int shade(int rgb, double by) {
        return (int) ((rgb >> 16 & 255) * by) << 16 | (int) ((rgb >> 8 & 255) * by) << 8 | (int) ((rgb & 255) * by);
    }

    static int colour(char c) {
        return switch (c) {
            case 'w' -> WHITE;
            case 'p' -> PALE;
            case 't' -> TEAL;
            case 'm' -> MID;
            case 'd' -> DEEP;
            case 'k' -> INK;
            default -> -1;
        };
    }

    /** A drawing of letters ({@link #colour}) about {@code at}, {@code x} to its right and {@code y} up. */
    void drawing(String[] rows, Vec3 at, Vec3 x, Vec3 y, double size) {
        if (size < 0.008 || eye.distanceToSqr(at) < 2.2) return;
        int high = rows.length, wide = rows[0].length();
        for (int row = 0; row < high; row++) {
            for (int i = 0; i < wide; ) {
                char c = rows[row].charAt(i);
                int to = i + 1;
                while (to < wide && rows[row].charAt(to) == c) to++;
                int rgb = colour(c);
                if (rgb >= 0) {
                    double left = (i - wide / 2.0) * size, far = (to - wide / 2.0) * size, top = (high / 2.0 - row) * size;
                    Vec3 a = at.add(x.scale(left)).add(y.scale(top - size)), b = at.add(x.scale(far)).add(y.scale(top - size));
                    quad(a, b, b.add(y.scale(size)), a.add(y.scale(size)), rgb);
                }
                i = to;
            }
        }
    }

    /** The same, turned to the camera. */
    void sprite(String[] rows, Vec3 at, double size) {
        drawing(rows, at, right, up, size);
    }

    /**
     * A tear from a to b: a stair of slices, each a flat rectangle, ink round teal round white, widest at {@code waist} of the way.
     *
     * @param half  how far the teal reaches to each side at the waist, in blocks
     * @param near  nearer to the eye than this it thins out to nothing
     * @param every every so many slices a chip has broken off beside it, 0 for none
     * @param seed  which way it is jagged
     */
    void blade(Vec3 a, Vec3 b, double half, double waist, double near, int every, int seed) {
        Vec3 along = b.subtract(a);
        double length = along.length();
        if (length < 0.1 || half < 0.02) return;
        Vec3 dir = along.scale(1 / length);
        Vec3 side = dir.cross(eye.subtract(a.add(along.scale(0.5))));
        side = side.lengthSqr() < 1e-6 ? up : side.normalize();
        int n = Mth.clamp((int) Math.ceil(length / 0.25), 4, 96);
        for (int i = 0; i < n; i++) {
            double t = (i + 0.5) / n;
            double shape = t < waist ? t / waist : (1 - t) / (1 - waist);
            Vec3 middle = a.add(along.scale(t));
            double thin = clear(middle, near, near + 1.6);
            double wide = snap(half * (0.15 + 0.85 * shape) * thin + 0.02);
            if (thin <= 0 || wide < 0.0625) continue;
            Vec3 jag = side.scale((((i + seed) % 4 < 2) ? 1 : -1) * 0.03 * (1 + half * 2));
            Vec3 from = a.add(along.scale(i / (double) n)).add(jag), to = a.add(along.scale((i + 1) / (double) n)).add(jag);
            Vec3 back = middle.subtract(eye).normalize().scale(0.012);
            band(from.add(back), to.add(back), side, -wide - 0.0625, wide + 0.0625, INK);
            band(from, to, side, -wide, wide, TEAL);
            band(from.subtract(back), to.subtract(back), side, -wide * 0.45, wide * 0.45, WHITE);
            if (every > 0 && i % every == 1) {
                double out = wide + 0.12 + hash(i * 7 + seed) * 0.3;
                Vec3 chip = middle.add(side.scale(i % (every * 2) == 1 ? out : -out)).add(dir.scale(hash(i + seed) * 0.3 - 0.15));
                pixel(chip, 0.0625 * thin, hash(i * 3 + seed) < 0.5 ? TEAL : PALE);
            }
        }
    }

    private void band(Vec3 from, Vec3 to, Vec3 side, double low, double high, int rgb) {
        quad(from.add(side.scale(low)), to.add(side.scale(low)), to.add(side.scale(high)), from.add(side.scale(high)), rgb);
    }

    /**
     * A stair-stepped crescent in the plane of x and y round a middle, from one angle to another: white rim, pale, teal, and inside them a
     * chequer of deep pixels, so that one sees through it without it being see-through. Its ends are thin.
     *
     * @param left how much of it is still there, 1 to 0, in steps
     */
    void crescent(Vec3 middle, Vec3 x, Vec3 y, double width, double outer, double from, double to, double left, double near) {
        int n = Math.max(2, (int) Math.ceil(Math.abs(to - from) / 0.14));
        double kept = Math.ceil(left * 4) / 4;
        for (int i = 0; i < n; i++) {
            double t = (i + 0.5) / n;
            double a0 = from + (to - from) * i / n, a1 = from + (to - from) * (i + 1) / n;
            Vec3 w0 = x.scale(Math.cos(a0)).add(y.scale(Math.sin(a0))), w1 = x.scale(Math.cos(a1)).add(y.scale(Math.sin(a1)));
            double thin = clear(middle.add(w0.scale(outer)), near, near + 1.5);
            // Broad just behind its head, thin at its tail, in whole steps of two pixels.
            double wide = Math.round(width * Math.sin(Math.PI * (0.08 + 0.84 * t)) * (0.35 + 0.65 * t) * kept * thin * 8) / 8.0;
            if (wide <= 0) continue;
            ring(middle, w0, w1, outer - Math.min(wide, 0.125), outer, WHITE);
            if (wide > 0.125) ring(middle, w0, w1, outer - Math.min(wide, 0.375), outer - 0.125, PALE);
            if (wide > 0.375) ring(middle, w0, w1, outer - Math.min(wide, 0.625), outer - 0.375, TEAL);
            for (int k = 0; 0.625 + k * 0.1875 < wide; k++) {
                if ((i + k) % 2 == 0) ring(middle, w0, w1, outer - 0.625 - (k + 1) * 0.1875, outer - 0.625 - k * 0.1875, k == 0 ? MID : DEEP);
            }
            ring(middle, w0, w1, outer, outer + 0.0625, DEEP);
        }
    }

    private void ring(Vec3 middle, Vec3 w0, Vec3 w1, double inner, double outer, int rgb) {
        quad(middle.add(w0.scale(inner)), middle.add(w1.scale(inner)), middle.add(w1.scale(outer)), middle.add(w0.scale(outer)), rgb);
    }
}
