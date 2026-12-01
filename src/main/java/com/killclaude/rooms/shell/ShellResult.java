package com.killclaude.rooms.shell;

import com.killclaude.rooms.kit.Roles;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

/** What the shell generator worked out, for the bespoke pass, dressing, checks, renders and metadata. */
public final class ShellResult {
    /** Which zone owns each (x, z) column of the play volume. Key: {@link Shape#key}. */
    public final Long2ObjectOpenHashMap<Zone> cells = new Long2ObjectOpenHashMap<>();
    public final List<Run> runs = new ArrayList<>();
    public final List<Socket> sockets = new ArrayList<>();
    public final List<ZoneArea> areas = new ArrayList<>();
    /** Lowest and highest block the shell wrote. */
    public int bottom, top;

    public @Nullable Zone zoneAt(int x, int z) {
        return cells.get(Shape.key(x, z));
    }

    public enum BayKind { FLUSH, PILASTER, PANEL, DOOR, BARE }

    public enum EndKind {
        /** The wall turns here, so a corner post stands next to the run. */
        CORNER,
        /** Something that needs a pilaster beside it: a door, or the wall carrying on into another zone. */
        POST
    }

    /** One piece of a wall run. */
    public static final class Bay {
        public final BayKind kind;
        public final int start;
        public int width;
        public @Nullable Roles.Bay role;
        public @Nullable String socket;

        Bay(BayKind kind, int start, int width) {
            this.kind = kind;
            this.start = start;
            this.width = width;
        }
    }

    /** A straight stretch of wall in front of one zone. */
    public static final class Run {
        /** Into the room. */
        public final Direction in;
        /** East or south: the direction positions grow in. */
        public final Direction along;
        /** The wall's fixed coordinate (z for a run along east, x for a run along south). */
        public final int line;
        public final int start;
        public int length;
        public final Zone zone;
        public EndKind left = EndKind.CORNER, right = EndKind.CORNER;
        public final List<Bay> bays = new ArrayList<>();

        Run(Direction in, Direction along, int line, int start, Zone zone) {
            this.in = in;
            this.along = along;
            this.line = line;
            this.start = start;
            this.zone = zone;
        }

        /** Which side of its zone this wall is on. */
        public Direction face() {
            return in.getOpposite();
        }

        public int x(int pos) {
            return along == Direction.EAST ? pos : line;
        }

        public int z(int pos) {
            return along == Direction.EAST ? line : pos;
        }

        public boolean hasFixed() {
            for (Bay bay : bays) {
                if (bay.kind == BayKind.DOOR || bay.kind == BayKind.BARE) return true;
            }
            return false;
        }

        /** For the report: {@code north of main (30): ALCOVE5 | P1 | WINDOW5 ...}. */
        public String describe() {
            StringBuilder out = new StringBuilder();
            out.append(face().getName()).append(" of ").append(zone.name).append(" (").append(length).append("): ");
            for (int i = 0; i < bays.size(); i++) {
                Bay bay = bays.get(i);
                if (i > 0) out.append(" | ");
                out.append(switch (bay.kind) {
                    case FLUSH -> "flush";
                    case PILASTER -> "P";
                    case PANEL -> bay.role == null ? "panel" : bay.role.name();
                    case DOOR -> "DOOR[" + bay.socket + "]";
                    case BARE -> "bare";
                }).append(bay.width);
            }
            return out.toString();
        }
    }

    /**
     * A resolved door socket.
     *
     * @param x,y,z  the middle floor-level block of the opening at its outer mouth, where a connector joins
     * @param facing out of the room
     */
    public record Socket(String name, int x, int y, int z, Direction facing, Zone zone) {}

    /** A zone's columns with the rhythm the walls use, so floors and ceilings can line up with the pilasters. */
    public static final class ZoneArea {
        public static final byte FLUSH = 0, BEAM = 1, PANEL = 2, CENTRE = 3;

        public final Zone zone;
        public final List<int[]> columns = new ArrayList<>();
        public int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        byte[] kindX, kindZ;
        private final ShellResult result;

        ZoneArea(Zone zone, ShellResult result) {
            this.zone = zone;
            this.result = result;
        }

        /** {@link #BEAM} under a pilaster line, {@link #CENTRE} at the middle of a panel, else {@link #PANEL} or {@link #FLUSH}. */
        public byte kindX(int x) {
            return kindX[x - minX];
        }

        public byte kindZ(int z) {
            return kindZ[z - minZ];
        }

        /** Next to a wall (also diagonally). */
        public boolean edge(int x, int z) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (result.zoneAt(x + dx, z + dz) == null) return true;
                }
            }
            return false;
        }
    }
}
