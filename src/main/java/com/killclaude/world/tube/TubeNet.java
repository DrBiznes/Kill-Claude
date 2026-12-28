package com.killclaude.world.tube;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/**
 * Where the pipes run. Everything else follows from this, in {@link TubePath}.
 *
 * @param home  the stop all request cards go to, and where somebody goes who picks no address
 * @param wrong the version of the hub where something is slightly off: a card goes the wrong way, a ring rattles
 */
public record TubeNet(String id, List<Stop> stops, List<Line> lines, List<Chute> chutes, int home, boolean wrong) {
    /** Outside of the glass. */
    public static final double RADIUS = 1.3;
    /** How high a station's cabin is: the end of the pipe, closed below, with a door in it. */
    public static final double CABIN = 3;
    /** The same for a {@link Chute}. */
    public static final double THIN = 0.5;
    /** Half the size of the glass ball where the pipes of a station meet. Riders turn the corner inside it. */
    public static final double BALL = 2.6;

    /**
     * @param feet  the middle of the pad, where feet are
     * @param top   height of the pipes that meet over it
     * @param faces the side people step in from. The map is on the other
     * @param roof  whether it brings its own. One that stands in a house doesn't
     */
    public record Stop(String id, Vec3 feet, double top, Direction faces, boolean roof) {
        public Vec3 junction() {
            return new Vec3(feet.x, top, feet.z);
        }

        /** Where a rider is put down: in front of the cabin, not in it. */
        public Vec3 out() {
            return at(0, 2.4);
        }

        /** A place on the station's floor, seen by somebody who looks at the map: so far to their right, so far towards them from the middle. */
        public Vec3 at(double right, double front) {
            return feet.add(right().scale(right)).add(Vec3.atLowerCornerOf(faces.getNormal()).scale(front));
        }

        /** To the right of somebody who looks at the map. */
        public Vec3 right() {
            return Vec3.atLowerCornerOf(faces.getCounterClockWise().getNormal());
        }

        public BlockPos pad() {
            return BlockPos.containing(feet).below();
        }
    }

    /** One pipe between two stops. {@code bends} are the points it swings past, middle of the pipe. */
    public record Line(int from, int to, List<Vec3> bends) {
        public Line {
            bends = List.copyOf(bends);
        }
    }

    /** A thin pipe for cards alone, from the ball over a stop to an open {@code end}. */
    public record Chute(int from, List<Vec3> bends, Vec3 end) {
        public Chute {
            bends = List.copyOf(bends);
        }
    }

    public TubeNet {
        chutes = List.copyOf(chutes);
        stops = List.copyOf(stops);
        lines = List.copyOf(lines);
    }

    public TubeNet moved(Vec3 by) {
        return new TubeNet(id, stops.stream().map(s -> new Stop(s.id, s.feet.add(by), s.top + by.y, s.faces, s.roof)).toList(),
                lines.stream().map(l -> new Line(l.from, l.to, l.bends.stream().map(p -> p.add(by)).toList())).toList(),
                chutes.stream().map(c -> new Chute(c.from, c.bends.stream().map(p -> p.add(by)).toList(), c.end.add(by))).toList(), home, wrong);
    }

    /** The stops on the way from one to another, both included. Empty if no pipe leads there. */
    public List<Integer> route(int from, int to) {
        int[] before = new int[stops.size()];
        java.util.Arrays.fill(before, -1);
        before[from] = from;
        Deque<Integer> next = new ArrayDeque<>(List.of(from));
        while (!next.isEmpty()) {
            int at = next.remove();
            for (Line line : lines) {
                int other = line.from == at ? line.to : line.to == at ? line.from : -1;
                if (other < 0 || before[other] >= 0) continue;
                before[other] = at;
                next.add(other);
            }
        }
        if (before[to] < 0) return List.of();
        List<Integer> out = new ArrayList<>();
        for (int at = to; at != from; at = before[at]) out.add(at);
        out.add(from);
        Collections.reverse(out);
        return out;
    }

    /** The bends between two neighbours, in the order you pass them. */
    List<Vec3> bends(int from, int to) {
        for (Line line : lines) {
            if (line.from == from && line.to == to) return line.bends;
            if (line.from == to && line.to == from) return line.bends.reversed();
        }
        throw new IllegalArgumentException("No tube from " + stops.get(from).id + " to " + stops.get(to).id);
    }

    /** The other stops, in the order of the net. */
    public List<Integer> addresses(int from) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < stops.size(); i++) if (i != from) out.add(i);
        return out;
    }
}
