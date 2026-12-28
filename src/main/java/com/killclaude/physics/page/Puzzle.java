package com.killclaude.physics.page;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/**
 * A page room on paper: a book of two pages, six by six cells each, with one leaf between them. The room in the world only shows what this
 * says, so what {@link #solve} finds can be played (docs/layers/fine_print/README.md §4c, and page_rooms.py beside it).
 *
 * @param eastDoor the rim the way out is on
 * @param walls    what stands up out of a page and lets nothing by
 */
public record Puzzle(String name, boolean eastDoor, Set<Spot> walls, List<Spot> parcels, Set<Spot> plates) {
    public static final int SIZE = 6;
    /** The four sides there are: under the leaf in the west, the leaf's front and its back, and under it in the east. */
    public static final int WEST = 0, FRONT = 1, BACK = 2, EAST = 3;

    /** A cell: which side, how many cells out from the hinge, how many from the north. {@code out} is {@link #SIZE} on the rim. */
    public record Spot(int side, int out, int along) {
        boolean inside() {
            return out >= 0 && out < SIZE && along >= 0 && along < SIZE;
        }

        Spot by(int out, int along) {
            return new Spot(side, this.out + out, this.along + along);
        }
    }

    /** How a room stands: whether the leaf lies in the west, and where the parcels are. */
    public record State(boolean over, Set<Spot> parcels) {}

    public enum Kind {
        /** Click the parcel at {@code at} from the other side of {@code out} and {@code along}. */
        SHOVE,
        /** Turn the page while you stand on it at {@code at}. */
        RIDE,
        /** Turn it and stay on your side: from the rim if {@code at} is one, or set on top of it. */
        STAY
    }

    public record Step(Kind kind, Spot at, int out, int along) {}

    /** The first version's rooms. Six rows from north to south, "west|east" while the leaf lies in the east, then the same after it is turned. */
    public static final List<Puzzle> ALL = List.of(
            read("One leaf, one parcel", true, """
                    ......|......
                    ......|......
                    ....#.|......
                    .##.#.|......
                    ....#.|.....C
                    ......|...###
                    ......|......
                    ......|......
                    .o....|....##
                    ......|......
                    ..##..|......
                    ......|......"""),
            read("The long way round", true, """
                    ###...|......
                    ......|......
                    ......|......
                    ......|..C.#.
                    ..#...|#####.
                    ..#...|....#.
                    ......|......
                    ......|...###
                    ##....|......
                    ......|......
                    .####.|......
                    ..o...|......"""),
            read("Two parcels", false, """
                    #.....|......
                    #..C..|......
                    ###..o|....#o
                    #.....|....##
                    ......|..C.#.
                    ......|..#.#.
                    ......|......
                    ......|......
                    ......|......
                    ..####|......
                    ...#..|###...
                    ...#..|......"""));

    private static Puzzle read(String name, boolean eastDoor, String drawing) {
        Set<Spot> walls = new HashSet<>(), plates = new HashSet<>();
        List<Spot> parcels = new ArrayList<>();
        String[] rows = drawing.split("\n");
        for (int row = 0; row < rows.length; row++) {
            String[] pages = rows[row].split("\\|");
            for (int page = 0; page < 2; page++) {
                for (int i = 0; i < SIZE; i++) {
                    Spot spot = new Spot(row / SIZE * 2 + page, page == 0 ? SIZE - 1 - i : i, row % SIZE);
                    switch (pages[page].charAt(i)) {
                        case '#' -> walls.add(spot);
                        case 'C' -> parcels.add(spot);
                        case 'o' -> plates.add(spot);
                        default -> { }
                    }
                }
            }
        }
        return new Puzzle(name, eastDoor, walls, parcels, plates);
    }

    public State start() {
        return new State(false, Set.copyOf(parcels));
    }

    /** The side that is up in the east or in the west. */
    public static int up(boolean over, boolean east) {
        return over ? east ? EAST : BACK : east ? FRONT : WEST;
    }

    /** Where a spot is after the page has turned: the leaf has a front and a back, and what is under it stays. */
    public static Spot turned(Spot spot) {
        return switch (spot.side) {
            case FRONT -> new Spot(BACK, spot.out, spot.along);
            case BACK -> new Spot(FRONT, spot.out, spot.along);
            default -> spot;
        };
    }

    /** After a shove, or null if the parcel can't go there. */
    public @Nullable State shove(State state, Spot parcel, int out, int along) {
        Spot to = parcel.by(out, along);
        if (!to.inside() || walls.contains(to) || state.parcels.contains(to) || !state.parcels.contains(parcel)) return null;
        Set<Spot> parcels = new HashSet<>(state.parcels);
        parcels.remove(parcel);
        parcels.add(to);
        return new State(state.over, parcels);
    }

    /** The parcels that keep the page from turning, because they would land in a wall. */
    public List<Spot> stops(State state) {
        return state.parcels.stream().filter(spot -> walls.contains(turned(spot)) && !turned(spot).equals(spot)).toList();
    }

    public State turn(State state) {
        Set<Spot> parcels = new HashSet<>();
        for (Spot spot : state.parcels) parcels.add(turned(spot));
        return new State(!state.over, parcels);
    }

    public boolean open(State state) {
        return state.parcels.containsAll(plates);
    }

    /** Everywhere somebody can walk to from here, on this page and on the rim beside it. */
    public Set<Spot> reach(State state, Spot from) {
        Set<Spot> seen = new HashSet<>(Set.of(from));
        ArrayDeque<Spot> todo = new ArrayDeque<>(seen);
        while (!todo.isEmpty()) {
            Spot at = todo.poll();
            for (int[] way : WAYS) {
                Spot to = at.by(way[0], way[1]);
                boolean rim = to.out == SIZE && to.along >= 0 && to.along < SIZE;
                if ((rim || to.inside()) && !walls.contains(to) && !state.parcels.contains(to) && seen.add(to)) todo.add(to);
            }
        }
        return seen;
    }

    private static final int[][] WAYS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private record Place(State state, Set<Spot> reach) {}

    private record Came(@Nullable Place from, @Nullable Step step) {}

    /**
     * The fewest steps from here to the open door, or null if there are none. Somebody in the air is taken to land where they stood,
     * mirrored. Steering makes no room shorter: checked with the script beside the brief.
     */
    public @Nullable List<Step> solve(State state, Spot at) {
        Map<Place, Came> came = new LinkedHashMap<>();
        ArrayDeque<Place> todo = new ArrayDeque<>();
        Place first = new Place(state, reach(state, at));
        came.put(first, new Came(null, null));
        todo.add(first);
        while (!todo.isEmpty()) {
            Place here = todo.poll();
            Spot any = here.reach.iterator().next();
            boolean over = here.state.over, east = any.side == up(over, true);
            if (east == eastDoor && open(here.state) && here.reach.contains(new Spot(any.side, SIZE, 2))) {
                List<Step> steps = new ArrayList<>();
                for (Came back = came.get(here); back.from != null; back = came.get(back.from)) steps.add(back.step);
                Collections.reverse(steps);
                return steps;
            }
            Map<Place, Step> next = new HashMap<>();
            for (Spot parcel : here.state.parcels) {
                if (parcel.side != any.side) continue;
                for (int[] way : WAYS) {
                    State after = here.reach.contains(parcel.by(-way[0], -way[1])) ? shove(here.state, parcel, way[0], way[1]) : null;
                    if (after != null) next.putIfAbsent(new Place(after, reach(after, parcel)), new Step(Kind.SHOVE, parcel, way[0], way[1]));
                }
            }
            if (stops(here.state).isEmpty()) {
                State after = turn(here.state);
                boolean onLeaf = east != over;
                int stays = up(after.over, east), lands = onLeaf ? up(after.over, !east) : stays;
                for (Spot spot : here.reach) {
                    Spot to = spot.out == SIZE ? new Spot(stays, SIZE, spot.along) : new Spot(lands, spot.out, spot.along);
                    if (walls.contains(to) || after.parcels.contains(to)) continue;
                    next.putIfAbsent(new Place(after, reach(after, to)), new Step(spot.out < SIZE && onLeaf ? Kind.RIDE : Kind.STAY, spot, 0, 0));
                }
            }
            next.forEach((place, step) -> {
                if (came.putIfAbsent(place, new Came(here, step)) == null) todo.add(place);
            });
        }
        return null;
    }

    /** The same from the way in, on the east rim. */
    public @Nullable List<Step> solve() {
        return solve(start(), new Spot(FRONT, SIZE, SIZE - 1));
    }
}
