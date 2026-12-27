package com.killclaude.world.tube.client;

import com.killclaude.world.tube.TubeNet;
import com.killclaude.world.tube.TubePath;
import com.killclaude.world.tube.TubeStation;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The standing parts of a {@link TubeNet} as surfaces, worked out once: glass pipes and balls, and the copper on them.
 * Everything is a row of eight-sided rings joined up.
 */
final class TubeMesh {
    private static final int SIDES = 8;
    /** Between two rings of glass, and between two bands of copper. */
    private static final double PANE = 1.5, BANDS = 6;
    private static final int PANES_IN_PIECE = 10;
    private static final double R = TubeNet.RADIUS;

    /** One flat face: four corners, how it is turned, and its corner of the texture. */
    record Face(Vec3[] at, Vec3 normal, float u0, float v0, float u1, float v1) {}

    /** Where light is asked for once, and all faces that take it. {@code rattle} says which band this is, or -1. */
    record Part(Vec3 middle, List<Face> faces, int rattle) {}

    /** What is drawn or left out together. */
    record Piece(AABB box, List<Part> glass, List<Part> copper) {}

    /** A direction and what is up and right of it, without a twist from one to the next. */
    record Frame(Vec3 at, Vec3 way, Vec3 up) {
        Vec3 around(double angle, double r) {
            return at.add(up.scale(Math.cos(angle) * r)).add(way.cross(up).scale(Math.sin(angle) * r));
        }
    }

    /** Tiles of the copper sheet, each a quarter of it wide. */
    enum Tile {
        COPPER(0, 0), DARK(1, 0), FELT(2, 0), CARD(3, 0);

        final float u, v;

        Tile(int x, int y) {
            u = x / 4f;
            v = y / 4f;
        }
    }

    final List<Piece> pieces = new ArrayList<>();
    final List<TubePath> pipes = new ArrayList<>(), chutes = new ArrayList<>();
    private int bands;

    TubeMesh(TubeNet net) {
        for (TubeNet.Line line : net.lines()) {
            TubePath pipe = TubePath.pipe(net, line);
            pipes.add(pipe);
            pipe(pipe, R, TubeStation.posts(pipe), TubeNet.BALL);
        }
        for (TubeNet.Chute chute : net.chutes()) {
            TubePath pipe = TubePath.chute(net, chute);
            chutes.add(pipe);
            pipe(pipe, TubeNet.THIN, new double[0], 0);
        }
        for (TubeNet.Stop stop : net.stops()) station(stop);
    }

    /** @param ball how much of its far end is inside a ball; the near end always is */
    private void pipe(TubePath pipe, double r, double[] posts, double ball) {
        double from = TubeNet.BALL, to = pipe.length - ball;
        int n = Math.max(2, (int) Math.round((to - from) / PANE));
        List<Frame> frames = new ArrayList<>();
        Vec3 up = null;
        for (int i = 0; i <= n; i++) {
            double at = from + (to - from) * i / n;
            Vec3 way = pipe.direction(at);
            up = upright(way, up);
            frames.add(new Frame(pipe.at(at), way, up));
        }
        int perBand = (int) Math.round(BANDS / PANE);
        for (int a = 0; a < n; a += PANES_IN_PIECE) {
            int b = Math.min(n, a + PANES_IN_PIECE);
            List<Part> glass = new ArrayList<>(), copper = new ArrayList<>();
            for (int i = a; i < b; i++) {
                glass.add(new Part(frames.get(i).at, ring(frames.get(i), r, frames.get(i + 1), r, null), -1));
                if (i % perBand == 0 && i > 0) copper.add(band(frames.get(i), 0.22, r + 0.12, r, bands++));
            }
            if (a == 0) copper.add(band(frames.get(0), 0.3, r + r * 0.2, r, -1));
            if (b == n) copper.add(band(frames.get(n), 0.3, r + r * 0.2, r, -1));
            double low = from + (to - from) * a / n, high = from + (to - from) * b / n;
            for (double post : posts) {
                if (post < low || post >= high) continue;
                Frame frame = frames.get((int) Math.round((post - from) / (to - from) * n));
                Vec3 way = pipe.direction(post);
                copper.add(band(new Frame(pipe.at(post), way, upright(way, frame.up)), 0.4, r + 0.16, r, -1));
                copper.add(foot(pipe.at(post)));
            }
            add(glass, copper);
        }
    }

    /** The first ring gets the sky as up; every other one stays as close to the one before as it can. */
    private static Vec3 upright(Vec3 way, Vec3 before) {
        Vec3 up = before != null ? before : Math.abs(way.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        return up.subtract(way.scale(up.dot(way))).normalize();
    }

    /** What holds the pipe on a post. Left out by the renderer where there is no post. */
    private static Part foot(Vec3 pipe) {
        double top = TubeStation.postTop(pipe) + 1, x = Math.floor(pipe.x) + 0.5, z = Math.floor(pipe.z) + 0.5;
        Frame low = new Frame(new Vec3(x, top, z), new Vec3(0, 1, 0), new Vec3(1, 0, 0)), high = new Frame(new Vec3(pipe.x, pipe.y - R + 0.05, pipe.z), low.way, low.up);
        return new Part(low.at, ring(low, 0.45, high, 0.3, Tile.DARK), FOOT);
    }

    static final int FOOT = -2;

    private void station(TubeNet.Stop stop) {
        Vec3 up = new Vec3(0, 1, 0), side = new Vec3(1, 0, 0), ball = stop.junction();
        List<Part> glass = new ArrayList<>(), copper = new ArrayList<>();
        // The ball, open below for the pipe that comes down, with a copper cap on top and a band round its middle.
        double r = TubeNet.BALL + 0.35, step = Math.toRadians(30);
        for (int i = -2; i < 2; i++) {
            double a = i * step, b = a + step;
            glass.add(new Part(ball, ring(new Frame(ball.add(0, Math.sin(a) * r, 0), up, side), Math.cos(a) * r, new Frame(ball.add(0, Math.sin(b) * r, 0), up, side), Math.cos(b) * r, null), -1));
        }
        copper.add(new Part(ball, ring(new Frame(ball.add(0, Math.sin(2 * step) * r, 0), up, side), Math.cos(2 * step) * r + 0.1, new Frame(ball.add(0, r + 0.1, 0), up, side), 0.35, Tile.COPPER), -1));
        copper.add(new Part(ball, ring(new Frame(ball.add(0, r + 0.1, 0), up, side), 0.35, new Frame(ball.add(0, r + 0.9, 0), up, side), 0.05, Tile.DARK), -1));
        copper.add(new Part(ball, band(new Frame(ball, up, side), 0.14, r + 0.08, r - 0.08, Tile.COPPER), -1));
        copper.add(band(new Frame(ball.add(0, -Math.sin(2 * step) * r, 0), up, side), 0.25, Math.cos(2 * step) * r + 0.15, R, -1));

        // The pipe down to the pad, and its mouth.
        double from = stop.feet().y + TubeNet.MOUTH + 0.7, to = ball.y - Math.sin(2 * step) * r;
        int n = Math.max(1, (int) Math.round((to - from) / PANE));
        for (int i = 0; i < n; i++) {
            Frame a = new Frame(new Vec3(ball.x, from + (to - from) * i / n, ball.z), up, side), b = new Frame(new Vec3(ball.x, from + (to - from) * (i + 1) / n, ball.z), up, side);
            glass.add(new Part(a.at, ring(a, R, b, R, null), -1));
            if (i > 0 && i % 4 == 0) copper.add(band(a, 0.22, R + 0.12, R, -1));
        }
        Vec3 mouth = stop.feet().add(0, TubeNet.MOUTH, 0);
        Frame lip = new Frame(mouth, up, side), neck = new Frame(mouth.add(0, 0.7, 0), up, side);
        List<Face> bell = new ArrayList<>(ring(lip, R + 0.45, neck, R + 0.05, Tile.COPPER));
        copper.add(new Part(mouth, bell, -1));
        copper.add(band(new Frame(mouth, up, side), 0.12, R + 0.52, R + 0.35, -1));
        copper.add(band(neck, 0.18, R + 0.15, R, -1));
        add(glass, copper);
    }

    /** A copper ring round a pipe: its outside and its two edges. */
    private static Part band(Frame at, double half, double r, double glass, int rattle) {
        return new Part(at.at, band(at, half, r, glass - 0.02, Tile.COPPER), rattle);
    }

    static List<Face> band(Frame at, double half, double r, double inner, Tile tile) {
        Frame a = new Frame(at.at.subtract(at.way.scale(half)), at.way, at.up), b = new Frame(at.at.add(at.way.scale(half)), at.way, at.up);
        List<Face> out = new ArrayList<>(ring(a, r, b, r, tile));
        out.addAll(ring(a, inner, a, r, tile == Tile.COPPER ? Tile.DARK : tile));
        out.addAll(ring(b, r, b, inner, tile == Tile.COPPER ? Tile.DARK : tile));
        out.addAll(ring(b, inner, a, inner, tile));
        return out;
    }

    /** The skin between two rings. Without a tile it is glass, whose texture fills every pane. */
    static List<Face> ring(Frame a, double ra, Frame b, double rb, Tile tile) {
        List<Face> out = new ArrayList<>();
        for (int i = 0; i < SIDES; i++) {
            double from = (i - 0.5) * 2 * Math.PI / SIDES, to = (i + 0.5) * 2 * Math.PI / SIDES;
            Vec3[] at = {a.around(from, ra), a.around(to, ra), b.around(to, rb), b.around(from, rb)};
            Vec3 normal = at[1].subtract(at[0]).cross(at[3].subtract(at[0]));
            if (normal.lengthSqr() < 1e-9) normal = at[2].subtract(at[1]).cross(at[0].subtract(at[1]));
            normal = normal.normalize();
            float u = tile == null ? 0 : tile.u, v = tile == null ? 0 : tile.v, size = tile == null ? 1 : 0.25f;
            out.add(new Face(at, normal, u, v, u + size, v + size));
        }
        return out;
    }

    private void add(List<Part> glass, List<Part> copper) {
        AABB box = null;
        for (List<Part> parts : List.of(glass, copper)) for (Part part : parts) for (Face face : part.faces) for (Vec3 p : face.at) {
            AABB point = new AABB(p, p);
            box = box == null ? point : box.minmax(point);
        }
        if (box != null) pieces.add(new Piece(box.inflate(0.1), List.copyOf(glass), List.copyOf(copper)));
    }
}
