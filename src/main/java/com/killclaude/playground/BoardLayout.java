package com.killclaude.playground;

import com.killclaude.world.Playground;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Decides where every board stands. A board is a wall with its buttons two blocks apart, a sign over each, in one to
 * {@value #MAX_ROWS} rows. Boards of a district stand side by side with a gap; one that doesn't fit gets more rows, then
 * goes to the next line, and if there is no room at all it is a {@link #problems problem} that a game test reports.
 */
public final class BoardLayout {
    static final int MAX_ROWS = 3;
    /** Between two boards on one line. */
    private static final int GAP = 2;
    /** The wall, the command blocks behind it, and the back. */
    static final int THICK = 3;
    /** Kept clear in front of a board, signs included. */
    static final int STANDING_ROOM = 3;

    private static final int Y = Playground.GROUND_Y;
    // The streets, one after the other to the south: boards along the south side of each, from west to east.
    private static final int STREET_X0 = -60, STREET_X1 = 110, STREET_Z = 76, PLOT_GAP = 6;
    /** From the back of one row of plots to the boards of the next. */
    private static final int STREET_GAP = 16;
    /** The road in front of the boards. */
    static final int ROAD = 5;
    /** West of all streets, from one to the next. */
    static final int AVENUE_X0 = STREET_X0 - 7, AVENUE_X1 = STREET_X0 - 4;

    /**
     * One road with boards along it. A district with many boards has more than one.
     *
     * @param z     the wall behind the signs
     * @param first whether the district begins here
     */
    public record Street(District district, int z, int x1, boolean first) {
        BoundingBox road() {
            return new BoundingBox(AVENUE_X0, Y, z - ROAD, x1, Y, z - 1);
        }

        /** By the first board, looking down the street. */
        Vec3 arrive() {
            return new Vec3(STREET_X0 - 2, Playground.STAND_Y, z - ROAD + 0.5);
        }
    }

    /** @param command the block that does the work, behind the wall the button is on */
    public record PlacedButton(String board, StationButton button, String command, BlockPos buttonPos, BlockPos commandBlock, BlockPos signPos) {
        public String key() {
            return board + "/" + button.id();
        }
    }

    /**
     * @param first ground block under the board's left end, as you read it
     * @param along left to right
     * @param facing where the signs look
     */
    public record Board(Station station, BlockPos first, Direction along, Direction facing, int columns, int rows, List<PlacedButton> buttons,
            @Nullable Plot plot) {
        int width() {
            return columns * 2 + 1;
        }

        /** Highest block of the wall. */
        int top() {
            return Y + rows * 2 + 1;
        }

        /** Everything the board is made of. */
        public BoundingBox walls() {
            return BoundingBox.fromCorners(first, first.relative(along, width() - 1).relative(facing.getOpposite(), THICK - 1).atY(top()));
        }

        /** The board and where you stand to use it. Nothing else may be in here. */
        public BoundingBox claimed() {
            return BoundingBox.fromCorners(first.above().relative(facing, STANDING_ROOM), first.relative(along, width() - 1).relative(facing.getOpposite(), THICK - 1).atY(top() + 3));
        }
    }

    private final List<Board> boards = new ArrayList<>();
    private final List<Street> streets = new ArrayList<>();
    private final List<String> problems = new ArrayList<>();

    private BoardLayout() {}

    public List<Board> boards() {
        return boards;
    }

    public List<Street> streets() {
        return streets;
    }

    public List<String> problems() {
        return problems;
    }

    public List<PlacedButton> buttons() {
        return boards.stream().flatMap(b -> b.buttons().stream()).toList();
    }

    public static BoardLayout of(List<Station> stations) {
        BoardLayout layout = new BoardLayout();
        int z = STREET_Z;
        for (District district : District.values()) {
            List<Station> here = stations.stream().filter(s -> s.district() == district).toList();
            if (district.street()) z = layout.street(district, here, z);
            else layout.lines(district, here);
        }
        return layout;
    }

    private void lines(District district, List<Station> stations) {
        int[] used = new int[district.lines.size()];
        for (Station station : stations) {
            List<StationButton> buttons = station.buttons();
            if (!fit(district, station, buttons, used)) {
                problems.add("no room for the board " + station.id() + " (" + buttons.size() + " buttons) in " + district
                        + ": give the district another line, or move the board to another one");
            }
        }
    }

    private boolean fit(District district, Station station, List<StationButton> buttons, int[] used) {
        for (int rows = rows(station, buttons.size()); rows <= MAX_ROWS; rows++) {
            int width = columns(buttons.size(), rows) * 2 + 1;
            for (int i = 0; i < used.length; i++) {
                District.Line line = district.lines.get(i);
                int start = used[i] == 0 ? 0 : used[i] + GAP;
                if (start + width > line.length()) continue;
                used[i] = start + width;
                boards.add(board(station, buttons, line.ground(start), line.along(), line.facing(), rows, null));
                return true;
            }
        }
        return false;
    }

    /**
     * Boards face north, plots lie behind them; a full row starts another street further south.
     *
     * @return where the next district's street can be
     */
    private int street(District district, List<Station> stations, int z) {
        if (stations.isEmpty()) return z;
        int x = STREET_X0, deepest = 0;
        boolean begins = true;
        for (Station station : stations) {
            List<StationButton> buttons = station.buttons();
            Vec3i size = station.ground();
            int rows = rows(station, buttons.size()), board = columns(buttons.size(), rows) * 2 + 1;
            int width = Math.max(board, size == null ? 0 : size.getX());
            if (x > STREET_X0 && x + width - 1 > STREET_X1) {
                streets.add(new Street(district, z, x - PLOT_GAP, begins));
                begins = false;
                x = STREET_X0;
                z += deepest + STREET_GAP;
                deepest = 0;
            }
            Plot plot = size == null ? null : new Plot(new BlockPos(x + (width - size.getX()) / 2, Y + 1, z + THICK + 1), size);
            // Facing north you read from east to west.
            BlockPos first = new BlockPos(x + (width - board) / 2 + board - 1, Y, z);
            boards.add(board(station, buttons, first, Direction.WEST, Direction.NORTH, rows, plot));
            x += width + PLOT_GAP;
            deepest = Math.max(deepest, THICK + 1 + (size == null ? 0 : size.getZ()));
        }
        streets.add(new Street(district, z, x - PLOT_GAP, begins));
        return z + deepest + STREET_GAP;
    }

    private static int rows(Station station, int buttons) {
        if (station.rows() > 0) return Math.min(station.rows(), MAX_ROWS);
        return buttons <= 4 ? 1 : buttons <= 16 ? 2 : 3;
    }

    private static int columns(int buttons, int rows) {
        return Math.max(1, (buttons + rows - 1) / rows);
    }

    private static Board board(Station station, List<StationButton> buttons, BlockPos first, Direction along, Direction facing, int rows, @Nullable Plot plot) {
        int columns = columns(buttons.size(), rows);
        List<PlacedButton> placed = new ArrayList<>();
        for (int i = 0; i < buttons.size(); i++) {
            StationButton button = buttons.get(i);
            // The first button is at the top left. A single row is at eye height.
            int row = i / columns, up = rows == 1 ? 2 : 1 + 2 * (rows - 1 - row);
            BlockPos wall = first.relative(along, 1 + 2 * (i % columns)).above(up);
            placed.add(new PlacedButton(station.id(), button, button.commandFor(station), wall.relative(facing), wall.relative(facing.getOpposite()),
                    wall.above().relative(facing)));
        }
        return new Board(station, first, along, facing, columns, rows, List.copyOf(placed), plot);
    }

    /** The whole of the ground the playground uses, boards and plots included. */
    BoundingBox extent(BoundingBox fixed) {
        List<BoundingBox> all = new ArrayList<>(List.of(fixed));
        for (Board board : boards) {
            all.add(board.claimed());
            if (board.plot() != null) all.add(board.plot().box());
        }
        for (Street street : streets) all.add(street.road());
        return BoundingBox.encapsulatingBoxes(all).orElseThrow();
    }

    /** Anything that stands in anything else, words that don't fit their sign, and ids used twice. Empty is good. */
    public List<String> check(List<BoundingBox> taken) {
        List<String> out = new ArrayList<>(problems);
        for (int i = 0; i < boards.size(); i++) {
            Board a = boards.get(i);
            String name = a.station().id();
            if (!name.matches("[a-z0-9_]+")) out.add(name + ": a station's id is lower case letters, digits and _");
            for (int j = 0; j < i; j++) {
                Board b = boards.get(j);
                if (name.equals(b.station().id())) out.add(name + ": two stations have this id");
                if (a.claimed().intersects(b.walls()) || a.walls().intersects(b.claimed())) out.add(name + " and " + b.station().id() + " stand in each other's way");
                if (a.plot() != null && (a.plot().box().intersects(b.claimed()) || b.plot() != null && a.plot().box().intersects(b.plot().box()))) {
                    out.add("the plot of " + name + " runs into " + b.station().id());
                }
            }
            for (BoundingBox box : taken) if (a.claimed().intersects(box)) out.add(name + " stands in " + box);
            if (a.buttons().isEmpty()) out.add(name + ": no buttons");
            if (a.buttons().stream().map(b -> b.button().id()).distinct().count() < a.buttons().size()) out.add(name + ": two buttons with one id");
            for (PlacedButton b : a.buttons()) {
                List<String> label = Boards.wrap(b.button().label());
                if (label.size() > 2) out.add(b.key() + ": \"" + b.button().label() + "\" takes more than two lines");
                for (String line : label) if (line.length() > StationButton.LINE) out.add(b.key() + ": \"" + line + "\" is too long for a sign");
                if (b.button().subNow().length() > StationButton.LINE) out.add(b.key() + ": \"" + b.button().subNow() + "\" is too long for a sign");
                if (!b.button().id().matches("[a-z0-9_]+")) out.add(b.key() + ": a button's id is lower case letters, digits and _");
            }
        }
        return out;
    }
}
