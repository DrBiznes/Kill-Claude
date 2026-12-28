package com.killclaude.rooms.content.cold_storage;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.jetbrains.annotations.Nullable;

/**
 * The rules of Thaw's pools without a world round them, so that a test can look for the shortest solution.
 *
 * <p>A pool is a grid of cells two blocks wide. Water in it stands at any height from 0 to {@link #high}; frozen, its surface is a floor.
 * A load that is pushed on ice slides until something stops it: a side of the pool, a rock, another load, or snow, which has grip.
 * When the water comes back a barrel floats and a weight sinks.
 */
public final class PoolMap {
    /** @param h how high its ground stands over the bottom, in blocks */
    public record Cell(int h, boolean grip, boolean plate, int zone) {}

    /** Where a load is. {@code z} is the height of its foot, or {@link #AFLOAT} on water that is still moving. */
    public record Load(int col, int row, int z) {}

    /** @param frozen the zone that is ice, or -1 while the only one is water */
    public record State(int frozen, int level, List<Load> loads) {}

    public static final int AFLOAT = -1;
    /** Higher than anybody pushes from. */
    private static final int ROCK = 2;

    public final int cols, rows, high, zones;
    private final Cell[][] cells;
    /** By load: whether it floats, and where it starts. */
    public final List<Boolean> floats = new ArrayList<>();
    public final List<int[]> starts = new ArrayList<>();
    /** Each plate, and whether a barrel or a weight belongs on it. */
    public final List<int[]> plates = new ArrayList<>();
    public final List<Boolean> plateFloats = new ArrayList<>();

    /**
     * @param split rows from here on are the first zone, those before it the second; 0 for a pool with one zone
     * @param map   one string for each row, the far one first, two letters a cell: {@code ##} the side of the pool, {@code ^^} a rock,
     *              {@code 0.} ground at that height, {@code 3s} the same with snow, {@code b3} a plate for a barrel, {@code w0} one for a weight, {@code B.} and {@code W.} the loads
     */
    public PoolMap(int high, int split, String... map) {
        this.high = high;
        this.zones = split > 0 ? 2 : 1;
        this.rows = map.length;
        this.cols = map[0].split(" ").length;
        this.cells = new Cell[rows][cols];
        for (int r = 0; r < rows; r++) {
            String[] line = map[r].split(" ");
            for (int c = 0; c < cols; c++) {
                char a = line[c].charAt(0), b = line[c].charAt(1);
                int zone = r >= split ? 0 : 1;
                switch (a) {
                    case '#' -> cells[r][c] = new Cell(high + 1, true, false, zone);
                    case '^' -> cells[r][c] = new Cell(high + ROCK, true, false, zone);
                    case 'b', 'w' -> {
                        cells[r][c] = new Cell(b - '0', b != '0', true, zone);
                        plates.add(new int[] {c, r});
                        plateFloats.add(a == 'b');
                    }
                    case 'B', 'W' -> {
                        cells[r][c] = new Cell(0, false, false, zone);
                        floats.add(a == 'B');
                        starts.add(new int[] {c, r});
                    }
                    default -> cells[r][c] = new Cell(a - '0', b == 's', false, zone);
                }
            }
        }
    }

    public Cell cell(int col, int row) {
        return cells[row][col];
    }

    private boolean outside(int col, int row) {
        return col < 0 || row < 0 || col >= cols || row >= rows;
    }

    /** Whether this cell is part of the pool: water can stand on it. */
    public boolean wet(int col, int row) {
        return !outside(col, row) && cells[row][col].h <= high;
    }

    public State start() {
        List<Load> loads = new ArrayList<>();
        for (int[] at : starts) loads.add(new Load(at[0], at[1], high));
        return new State(0, high, List.copyOf(loads));
    }

    /** Where a load's foot is with the water at this height. A barrel comes down on a weight that lies under it. */
    public int rests(List<Load> loads, int load, int level) {
        int col = loads.get(load).col, row = loads.get(load).row, ground = cells[row][col].h;
        for (int i = 0; i < loads.size(); i++) if (floats.get(load) && !floats.get(i) && loads.get(i).col == col && loads.get(i).row == row) ground = cells[row][col].h + 2;
        return floats.get(load) ? Math.max(level, ground) : ground;
    }

    /** The other zone, or the same one again, freezes at this height. What it is about to let go of has been afloat until then. */
    public State freeze(State s, int zone, int level) {
        List<Load> out = new ArrayList<>();
        for (int i = 0; i < s.loads.size(); i++) {
            Load l = s.loads.get(i);
            Cell on = cells[l.row][l.col];
            int z = zones == 1 || on.zone == zone ? rests(s.loads, i, level) : floats.get(i) && on.h < high ? AFLOAT : on.h;
            out.add(new Load(l.col, l.row, z));
        }
        return new State(zone, level, List.copyOf(out));
    }

    private @Nullable Load overlaps(State s, int self, int col, int row) {
        for (int i = 0; i < s.loads.size(); i++) {
            Load l = s.loads.get(i);
            if (i != self && l.col == col && l.row == row && (l.z == AFLOAT || Math.abs(l.z - s.level) < 2)) return l;
        }
        return null;
    }

    /** Whether this load lies on the ice, or on ground as high as the ice, and so can be pushed at all. */
    public boolean loose(State s, int load) {
        Load l = s.loads.get(load);
        return cells[l.row][l.col].zone == s.frozen && l.z == s.level;
    }

    /** Whether somebody can get at the side they have to push. */
    public boolean behind(State s, int load, int dx, int dz) {
        Load l = s.loads.get(load);
        int c = l.col - dx, r = l.row - dz;
        if (outside(c, r)) return s.level == high;
        return cells[r][c].h <= s.level + 1 && overlaps(s, load, c, r) == null;
    }

    /** Pushes a load. @return the same state if it does not move */
    public State push(State s, int load, int dx, int dz) {
        if (!loose(s, load)) return s;
        Load l = s.loads.get(load);
        int c = l.col, r = l.row, z = l.z;
        while (true) {
            int nc = c + dx, nr = r + dz;
            if (outside(nc, nr) || cells[nr][nc].h > s.level || overlaps(s, load, nc, nr) != null) break;
            c = nc;
            r = nr;
            Cell on = cells[r][c];
            if (on.zone != s.frozen) {
                z = floats.get(load) && on.h < high ? AFLOAT : on.h;
                break;
            }
            if (on.h == s.level && on.grip) break;
        }
        if (c == l.col && r == l.row) return s;
        List<Load> out = new ArrayList<>(s.loads);
        out.set(load, new Load(c, r, z));
        return new State(s.frozen, s.level, List.copyOf(out));
    }

    /** Whether this plate is held down now, or will be as soon as the water under what floats over it has run out. */
    public boolean down(State s, int plate) {
        int[] at = plates.get(plate);
        for (int i = 0; i < s.loads.size(); i++) {
            Load l = s.loads.get(i);
            if (l.col == at[0] && l.row == at[1] && floats.get(i).equals(plateFloats.get(plate)) && (l.z == AFLOAT || l.z == cells[l.row][l.col].h)) return true;
        }
        return false;
    }

    public boolean solved(State s) {
        for (int i = 0; i < plates.size(); i++) if (!down(s, i)) return false;
        return true;
    }

    /** One thing a player does: freezes a zone at a height, or pushes a load. */
    public record Step(int load, int dx, int dz, int zone, int level) {
        public boolean isPush() {
            return load >= 0;
        }
    }

    private static final int[][] WAYS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /**
     * The shortest solution, or null if there is none.
     *
     * @param levels the only heights the player freezes at, besides letting it run dry; null for all
     */
    public @Nullable List<Step> solve(int @Nullable [] levels) {
        record From(State before, Step step) {}
        Map<State, From> seen = new HashMap<>();
        ArrayDeque<State> queue = new ArrayDeque<>();
        State first = start();
        seen.put(first, new From(null, null));
        queue.add(first);
        while (!queue.isEmpty()) {
            State s = queue.poll();
            if (solved(s)) {
                ArrayDeque<Step> out = new ArrayDeque<>();
                for (From f = seen.get(s); f.before != null; f = seen.get(f.before)) out.addFirst(f.step);
                return List.copyOf(out);
            }
            int zone = zones == 1 ? 0 : 1 - s.frozen;
            for (int level = 0; level <= high; level++) {
                int at = level;
                if (level > 0 && levels != null && Arrays.stream(levels).noneMatch(l -> l == at)) continue;
                State next = freeze(s, zone, level);
                if (seen.putIfAbsent(next, new From(s, new Step(-1, 0, 0, zone, level))) == null) queue.add(next);
            }
            for (int i = 0; i < s.loads.size(); i++) {
                for (int[] way : WAYS) {
                    if (!loose(s, i) || !behind(s, i, way[0], way[1])) continue;
                    State next = push(s, i, way[0], way[1]);
                    if (seen.putIfAbsent(next, new From(s, new Step(i, way[0], way[1], 0, 0))) == null) queue.add(next);
                }
            }
        }
        return null;
    }
}
