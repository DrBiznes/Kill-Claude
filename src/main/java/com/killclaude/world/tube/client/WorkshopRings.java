package com.killclaude.world.tube.client;

import com.killclaude.rooms.content.hub.HubWorlds;
import com.killclaude.world.tube.TubePath;
import com.killclaude.world.tube.TubeRideEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/**
 * The rings over the workshop (docs/HUB.md §2f): a gimbal of three, copper, black and copper, with the mail tube through its
 * middle. The outer one stands fast on two black trestles; the middle one rocks on a level axle in it, and the inner one turns in
 * the middle one. When somebody rides up, they swing into line and let them through. Before and after them on the tube, two
 * pairs of smaller collars, as if to speed the mail up.
 */
final class WorkshopRings {
    private static final int SEGMENTS = 64;
    /** The middle of each ring's section, out from the tube; all sections are this wide and this deep. */
    private static final double OUTER = 7.0, MIDDLE = 5.4, INNER = 3.8, WIDE = 1.0, DEEP = 0.8;
    /** How near a rider begins to level them, and how near they are level. */
    private static final double HEARD = 45, LEVEL = 12;
    /** The piece of the middle ring that is missing where things are slightly off. */
    private static final int GAP_FROM = 6, GAP_TO = 13;

    private final Vec3 middle, side, up, way;

    WorkshopRings(List<TubePath> pipes) {
        // The pipe that passes over the workshop, and where.
        Vec3 spot = HubWorlds.ringSpot(), best = null, ahead = null;
        double near = Double.MAX_VALUE;
        for (TubePath pipe : pipes) {
            for (double s = 0; s <= pipe.length; s += 0.25) {
                Vec3 p = pipe.at(s);
                double d = Math.hypot(p.x - spot.x, p.z - spot.z);
                if (d >= near) continue;
                near = d;
                best = p;
                ahead = pipe.direction(s);
            }
        }
        middle = best;
        way = ahead;
        side = new Vec3(0, 1, 0).cross(way).normalize();
        up = way.cross(side);
    }

    Vec3 middle() {
        return middle;
    }

    /** Everything, as it stands at {@code time}. */
    List<TubeMesh.Face> faces(double time, boolean wrong, List<TubeRideEntity> rides, float partial) {
        List<TubeMesh.Face> out = new ArrayList<>(2400);
        double calm = 1;
        for (TubeRideEntity ride : rides) {
            double d = ride.getPosition(partial).distanceTo(middle);
            double far = Math.clamp((d - LEVEL) / (HEARD - LEVEL), 0, 1);
            calm = Math.min(calm, far * far * (3 - 2 * far));
        }
        double rock = calm * 0.62 * Math.sin(time * 0.011 + 0.9), turn = calm * 0.85 * Math.sin(time * 0.017 + 2.4);

        // The outer ring, fast.
        ring(out, OUTER, side, up, way, TubeMesh.Tile.COPPER, TubeMesh.Tile.BLACK, 24, -1, -1);
        // The middle one, rocked about the level axle.
        Vec3 up1 = turned(up, side, rock), way1 = turned(way, side, rock);
        ring(out, MIDDLE, side, up1, way1, TubeMesh.Tile.BLACK, TubeMesh.Tile.COPPER, 12, wrong ? GAP_FROM : -1, GAP_TO);
        // The inner one, turned about the middle one's upright.
        Vec3 side2 = turned(side, up1, turn), way2 = turned(way1, up1, turn);
        ring(out, INNER, side2, up1, way2, TubeMesh.Tile.COPPER, TubeMesh.Tile.BLACK, 8, -1, -1);

        for (int s = -1; s <= 1; s += 2) {
            // The pins each ring turns on.
            pin(out, side.scale(s), MIDDLE, OUTER);
            pin(out, up1.scale(s), INNER, MIDDLE);
            trestle(out, s);
            // Collars on the pipe, smaller the further out.
            collar(out, s * 5.0, 2.45, TubeMesh.Tile.COPPER);
            collar(out, s * 7.6, 2.0, TubeMesh.Tile.BLACK);
        }
        return out;
    }

    private static Vec3 turned(Vec3 v, Vec3 axis, double angle) {
        return v.scale(Math.cos(angle)).add(axis.cross(v).scale(Math.sin(angle))).add(axis.scale(axis.dot(v) * (1 - Math.cos(angle))));
    }

    /**
     * A flat-sided ring in the plane of {@code x} and {@code y}, with {@code studs} rivet plates of the other color round it.
     * The segments from {@code gapFrom} to {@code gapTo} are left out.
     */
    private void ring(List<TubeMesh.Face> out, double r, Vec3 x, Vec3 y, Vec3 z, TubeMesh.Tile of, TubeMesh.Tile stud, int studs, int gapFrom, int gapTo) {
        for (int i = 0; i < SEGMENTS; i++) {
            if (gapFrom >= 0 && i >= gapFrom && i < gapTo) continue;
            double a = i * 2 * Math.PI / SEGMENTS, b = (i + 1) * 2 * Math.PI / SEGMENTS;
            arc(out, x, y, z, a, b, r - WIDE / 2, r + WIDE / 2, DEEP / 2, of);
            // A raised lip on the outside edge and one on the inside, so that it is more than a flat hoop.
            arc(out, x, y, z, a, b, r + WIDE / 2 - 0.14, r + WIDE / 2 + 0.06, DEEP / 2 + 0.08, of);
            arc(out, x, y, z, a, b, r - WIDE / 2 - 0.06, r - WIDE / 2 + 0.14, DEEP / 2 + 0.08, of);
        }
        for (int i = 0; i < studs; i++) {
            double a = (i + 0.5) * 2 * Math.PI / studs, half = 0.16 / r;
            int at = (int) (a / (2 * Math.PI) * SEGMENTS);
            if (gapFrom >= 0 && at >= gapFrom - 1 && at <= gapTo) continue;
            arc(out, x, y, z, a - half, a + half, r - 0.17, r + 0.17, DEEP / 2 + 0.07, stud);
        }
    }

    /** One wedge of a ring: from angle to angle, from radius to radius, {@code deep} to each side of the plane. */
    private void arc(List<TubeMesh.Face> out, Vec3 x, Vec3 y, Vec3 z, double a, double b, double in, double outer, double deep, TubeMesh.Tile tile) {
        Vec3[] corners = new Vec3[8];
        for (int i = 0; i < 8; i++) {
            double angle = (i & 1) == 0 ? a : b, r = (i & 2) == 0 ? in : outer, d = (i & 4) == 0 ? -deep : deep;
            corners[i] = middle.add(x.scale(Math.cos(angle) * r)).add(y.scale(Math.sin(angle) * r)).add(z.scale(d));
        }
        solid(out, corners, tile);
    }

    /** The eight corners of a block of any shape, by which end of its three ways each is: bits 1, 2 and 4. */
    private static void solid(List<TubeMesh.Face> out, Vec3[] c, TubeMesh.Tile tile) {
        Vec3 heart = Vec3.ZERO;
        for (Vec3 p : c) heart = heart.add(p.scale(0.125));
        int[][] faces = {{0, 1, 3, 2}, {4, 5, 7, 6}, {0, 1, 5, 4}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 3, 7, 5}};
        for (int[] f : faces) {
            Vec3[] at = {c[f[0]], c[f[1]], c[f[2]], c[f[3]]};
            Vec3 normal = at[2].subtract(at[0]).cross(at[3].subtract(at[1])).normalize();
            if (normal.dot(at[0].add(at[2]).scale(0.5).subtract(heart)) < 0) normal = normal.reverse();
            out.add(new TubeMesh.Face(at, normal, tile.u, tile.v, tile.u + 0.25f, tile.v + 0.25f));
        }
    }

    /** A straight square bar between two points. */
    private static void beam(List<TubeMesh.Face> out, Vec3 from, Vec3 to, double thick, TubeMesh.Tile tile) {
        Vec3 along = to.subtract(from).normalize();
        Vec3 u = along.cross(Math.abs(along.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(), v = along.cross(u);
        Vec3[] c = new Vec3[8];
        for (int i = 0; i < 8; i++) {
            Vec3 end = (i & 4) == 0 ? from : to;
            c[i] = end.add(u.scale((i & 1) == 0 ? -thick / 2 : thick / 2)).add(v.scale((i & 2) == 0 ? -thick / 2 : thick / 2));
        }
        solid(out, c, tile);
    }

    private void pin(List<TubeMesh.Face> out, Vec3 way, double from, double to) {
        beam(out, middle.add(way.scale(from)), middle.add(way.scale(to)), 0.42, TubeMesh.Tile.BLACK);
        beam(out, middle.add(way.scale(from + 0.36)), middle.add(way.scale(from + 0.62)), 0.62, TubeMesh.Tile.COPPER);
    }

    /** Two black legs from the plinths on the dome up to the axle of the outer ring, a tie between them and a copper bearing on top. */
    private void trestle(List<TubeMesh.Face> out, int s) {
        double x = HubWorlds.ringSpot().x + s * HubWorlds.TRESTLE_OUT, z = HubWorlds.ringSpot().z;
        Vec3 top = new Vec3(x, middle.y, z);
        for (int leg = -1; leg <= 1; leg += 2) {
            Vec3 foot = new Vec3(x, HubWorlds.trestleFoot(), z + leg * HubWorlds.TRESTLE_SPREAD);
            beam(out, foot, top, 0.8, TubeMesh.Tile.BLACK);
            beam(out, foot.add(0, -0.1, 0), foot.lerp(top, 0.09), 1.05, TubeMesh.Tile.COPPER);
        }
        double tie = 0.48;
        Vec3 a = new Vec3(x, HubWorlds.trestleFoot(), z - HubWorlds.TRESTLE_SPREAD).lerp(top, tie), b = new Vec3(x, HubWorlds.trestleFoot(), z + HubWorlds.TRESTLE_SPREAD).lerp(top, tie);
        beam(out, a, b, 0.28, TubeMesh.Tile.BLACK);
        beam(out, top.add(-0.55, 0, 0), top.add(0.55, 0, 0), 0.95, TubeMesh.Tile.COPPER);
        beam(out, top, middle.add(side.scale((side.x > 0 ? s : -s) * (OUTER + WIDE / 2))), 0.5, TubeMesh.Tile.BLACK);
    }

    private void collar(List<TubeMesh.Face> out, double along, double r, TubeMesh.Tile tile) {
        Vec3 at = middle.add(way.scale(along));
        out.addAll(TubeMesh.band(new TubeMesh.Frame(at, way, up), 0.2, r, r - 0.3, tile));
        for (int i = 0; i < 4; i++) {
            TubeMesh.Frame frame = new TubeMesh.Frame(at, way, up);
            double angle = Math.PI / 4 + i * Math.PI / 2;
            beam(out, frame.around(angle, 1.3), frame.around(angle, r - 0.25), 0.16, TubeMesh.Tile.BLACK);
        }
    }
}
