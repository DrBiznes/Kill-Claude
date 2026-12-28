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
 * Every {@link Station} with its buttons, and where the ones with ground of their own stand: in rows south of the platforms,
 * each behind a road, with a gate at its north end.
 */
public final class BoardLayout {
    private static final int Y = Playground.GROUND_Y;
    private static final int ROW_X0 = -60, ROW_X1 = 110, ROW_Z = 76;
    /** Between two plots: room for a hedge and a tree. */
    static final int GAP = 7;
    /** The road, and from its edge to the gate and on to the plot. */
    static final int ROAD = 5, GATE = 2, DEEP = 3;
    /** From the back of a row to the next road. */
    private static final int BEHIND = 7;
    /** West of all rows, from one to the next. */
    static final int AVENUE_X0 = ROW_X0 - 7, AVENUE_X1 = ROW_X0 - 4;

    /** One road with plots along its south side. */
    public record Row(int z, int x1) {
        BoundingBox road() {
            return new BoundingBox(AVENUE_X0, Y, z, x1, Y, z + ROAD - 1);
        }
    }

    /** @param at eye height in front of the station's gate, or where its district begins. For whoever wants to look at it */
    public record PlacedButton(String board, StationButton button, String command, BlockPos at) {
        public String key() {
            return board + "/" + button.id();
        }

        public BlockPos buttonPos() {
            return at;
        }
    }

    /** @param front the ground block in the middle of its gate, or where its district begins */
    public record Board(Station station, BlockPos front, List<PlacedButton> buttons, @Nullable Plot plot) {
        /** Where you come from. */
        public Direction facing() {
            return Direction.NORTH;
        }

        /** Its ground and the road in front of its gate: here the menu opens on it. */
        boolean around(Vec3 at) {
            if (plot == null) return false;
            BoundingBox box = plot.box();
            return at.x >= box.minX() - 3 && at.x < box.maxX() + 4 && at.z >= box.minZ() - DEEP - GATE - ROAD && at.z < box.maxZ() + 4;
        }
    }

    private final List<Board> boards = new ArrayList<>();
    private final List<Row> rows = new ArrayList<>();

    private BoardLayout() {}

    public List<Board> boards() {
        return boards;
    }

    public List<Row> rows() {
        return rows;
    }

    public List<PlacedButton> buttons() {
        return boards.stream().flatMap(b -> b.buttons().stream()).toList();
    }

    /** The page that belongs to a place. Null on a road between places. */
    public @Nullable Board at(Vec3 where) {
        for (Board board : boards) if (board.around(where)) return board;
        for (District district : District.values()) {
            if (district.areas.stream().noneMatch(area -> area.has(where.x, where.z))) continue;
            for (Board board : boards) if (board.station().district() == district && board.plot() == null) return board;
        }
        return null;
    }

    public static BoardLayout of(List<Station> stations) {
        BoardLayout layout = new BoardLayout();
        int x = ROW_X0, z = ROW_Z, deepest = 0;
        for (Station station : stations) {
            Vec3i size = station.ground();
            if (size == null) {
                Vec3 arrive = station.district().arrive == null ? Playground.SPAWN : station.district().arrive;
                layout.add(station, BlockPos.containing(arrive).below(), null);
                continue;
            }
            if (x > ROW_X0 && x + size.getX() - 1 > ROW_X1) {
                layout.rows.add(new Row(z, x - GAP));
                x = ROW_X0;
                z += deepest + BEHIND;
                deepest = 0;
            }
            Plot plot = new Plot(new BlockPos(x, Y + 1, z + ROAD + GATE + DEEP), size);
            layout.add(station, new BlockPos(x + size.getX() / 2, Y, z + ROAD + GATE), plot);
            x += size.getX() + GAP;
            deepest = Math.max(deepest, ROAD + GATE + DEEP + size.getZ());
        }
        if (x > ROW_X0) layout.rows.add(new Row(z, x - GAP));
        return layout;
    }

    private void add(Station station, BlockPos front, @Nullable Plot plot) {
        List<PlacedButton> placed = station.buttons().stream().map(button -> new PlacedButton(station.id(), button, button.commandFor(station), front.above(2))).toList();
        boards.add(new Board(station, front, placed, plot));
    }

    /** The whole of the ground the playground uses, plots included. */
    BoundingBox extent(BoundingBox fixed) {
        List<BoundingBox> all = new ArrayList<>(List.of(fixed));
        for (Board board : boards) if (board.plot() != null) all.add(board.plot().box().inflatedBy(GAP));
        for (Row row : rows) all.add(row.road());
        return BoundingBox.encapsulatingBoxes(all).orElseThrow();
    }

    /** Words that are too long for the menu, ids used twice, pages without a button. Empty is good. */
    public List<String> check() {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < boards.size(); i++) {
            Board a = boards.get(i);
            String name = a.station().id();
            if (!name.matches("[a-z0-9_]+")) out.add(name + ": a station's id is lower case letters, digits and _");
            for (int j = 0; j < i; j++) if (name.equals(boards.get(j).station().id())) out.add(name + ": two stations have this id");
            if (a.buttons().isEmpty()) out.add(name + ": no buttons");
            if (a.buttons().stream().map(b -> b.button().id()).distinct().count() < a.buttons().size()) out.add(name + ": two buttons with one id");
            if (a.plot() != null && at(Vec3.atBottomCenterOf(a.front().above())) != a) out.add(name + ": the menu doesn't open on it at its own gate");
            for (PlacedButton b : a.buttons()) {
                if (b.button().label().length() > StationButton.LABEL) out.add(b.key() + ": \"" + b.button().label() + "\" is too long");
                if (b.button().subNow().length() > StationButton.SUB) out.add(b.key() + ": \"" + b.button().subNow() + "\" is too long");
                if (!b.button().id().matches("[a-z0-9_]+")) out.add(b.key() + ": a button's id is lower case letters, digits and _");
            }
        }
        for (District district : District.values()) {
            if (district.arrive == null) continue;
            Board here = at(district.arrive);
            if (here == null || here.station().district() != district) out.add(district + ": the menu opens on " + (here == null ? "nothing" : here.station().id()) + " where you arrive");
        }
        return out;
    }
}
