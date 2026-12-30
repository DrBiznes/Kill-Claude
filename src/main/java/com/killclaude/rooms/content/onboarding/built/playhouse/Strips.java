package com.killclaude.rooms.content.onboarding.built.playhouse;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The puzzle under the stage by itself: strips of a painted hill on counterweights. A rope pulls its own strip up by one and lets the one
 * two further on down by one. All of them level is solved. Pulling every rope once changes nothing, so there is always a way back.
 */
public final class Strips {
    public static final int COUNT = 5;
    /** How far a strip goes up or down from where it belongs. */
    static final int MOST = 2;

    private final int[] at;

    Strips(int... at) {
        this.at = at.clone();
    }

    int at(int strip) {
        return at[strip];
    }

    /** The strip a rope lets down. */
    static int down(int rope) {
        return (rope + 2) % COUNT;
    }

    /** @return false if one of the two is at its end already */
    boolean pull(int rope) {
        if (at[rope] >= MOST || at[down(rope)] <= -MOST) return false;
        at[rope]++;
        at[down(rope)]--;
        return true;
    }

    boolean solved() {
        return Arrays.stream(at).allMatch(a -> a == 0);
    }

    /** The fewest pulls that solve it from here, or null. */
    public List<Integer> solution() {
        record Step(int[] at, List<Integer> way) {}
        Map<String, Boolean> seen = new HashMap<>();
        ArrayDeque<Step> queue = new ArrayDeque<>();
        queue.add(new Step(at, List.of()));
        while (!queue.isEmpty()) {
            Step step = queue.poll();
            if (new Strips(step.at).solved()) return step.way;
            for (int rope = 0; rope < COUNT; rope++) {
                Strips next = new Strips(step.at);
                if (!next.pull(rope) || seen.put(Arrays.toString(next.at), true) != null) continue;
                List<Integer> way = new ArrayList<>(step.way);
                way.add(rope);
                queue.add(new Step(next.at, way));
            }
        }
        return null;
    }
}
