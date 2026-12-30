package com.killclaude.rooms.content.cold_storage.built.ice_hotel;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The puzzle of The Ice Hotel's ballroom, by itself (docs/layers/cold_storage/README.md §4b): two square rails under the ceiling with four
 * places each, which share the one in the middle. A crank moves everything on its rail on by one place. Three chandeliers hang there, and each
 * belongs over the rim of its own colour; whatever goes through the middle takes along what was already right.
 *
 * <pre>
 * 0 1 .
 * 3 2 4
 * . 6 5
 * </pre>
 */
public final class HotelRings {
    /** Clockwise, as seen from below looking north. */
    static final int[][] RAILS = {{0, 1, 2, 3}, {2, 4, 5, 6}};
    public static final int PLACES = 7;
    /** Where the rose, the golden and the blue one belong, and where they hang at first. */
    static final List<Integer> GOAL = List.of(1, 4, 6), START = List.of(6, 0, 5);

    private int[] at = START.stream().mapToInt(i -> i).toArray();

    int at(int chandelier) {
        return at[chandelier];
    }

    boolean fits(int chandelier) {
        return at[chandelier] == GOAL.get(chandelier);
    }

    boolean solved() {
        return fits(0) && fits(1) && fits(2);
    }

    void turn(int rail) {
        at = turned(at, rail);
    }

    private static int[] turned(int[] at, int rail) {
        int[] out = at.clone();
        for (int c = 0; c < out.length; c++) {
            for (int i = 0; i < 4; i++) if (at[c] == RAILS[rail][i]) out[c] = RAILS[rail][(i + 1) % 4];
        }
        return out;
    }

    /** The shortest way from here, as rails to turn: what a robot does, and how long a perfect player takes. */
    public List<Integer> solution() {
        Map<List<Integer>, List<Integer>> way = new HashMap<>();
        ArrayDeque<int[]> queue = new ArrayDeque<>(List.of(at));
        way.put(key(at), List.of());
        while (!queue.isEmpty()) {
            int[] here = queue.poll();
            List<Integer> so = way.get(key(here));
            if (key(here).equals(GOAL)) return so;
            for (int rail = 0; rail < RAILS.length; rail++) {
                int[] next = turned(here, rail);
                if (way.containsKey(key(next))) continue;
                List<Integer> then = new java.util.ArrayList<>(so);
                then.add(rail);
                way.put(key(next), then);
                queue.add(next);
            }
        }
        throw new IllegalStateException("no way from " + key(at));
    }

    private static List<Integer> key(int[] at) {
        return Arrays.stream(at).boxed().toList();
    }
}
