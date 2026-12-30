package com.killclaude.rooms.content.sandbox.built.pyramid;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The rooms with keys and gates as a riddle, without a level: what one player can do from where, for the robot and the tests. */
public final class KeyMaze {
    private KeyMaze() {}

    /** Rooms joined without a gate, once the gallery is won. */
    private static final List<List<String>> WAYS = List.of(List.of("gallery", "a"), List.of("b", "e"));
    /** Where the keys lie, and where the great gate wants all of them. */
    private static final List<String> LIE = List.of("one", "second", "c");
    /** The rooms a lock of the riddle is in. The cellar and the chamber are behind it. */
    private static final Set<String> ROOMS = Set.of("one", "between", "gallery", "a", "b", "c", "d", "e");
    static final String GOAL = "e";

    /** @param found bits, one for each key */
    record State(String room, Set<String> turned, int found) {
        int pocket() {
            return Integer.bitCount(found) - turned.size();
        }

        boolean solved() {
            return room.equals(GOAL) && pocket() == LIE.size();
        }
    }

    /** One thing to do: turn the lock of this gate, or go to this room. The other one is null. */
    public record Step(String gate, String room) {}

    static final State START = new State("one", Set.of(), 0);

    /** Everything that can be done next. */
    static Map<Step, State> next(State s) {
        Map<Step, State> out = new HashMap<>();
        int key = LIE.indexOf(s.room);
        if (key >= 0 && (s.found >> key & 1) == 0) return Map.of(new Step(null, s.room), new State(s.room, s.turned, s.found | 1 << key));
        for (List<String> way : WAYS) if (way.contains(s.room)) go(out, s, way);
        for (KeyGate gate : Pyramid.GATES) {
            if (gate.from().stream().noneMatch(ROOMS::contains)) continue;
            boolean in = s.turned.contains(gate.id());
            if (gate.from().contains(s.room) && (in || s.pocket() > 0)) {
                Set<String> turned = new LinkedHashSet<>(s.turned);
                if (in) turned.remove(gate.id());
                else turned.add(gate.id());
                out.put(new Step(gate.id(), null), new State(s.room, Set.copyOf(turned), s.found));
            }
            if (gate.rooms().contains(s.room) && gate.open(in)) go(out, s, gate.rooms());
        }
        return out;
    }

    private static void go(Map<Step, State> out, State s, List<String> way) {
        String to = way.get(way.get(0).equals(s.room) ? 1 : 0);
        out.put(new Step(null, to), new State(to, s.turned, s.found));
    }

    /** The shortest way from here to standing at the great gate with every key, or null. */
    static List<Step> solution(State from) {
        record Way(State at, List<Step> steps) {}
        Set<State> seen = new HashSet<>(Set.of(from));
        ArrayDeque<Way> queue = new ArrayDeque<>(List.of(new Way(from, List.of())));
        while (!queue.isEmpty()) {
            Way way = queue.poll();
            if (way.at.solved()) return way.steps;
            next(way.at).forEach((step, to) -> {
                if (!seen.add(to)) return;
                List<Step> steps = new ArrayList<>(way.steps);
                steps.add(step);
                queue.add(new Way(to, steps));
            });
        }
        return null;
    }

    public static List<Step> solution() {
        return solution(START);
    }

    /** Every state somebody can get into. */
    static Map<State, Set<State>> all() {
        Map<State, Set<State>> out = new HashMap<>();
        ArrayDeque<State> queue = new ArrayDeque<>(List.of(START));
        while (!queue.isEmpty()) {
            State s = queue.poll();
            if (out.containsKey(s)) continue;
            out.put(s, new HashSet<>(next(s).values()));
            queue.addAll(out.get(s));
        }
        return out;
    }
}
