package com.killclaude.combat.melee.kit.client;

import com.killclaude.combat.spell.client.FxCanvas;
import com.killclaude.combat.spell.client.FxCanvas.Cell;
import com.killclaude.combat.spell.client.FxCanvas.Layer;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;

/**
 * Flat blocks of one colour, shaded by face as the game's own blocks are, on an {@link FxCanvas}. Faces turned away are left out, so a
 * see-through block still looks like a block. A frame is {@link #begin}, shapes, {@link #end}.
 */
final class Voxels {
    static final Vec3 X = new Vec3(1, 0, 0), Y = new Vec3(0, 1, 0), Z = new Vec3(0, 0, 1);

    final FxCanvas canvas = new FxCanvas();
    Vec3 eye = Vec3.ZERO, left = X, up = Y, look = Z;
    /** Whether the camera is in the player's head: then whatever is close to it thins out, so that it can be seen past. */
    boolean ownEyes;

    void begin(Camera camera) {
        eye = camera.getPosition();
        left = new Vec3(camera.getLeftVector());
        up = new Vec3(camera.getUpVector());
        look = new Vec3(camera.getLookVector());
        ownEyes = !camera.isDetached();
        canvas.begin(camera);
    }

    void end() {
        canvas.end();
    }

    private float thin(Vec3 at, float alpha) {
        double near = ownEyes ? 1.9 : 1.2;
        double d = at.distanceTo(eye);
        return d >= near ? alpha : alpha * (float) Math.max(0, (d - 0.5) / (near - 0.5));
    }

    /** A block with the three half edges {@code x}, {@code y} and {@code z}, which need not lie along the world's axes. */
    void box(Vec3 at, Vec3 x, Vec3 y, Vec3 z, int rgb, float alpha) {
        alpha = thin(at, alpha);
        if (alpha < 0.09f) return;
        face(at, x, y, z, rgb, alpha);
        face(at, x.scale(-1), y, z, rgb, alpha);
        face(at, y, x, z, rgb, alpha);
        face(at, y.scale(-1), x, z, rgb, alpha);
        face(at, z, x, y, rgb, alpha);
        face(at, z.scale(-1), x, y, rgb, alpha);
    }

    private void face(Vec3 at, Vec3 out, Vec3 a, Vec3 b, int rgb, float alpha) {
        Vec3 middle = at.add(out);
        if (out.dot(eye.subtract(middle)) <= 0) return;
        // Light from above and a little to one side.
        double len = out.length();
        double ny = out.y / len, nx = out.x / len;
        float shade = (float) (0.82 + 0.18 * ny + 0.06 * Math.abs(nx) - (ny < -0.5 ? 0.08 : 0));
        int c = FxCanvas.mix(0, rgb, Math.min(1, shade));
        flat(middle.subtract(a).subtract(b), middle.add(a).subtract(b), middle.add(a).add(b), middle.subtract(a).add(b), c, alpha);
    }

    /** A cube standing square to the world. */
    void cube(Vec3 at, double half, int rgb, float alpha) {
        box(at, X.scale(half), Y.scale(half), Z.scale(half), rgb, alpha);
    }

    /** A flat four-cornered piece of one colour, seen from both sides. */
    void flat(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int rgb, float alpha) {
        if (alpha < 0.09f) return;
        canvas.quad(alpha > 0.97f ? Layer.SOLID : Layer.ALPHA, Cell.WHITE, a, b, c, d, rgb, alpha, rgb, alpha);
    }

    /** A {@link #flat} that thins out close to the camera. */
    void sheet(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int rgb, float alpha) {
        flat(a, b, c, d, rgb, thin(a.add(c).scale(0.5), alpha));
    }

    /** A thin straight line of one colour, turned to the camera. */
    void line(Vec3 a, Vec3 b, double half, int rgb, float alpha) {
        canvas.strip(alpha > 0.97f ? Layer.SOLID : Layer.ALPHA, Cell.WHITE, a, b, half, half, rgb, thin(a.add(b).scale(0.5), alpha), rgb, thin(a.add(b).scale(0.5), alpha));
    }

    /** To the nearest sixteenth of a block, the size of one pixel. */
    static double snap(double v) {
        return Math.round(v * 16) / 16.0;
    }
}
