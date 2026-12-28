package com.killclaude.rooms.content.branches.wreck;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The puzzle of The Wreck's galley, by itself (docs/layers/cache/README.md §7a): a cannonball in a flat box on the bulkhead. It rolls the way
 * the ship leans, to the end, and never up. In a hole it is lost and a new one comes from the top; in the ring it opens the door.
 *
 * <p>From the red side to the green one the ship always comes over its keel, and then the ball falls a storey further: that is the whole trick.
 */
public final class BallMaze {
    /** With the keel down and port on the left. In the ship you look to the bow, so there it is the other way round. {@code #} wood, {@code x} a hole, {@code G} the ring. */
    static final String[] ROWS = {
            "...........",
            "###.##.###.",
            ".....x..#..",
            "##.#####..#",
            "...x#......",
            "#####.####.",
            ".......##..",
            "x#xxx#xxx#G"};
    static final int WIDE = ROWS[0].length(), HIGH = ROWS.length;
    private static final int START = 6;

    /** A cell, counted from the top left. */
    record Cell(int x, int y) {}

    /** What a roll does to the ball: every cell it comes through, the last one included. */
    record Run(List<Cell> cells) {
        Cell end() {
            return cells.getLast();
        }

        boolean lost() {
            return at(end().x, end().y) == 'x';
        }

        boolean home() {
            return at(end().x, end().y) == 'G';
        }
    }

    private Cell ball = new Cell(START, 0);

    static char at(int x, int y) {
        return x < 0 || y < 0 || x >= WIDE || y >= HIGH ? '#' : ROWS[y].charAt(x);
    }

    Cell ball() {
        return ball;
    }

    /** A new ball, dropped in while the ship lies on {@code side}. */
    Run fresh(Side side) {
        ball = new Cell(START, 0);
        return lean(side);
    }

    /** The ship lies on this side now. */
    Run lean(Side side) {
        Run run = roll(ball, side);
        ball = run.end();
        return run;
    }

    private static Run roll(Cell from, Side side) {
        List<Cell> cells = new ArrayList<>(List.of(from));
        int dx = side.step, dy = side == Side.KEEL ? 1 : 0;
        for (Cell at = from; ; ) {
            if (at(at.x, at.y) != '.') break;
            Cell next = new Cell(at.x + dx, at.y + dy);
            if (at(next.x, next.y) == '#') break;
            cells.add(next);
            at = next;
        }
        return new Run(cells);
    }

    /** The shortest way from here with the ship on {@code side}: -1 for a roll to port and 1 for one to starboard. */
    public List<Integer> solution(Side side) {
        record Now(Cell ball, Side side) {}
        Now start = new Now(ball, side);
        Map<Now, List<Integer>> way = new HashMap<>(Map.of(start, List.of()));
        ArrayDeque<Now> queue = new ArrayDeque<>(List.of(start));
        while (!queue.isEmpty()) {
            Now here = queue.poll();
            for (int go : new int[] {-1, 1}) {
                Side to = here.side.after(go);
                if (to == null) continue;
                Run run = roll(here.ball, to);
                List<Integer> so = new ArrayList<>(way.get(here));
                so.add(go);
                if (run.home()) return so;
                if (run.lost()) run = roll(new Cell(START, 0), to);
                Now next = new Now(run.end(), to);
                if (way.putIfAbsent(next, so) == null) queue.add(next);
            }
        }
        throw new IllegalStateException("no way from " + start);
    }
}
