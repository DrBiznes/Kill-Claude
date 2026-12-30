package com.killclaude.rooms.content.onboarding.built.playhouse;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The game under the stage by itself: gray megaphones come up in five windows, take a breath and shout. Each window has a shutter on a rope
 * that falls fast and stays down only a moment, so it has to be pulled during the breath. A shout into a shutter lights a footlight, a shout
 * that gets out puts one out. Three rounds: slow, quick, and two at a time. A footlight won in an earlier round stays lit.
 */
public final class Hecklers {
    public static final int WINDOWS = 5, LAMPS = 7;
    /** How far a shutter hangs over its window, how long it stays down, and how long a heckler takes to come up and to go. */
    static final int HANGS = 4, HOLDS = 50, RISES = 10, GOES = 16;
    private static final int UP_AGAIN = HANGS * 2, PAUSE = 24, SECOND = 14;
    /** The footlights that end each round. */
    private static final int[] ROUNDS = {2, 4, LAMPS};
    /** For each round: the shortest and the longest wait before the breath, and the breath. The last two are as long as The Prompter's. */
    private static final int[][] PACE = {{14, 30, 40}, {12, 26, 32}, {12, 22, 32}};

    public enum Does { RISES, WAITS, BREATHES, HIT, SHOUTED }

    public enum Heard { UP, BREATH, HIT, MISS, ROUND, WON }

    public record Event(Heard what, int window) {}

    /** One megaphone. {@code ticks} is how long it has done what it does. */
    public static final class Heckler {
        final int window, waits, breath;
        Does does = Does.RISES;
        int ticks;

        Heckler(int window, int waits, int breath) {
            this.window = window;
            this.waits = waits;
            this.breath = breath;
        }
    }

    private final Random random;
    private final List<Heckler> up = new ArrayList<>();
    /** For each shutter, the ticks since it was pulled; -1 while it hangs. */
    private final int[] pulled = {-1, -1, -1, -1, -1};
    private int lamps, pause = PAUSE, second = -1;

    Hecklers(long seed, boolean won) {
        random = new Random(seed);
        if (won) lamps = LAMPS;
    }

    public boolean won() {
        return lamps >= LAMPS;
    }

    public int lamps() {
        return lamps;
    }

    /** 0, 1 or 2. */
    int round() {
        for (int i = 0; i < ROUNDS.length; i++) if (lamps < ROUNDS[i]) return i;
        return ROUNDS.length - 1;
    }

    List<Heckler> up() {
        return up;
    }

    /** How many rows a shutter is over its window: 0 is shut. */
    int high(int window) {
        int t = pulled[window];
        if (t < 0) return HANGS;
        if (t < HANGS) return HANGS - t;
        if (t < HANGS + HOLDS) return 0;
        return Math.min(HANGS, (t - HANGS - HOLDS) / 2 + 1);
    }

    /** @return false while it is on its way or down */
    boolean pull(int window) {
        if (pulled[window] >= 0) return false;
        pulled[window] = 0;
        return true;
    }

    /** The window of a heckler that takes its breath behind an open shutter, or -1. For the robot and the hints. */
    public int breathing() {
        for (Heckler h : up) if (h.does == Does.BREATHES && pulled[h.window] < 0) return h.window;
        return -1;
    }

    /** The window somebody should watch now, or -1. */
    public int watch() {
        return up.isEmpty() ? -1 : up.getFirst().window;
    }

    /** @param audience whether anybody is there to play. Without one the hecklers stay away */
    List<Event> tick(boolean audience) {
        List<Event> heard = new ArrayList<>();
        for (int i = 0; i < WINDOWS; i++) if (pulled[i] >= 0 && ++pulled[i] >= HANGS + HOLDS + UP_AGAIN) pulled[i] = -1;
        if (won()) return heard;
        if (!audience) {
            up.clear();
            second = -1;
            pause = PAUSE;
            return heard;
        }
        for (Heckler h : List.copyOf(up)) step(h, heard);
        if (won()) {
            up.clear();
            return heard;
        }
        if (second >= 0 && --second < 0) come(heard);
        if (!up.isEmpty() || second >= 0) return heard;
        if (--pause > 0) return heard;
        pause = PAUSE;
        come(heard);
        if (round() == 2) second = SECOND;
        return heard;
    }

    private void step(Heckler h, List<Event> heard) {
        h.ticks++;
        switch (h.does) {
            case RISES -> {
                if (h.ticks >= RISES) turn(h, Does.WAITS);
            }
            case WAITS -> {
                if (h.ticks < h.waits) return;
                turn(h, Does.BREATHES);
                heard.add(new Event(Heard.BREATH, h.window));
            }
            case BREATHES -> {
                if (h.ticks < h.breath) return;
                boolean back = high(h.window) == 0;
                turn(h, back ? Does.HIT : Does.SHOUTED);
                heard.add(new Event(back ? Heard.HIT : Heard.MISS, h.window));
                int round = round(), floor = round == 0 ? 0 : ROUNDS[round - 1];
                lamps = back ? lamps + 1 : Math.max(floor, lamps - 1);
                if (won()) heard.add(new Event(Heard.WON, h.window));
                else if (round() != round) heard.add(new Event(Heard.ROUND, round()));
            }
            default -> {
                if (h.ticks >= GOES) up.remove(h);
            }
        }
    }

    private static void turn(Heckler h, Does does) {
        h.does = does;
        h.ticks = 0;
    }

    /** Into a window whose shutter hangs and where nobody is. The second of two stays near the first, for somebody who plays alone. */
    private void come(List<Event> heard) {
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < WINDOWS; i++) {
            int window = i;
            boolean near = up.isEmpty() || Math.abs(up.getFirst().window - i) <= 2;
            if (pulled[i] < 0 && near && up.stream().noneMatch(h -> h.window == window)) free.add(i);
        }
        if (free.isEmpty()) {
            if (up.isEmpty()) pause = 1;
            return;
        }
        int[] pace = PACE[round()];
        Heckler h = new Heckler(free.get(random.nextInt(free.size())), pace[0] + random.nextInt(pace[1] - pace[0] + 1), pace[2]);
        up.add(h);
        heard.add(new Event(Heard.UP, h.window));
    }
}
