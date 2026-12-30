package com.killclaude.client.map;

import com.killclaude.client.hud.Ui;
import com.killclaude.world.tube.TubeNet;
import com.killclaude.world.tube.TubeNets;
import com.killclaude.world.tube.TubePath;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.diorama.Projection;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * The mail tubes on both maps (HUD_AND_UI §3). Diorama draws blocks and the tubes are none, so we draw them over its
 * ground: every pipe of the {@link TubeNet} the world has, at its own height, with a ball where a station is. Whatever
 * the net says is what shows, so a new line or a moved station needs nothing here.
 */
final class MapTubes {
    private MapTubes() {}

    /** The orange of the pipes' copper, with a darker edge. Pale glass read as white lines on the map (james, 2026-12-30). */
    static final int ORANGE = Ui.CLAY;
    private static final int COPPER = 0xFF8A4A30;
    /** Blocks between two points of a pipe: short enough that a bend looks round. */
    private static final double STEP = 2;
    /** Blocks across, edge included. Thicker than the pipe is, or it is lost among the trees. */
    private static final double WIDE = 3.2, THIN = 1.6;
    /** Screen pixels: the thinnest a pipe gets, and how much of it is copper on each side. */
    private static final float LEAST = 3, EDGE = 1;

    /** Places in the world, x, y and z in turn: Diorama's slant is the player's setting, so it is asked every time. */
    private record Drawn(TubeNet net, List<float[]> pipes, List<float[]> chutes, float[] balls) {}

    private static @Nullable Drawn drawn;

    private static @Nullable Drawn of(@Nullable Level level) {
        TubeNet net = level == null ? null : TubeNets.of(level);
        if (net == null) return drawn = null;
        if (drawn != null && drawn.net == net) return drawn;
        List<float[]> pipes = new ArrayList<>(), chutes = new ArrayList<>();
        for (TubeNet.Line line : net.lines()) pipes.add(points(TubePath.pipe(net, line)));
        for (TubeNet.Chute chute : net.chutes()) chutes.add(points(TubePath.chute(net, chute)));
        float[] balls = new float[net.stops().size() * 3];
        for (int i = 0; i < net.stops().size(); i++) put(balls, i, net.stops().get(i).junction());
        return drawn = new Drawn(net, pipes, chutes, balls);
    }

    private static float[] points(TubePath pipe) {
        int n = Math.max(1, (int) Math.ceil(pipe.length / STEP));
        float[] out = new float[(n + 1) * 3];
        for (int i = 0; i <= n; i++) put(out, i, pipe.at(pipe.length * i / n));
        return out;
    }

    private static void put(float[] out, int i, Vec3 at) {
        out[3 * i] = (float) at.x;
        out[3 * i + 1] = (float) at.y;
        out[3 * i + 2] = (float) at.z;
    }

    /** The stations of this world's tubes, for a map that names them. */
    static List<TubeNet.Stop> stops(@Nullable Level level) {
        Drawn d = of(level);
        return d == null ? List.of() : d.net.stops();
    }

    /**
     * Draws them where {@code x = left + u * zoom} and {@code y = top + v * zoom}. The caller cuts off what is outside its map.
     *
     * @param x0 the part of the screen that shows, so that nothing is worked out for the rest
     */
    static void draw(GuiGraphics g, @Nullable Level level, double left, double top, double zoom, int x0, int y0, int x1, int y1) {
        Drawn d = of(level);
        if (d == null) return;
        float wide = Math.max(LEAST, (float) (WIDE * zoom)), thin = Math.max(LEAST - 1, (float) (THIN * zoom));
        Pen pen = new Pen(g.bufferSource().getBuffer(RenderType.gui()), g.pose().last().pose(), (float) left, (float) top, (float) zoom, x0 - wide, y0 - wide, x1 + wide, y1 + wide);
        // All the edges first, so that no pipe's edge crosses another pipe's middle.
        for (float[] chute : d.chutes) pen.line(chute, thin, COPPER);
        for (float[] pipe : d.pipes) pen.line(pipe, wide, COPPER);
        for (int i = 0; i < d.balls.length; i += 3) pen.ball(d.balls, i, wide * 1.1f, COPPER);
        for (float[] pipe : d.pipes) pen.line(pipe, wide - 2 * EDGE, ORANGE);
        for (int i = 0; i < d.balls.length; i += 3) pen.ball(d.balls, i, wide * 1.1f - EDGE, ORANGE);
        g.flush();
    }

    private record Pen(VertexConsumer to, Matrix4f pose, float left, float top, float zoom, float x0, float y0, float x1, float y1) {
        private float x(float[] points, int i) {
            return left + (float) Projection.u(points[i], points[i + 2]) * zoom;
        }

        private float y(float[] points, int i) {
            return top + (float) Projection.v(points[i], points[i + 1], points[i + 2]) * zoom;
        }

        void line(float[] points, float wide, int colour) {
            float ax = x(points, 0), ay = y(points, 0);
            for (int i = 3; i < points.length; i += 3) {
                float bx = x(points, i), by = y(points, i);
                if (Math.max(ax, bx) >= x0 && Math.min(ax, bx) <= x1 && Math.max(ay, by) >= y0 && Math.min(ay, by) <= y1) piece(ax, ay, bx, by, wide / 2, colour);
                ax = bx;
                ay = by;
            }
        }

        /** One straight bit, a little longer than it is, so that the next one joins it at a bend. */
        private void piece(float ax, float ay, float bx, float by, float half, int colour) {
            float dx = bx - ax, dy = by - ay, far = (float) Math.sqrt(dx * dx + dy * dy);
            if (far < 1e-4f) return;
            dx /= far;
            dy /= far;
            float more = Math.min(half, far) * 0.5f, nx = dy * half, ny = -dx * half;
            ax -= dx * more;
            ay -= dy * more;
            bx += dx * more;
            by += dy * more;
            to.addVertex(pose, ax + nx, ay + ny, 0).setColor(colour);
            to.addVertex(pose, ax - nx, ay - ny, 0).setColor(colour);
            to.addVertex(pose, bx - nx, by - ny, 0).setColor(colour);
            to.addVertex(pose, bx + nx, by + ny, 0).setColor(colour);
        }

        /** Eight-sided, as the glass balls are. */
        void ball(float[] points, int i, float r, int colour) {
            float x = x(points, i), y = y(points, i), in = r * 0.41f;
            if (x < x0 || x > x1 || y < y0 || y > y1) return;
            quad(x - in, y - r, x - in, y + r, x + in, y + r, x + in, y - r, colour);
            quad(x - r, y - in, x - r, y + in, x + r, y + in, x + r, y - in, colour);
            float d = (r + in) / 2;
            quad(x - d, y - d, x - d, y + d, x + d, y + d, x + d, y - d, colour);
        }

        private void quad(float ax, float ay, float bx, float by, float cx, float cy, float dx, float dy, int colour) {
            to.addVertex(pose, ax, ay, 0).setColor(colour);
            to.addVertex(pose, bx, by, 0).setColor(colour);
            to.addVertex(pose, cx, cy, 0).setColor(colour);
            to.addVertex(pose, dx, dy, 0).setColor(colour);
        }
    }
}
