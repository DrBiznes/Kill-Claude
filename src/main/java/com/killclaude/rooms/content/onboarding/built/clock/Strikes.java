package com.killclaude.rooms.content.onboarding.built.clock;

import java.util.ArrayList;
import java.util.List;

/**
 * The Clock Tower's puzzle by itself: bells in a ring, each with a number. Ring one and it goes out, and the two hands leap that many bells on from it,
 * one each way. Next it has to be one of the two they point at. All bells out is solved; with both hands on dark bells everything lights up again.
 */
public final class Strikes {
    private final int[] numbers;
    private final boolean[] out;
    /** The bell rung last, or -1 while any may be the first. */
    private int last = -1;

    /** What a ring did. */
    enum Rung { NOTHING, ON, STUCK, SOLVED }

    Strikes(int... numbers) {
        this.numbers = numbers.clone();
        out = new boolean[numbers.length];
    }

    int size() {
        return numbers.length;
    }

    int number(int bell) {
        return numbers[bell];
    }

    boolean lit(int bell) {
        return !out[bell];
    }

    int last() {
        return last;
    }

    /** Where the hand that goes this way points after bell {@code from}: 1 is with the clock. */
    int from(int from, int way) {
        return Math.floorMod(from + way * numbers[from], numbers.length);
    }

    /** Whether it may be rung now. */
    boolean open(int bell) {
        return !out[bell] && (last < 0 || from(last, 1) == bell || from(last, -1) == bell);
    }

    Rung ring(int bell) {
        if (!open(bell)) return Rung.NOTHING;
        out[bell] = true;
        last = bell;
        boolean all = true, any = false;
        for (int i = 0; i < numbers.length; i++) {
            all &= out[i];
            any |= open(i);
        }
        return all ? Rung.SOLVED : any ? Rung.ON : Rung.STUCK;
    }

    Strikes copy() {
        Strikes next = new Strikes(numbers);
        System.arraycopy(out, 0, next.out, 0, out.length);
        next.last = last;
        return next;
    }

    void reset() {
        java.util.Arrays.fill(out, false);
        last = -1;
    }

    /** Every order that puts all of them out, from the start. */
    static List<List<Integer>> solutions(int... numbers) {
        List<List<Integer>> found = new ArrayList<>();
        for (int first = 0; first < numbers.length; first++) follow(new Strikes(numbers), first, new ArrayList<>(), found);
        return found;
    }

    private static void follow(Strikes at, int bell, List<Integer> way, List<List<Integer>> found) {
        Strikes next = new Strikes(at.numbers);
        System.arraycopy(at.out, 0, next.out, 0, at.out.length);
        next.last = at.last;
        Rung rung = next.ring(bell);
        way.add(bell);
        if (rung == Rung.SOLVED) found.add(List.copyOf(way));
        else if (rung == Rung.ON) for (int i = 0; i < at.numbers.length; i++) if (next.open(i)) follow(next, i, way, found);
        way.removeLast();
    }
}
