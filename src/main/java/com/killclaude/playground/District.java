package com.killclaude.playground;

import com.killclaude.world.Playground;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The parts of the playground. Each has room for boards along its {@link Line}s; {@link BoardLayout} fills them in order.
 * The map is in docs/dev/PLAYGROUND.md.
 */
public enum District {
    /** Where you arrive. */
    PLAZA("Start", new Vec3(0, Playground.STAND_Y, -46), 0,
            line(Direction.WEST, 15, -42, -32), line(Direction.EAST, -16, -42, -32), line(Direction.EAST, -16, -55, -47),
            line(Direction.WEST, 15, -55, -47)),
    /** North edge of the plaza, in front of the pad where baked rooms are stamped. */
    ROOMS("Rooms, locator", new Vec3(0, Playground.STAND_Y, -51), 180, line(Direction.SOUTH, -57, -15, -4), line(Direction.SOUTH, -57, 3, 14)),
    /** Between the plaza and the arena. You read with the arena behind the board. */
    ENEMIES("Enemy lab", new Vec3(0, Playground.STAND_Y, -34), 0, line(Direction.NORTH, -27, 3, 23), line(Direction.NORTH, -27, -24, -4)),
    /** You read a board, turn round and shoot east. */
    WEAPONS("Weapon range", new Vec3(56, Playground.STAND_Y, -44), 90, line(Direction.EAST, 46, -60, -47), line(Direction.EAST, 46, -42, -29),
            line(Direction.SOUTH, -61, 50, 70), line(Direction.NORTH, -28, 50, 70)),
    LOOT("Items and loot", new Vec3(21, Playground.STAND_Y, -44), -90, line(Direction.SOUTH, -56, 19, 43), line(Direction.NORTH, -33, 19, 43),
            line(Direction.SOUTH, -46, 26, 40)),
    MOVES("Moves", new Vec3(32.5, Playground.STAND_Y, -18.7), 180, line(Direction.SOUTH, -23, 28, 58)),
    HOOKSHOT("Hookshot range", new Vec3(-44.5, Playground.STAND_Y, -19.5), 180, line(Direction.SOUTH, -24, -47, -30)),
    PHYSICS("Physics yard", new Vec3(-23, Playground.STAND_Y, -44.5), 160, line(Direction.SOUTH, -49, -32, -19)),
    PLATFORMS("Platforms", new Vec3(-28, Playground.STAND_Y, 49), 160, line(Direction.SOUTH, 44, -36, -22)),
    /** The four worlds of a run: a board for each, one for its branches, and what belongs to a single world. */
    WORLDS("Worlds, bosses"),
    /** The hub and everybody who lives there. */
    HUB("The hub"),
    /** The way home and the last fight. */
    ENDING("The ending"),
    /** New features, each on ground of its own. */
    PLOTS("New things");

    public final String title;
    /** Where the Go to button puts you, and which way you look. Null for a street: see {@link PlaygroundBuilder#arrive}. */
    final @Nullable Vec3 arrive;
    final float yaw;
    final List<Line> lines;

    District(String title, @Nullable Vec3 arrive, float yaw, Line... lines) {
        this.title = title;
        this.arrive = arrive;
        this.yaw = yaw;
        this.lines = List.of(lines);
    }

    /** Boards side by side along a road south of everything else, with room for {@link Plot}s behind them. */
    District(String title) {
        this(title, null, -60);
    }

    /** Whether it is a street, whose place {@link BoardLayout} works out. */
    public boolean street() {
        return lines.isEmpty();
    }

    /**
     * Room for boards in a row.
     *
     * @param facing where the signs look, which is where you stand
     * @param at     the wall behind the signs: z if they face north or south, otherwise x
     */
    record Line(Direction facing, int at, int from, int to) {
        int length() {
            return to - from + 1;
        }

        /** The reader's left to right. */
        Direction along() {
            return facing.getCounterClockWise();
        }

        /** Ground block under the wall, {@code i} blocks from the reader's left end. */
        BlockPos ground(int i) {
            Direction along = along();
            int k = along.getAxisDirection() == Direction.AxisDirection.POSITIVE ? from + i : to - i;
            return along.getAxis() == Direction.Axis.X ? new BlockPos(k, Playground.GROUND_Y, at) : new BlockPos(at, Playground.GROUND_Y, k);
        }
    }

    private static Line line(Direction facing, int at, int from, int to) {
        return new Line(facing, at, from, to);
    }
}
