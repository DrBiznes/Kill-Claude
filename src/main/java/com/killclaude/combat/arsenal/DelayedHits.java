package com.killclaude.combat.arsenal;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;

/**
 * A server-tick task queue for things that happen later: Echo repeats, burn ticks, fork-bomb stages,
 * fire walls, Snapshot. Tasks hold no world state of their own; each one re-checks its targets when
 * it runs. Cleared on server stop. Server thread only.
 */
public final class DelayedHits {
    private DelayedHits() {}

    private record Task(int every, int[] state, IntPredicate body) {}

    private static final List<Task> TASKS = new ArrayList<>();
    private static final List<Task> ADDED = new ArrayList<>();

    /** Runs {@code body} once, {@code delay} ticks from now. */
    public static void later(int delay, Runnable body) {
        repeat(Math.max(1, delay), 1, i -> {
            body.run();
            return true;
        });
    }

    /**
     * Runs {@code body(i)} every {@code every} ticks, {@code times} times (i = 0, 1, ...). The body returns
     * false to stop early. The first run is {@code every} ticks from now.
     */
    public static void repeat(int every, int times, IntPredicate body) {
        // state[0] = ticks until next run, state[1] = runs done, state[2] = runs allowed
        ADDED.add(new Task(Math.max(1, every), new int[] {Math.max(1, every), 0, times}, body));
    }

    static void tick() {
        if (!ADDED.isEmpty()) {
            TASKS.addAll(ADDED);
            ADDED.clear();
        }
        TASKS.removeIf(t -> {
            if (--t.state[0] > 0) return false;
            boolean go = t.body.test(t.state[1]);
            t.state[1]++;
            t.state[0] = t.every;
            return !go || t.state[1] >= t.state[2];
        });
    }

    static void clear() {
        TASKS.clear();
        ADDED.clear();
    }
}
