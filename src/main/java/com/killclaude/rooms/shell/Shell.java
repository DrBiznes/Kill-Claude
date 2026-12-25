package com.killclaude.rooms.shell;

import com.killclaude.rooms.kit.Roles;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;

/** What a room declares in {@code shape()}: zones, sockets and wall pins (ROOM_KIT §3a, §4b). */
public final class Shell {
    final List<Zone> zones = new ArrayList<>();
    final List<SocketSpec> sockets = new ArrayList<>();
    final List<WallSpec> walls = new ArrayList<>();

    record SocketSpec(String name, Zone zone, Direction face, int offset) {}

    record Pin(Roles.Bay role, int offset) {}

    /** Overrides for the wall on one side of a zone. Offsets count from the zone's minimum corner along the wall. */
    public static final class WallSpec {
        final Zone zone;
        final Direction face;
        final List<Pin> pins = new ArrayList<>();
        final List<int[]> bare = new ArrayList<>();

        WallSpec(Zone zone, Direction face) {
            this.zone = zone;
            this.face = face;
        }

        /** Fixes the wall's middle panel. */
        public WallSpec pin(Roles.Bay role) {
            pins.add(new Pin(role, -1));
            return this;
        }

        /** Fixes the panel that covers {@code offset}. */
        public WallSpec pin(Roles.Bay role, int offset) {
            pins.add(new Pin(role, offset));
            return this;
        }

        /** The shell leaves this span as plain backing for the bespoke pass. Both ends are included. */
        public WallSpec bare(int from, int to) {
            bare.add(new int[] {from, to});
            return this;
        }
    }

    /** A later zone wins where two overlap, so a pit is declared after the floor it is cut into. */
    public Zone zone(String name, Shape shape) {
        Zone zone = new Zone(name, shape);
        zones.add(zone);
        return zone;
    }

    /**
     * A door socket, 3 wide and 4 high.
     *
     * @param face   which wall of the zone it is in
     * @param offset first block of the opening, counted from the zone's minimum corner along that wall
     */
    public void socket(String name, Zone zone, Direction face, int offset) {
        sockets.add(new SocketSpec(name, zone, face, offset));
    }

    public WallSpec wall(Zone zone, Direction face) {
        for (WallSpec spec : walls) {
            if (spec.zone == zone && spec.face == face) return spec;
        }
        WallSpec spec = new WallSpec(zone, face);
        walls.add(spec);
        return spec;
    }
}
