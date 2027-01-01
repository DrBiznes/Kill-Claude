package com.killclaude.combat.melee.client;

import com.killclaude.combat.melee.kit.client.LegendarySprites;
import com.killclaude.combat.melee.kit.client.LegendarySprites.Row;
import com.killclaude.combat.spell.client.FxCanvas;
import com.killclaude.combat.spell.client.FxCanvas.Cell;
import com.killclaude.combat.spell.client.FxCanvas.Layer;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * What Zero Latency is drawn with (docs/m1b/melee/zero_latency.md): solid squares of one flat colour, and the flat sprites of the
 * Legendaries ({@link LegendarySprites}). A frame is {@link #begin}, shapes, {@link #end}.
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

    /** A spark of one colour, darker at its rim. */
    void cube(Vec3 at, double half, int rgb) {
        if (half < 0.008 || eye.distanceToSqr(at) < 1) return;
        LegendarySprites.facing(Row.SPARK, 2, at, half * 2, 0, rgb, rgb, shade(rgb, 0.7), 1);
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
     * A tear from a to b: the sprite of a cut stretched along it, ink round teal round white.
     *
     * @param half how far the teal reaches to each side at its widest, in blocks
     * @param near nearer to the eye than this it thins out to nothing
     * @param seed which frame of its jagged edge
     */
    void blade(Vec3 a, Vec3 b, double half, double near, int seed) {
        Vec3 along = b.subtract(a);
        if (along.lengthSqr() < 0.01 || half < 0.02) return;
        Vec3 middle = a.add(along.scale(0.5)), x = along.scale(0.5), y = LegendarySprites.across(middle, along).scale(half / 0.72);
        // In pieces, so that only what is close to the eye goes.
        int n = 8;
        for (int i = 0; i < n; i++) {
            double u0 = i * 2.0 / n - 1, u1 = (i + 1) * 2.0 / n - 1;
            float there = (float) clear(middle.add(x.scale((u0 + u1) / 2)), near, near + 1.6);
            LegendarySprites.part(Row.CUT, Math.floorMod(seed, 8), middle, x, y, u0, -1, u1, 1, WHITE, TEAL, INK, there);
        }
    }

    /**
     * The sprite of a crescent in the plane of x and y round a middle, sweeping from the angle {@code from} to {@code end}, now as far as
     * {@code now}.
     *
     * @param left how much of it is still there, 1 to 0
     */
    void crescent(Vec3 middle, Vec3 x, Vec3 y, double width, double outer, double from, double end, double now, double left, double near) {
        double swung = (now - from) / (end - from), half = (from + end) / 2, start = half + (from > end ? Math.PI / 2 : -Math.PI / 2);
        Vec3 ahead = x.scale(Math.cos(half)).add(y.scale(Math.sin(half))), across = x.scale(Math.cos(start)).add(y.scale(Math.sin(start)));
        int frame = left < 1 ? 3 + (int) ((1 - left) * 4.5) : swung < 0.45 ? 0 : swung < 0.85 ? 1 : 2;
        float there = (float) clear(middle.add(ahead.scale(outer)), near, near + 1.5);
        LegendarySprites.arc(middle, ahead, across, outer, Math.toDegrees(Math.abs(end - from)), width > outer * 0.15, frame, WHITE, TEAL, DEEP, there);
    }
}
