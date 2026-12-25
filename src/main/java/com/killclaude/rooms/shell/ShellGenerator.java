package com.killclaude.rooms.shell;

import com.killclaude.rooms.kit.Frame;
import com.killclaude.rooms.kit.LayerKit;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.kit.Painter;
import com.killclaude.rooms.kit.Roles;
import com.killclaude.rooms.kit.Slot;
import com.killclaude.rooms.shell.ShellResult.Bay;
import com.killclaude.rooms.shell.ShellResult.BayKind;
import com.killclaude.rooms.shell.ShellResult.EndKind;
import com.killclaude.rooms.shell.ShellResult.Run;
import com.killclaude.rooms.shell.ShellResult.ZoneArea;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Direction;

/**
 * Skins a room's zones from the layer kit (ROOM_KIT §3b): the envelope, floors, ceilings, risers,
 * corner posts and the wall rhythm. Every choice is seeded, so the same room and kit give the same
 * result.
 */
public final class ShellGenerator {
    private ShellGenerator() {}

    /** Wall (1) plus service depth (3): how far the envelope reaches beyond the play volume. */
    public static final int ENVELOPE = 4;
    /** A door bay: the 3-wide socket and a jamb each side. */
    public static final int DOOR_WIDTH = 5;
    public static final int MIN_HEIGHT = 6;

    private static final Direction[] SIDES = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

    public static ShellResult generate(Shell shell, LayerKit kit, Painter p) {
        ShellResult r = new ShellResult();
        for (Zone zone : shell.zones) {
            for (long k : zone.shape.cells) r.cells.put(k, zone);
        }
        if (r.cells.isEmpty()) throw new IllegalStateException("The room has no zones");
        int bottom = Integer.MAX_VALUE, top = Integer.MIN_VALUE;
        for (Zone zone : shell.zones) {
            if (zone.ceiling - zone.floor < MIN_HEIGHT) {
                throw new IllegalStateException("Zone '" + zone.name + "' is lower than " + MIN_HEIGHT + " blocks");
            }
            bottom = Math.min(bottom, zone.lo() - 3);
            top = Math.max(top, zone.ceiling + 2);
        }
        r.bottom = bottom;
        r.top = top;

        volumes(r, p);
        Long2IntOpenHashMap faces = faces(r);
        traceRuns(r, faces);
        layout(shell, r, kit, p.shapeSeed);
        areas(shell, r, kit);
        for (ZoneArea area : r.areas) {
            kit.floor(p, area);
            kit.ceiling(p, area, top);
        }
        risers(r, p);
        posts(r, faces, kit, p);
        walls(r, kit, p);
        motif(r, kit, p);
        return r;
    }

    // ---- Solid envelope, air inside ----------------------------------------------------------

    private static void volumes(ShellResult r, Painter p) {
        LongOpenHashSet ring = new LongOpenHashSet();
        for (long k : r.cells.keySet()) {
            int x = Shape.keyX(k), z = Shape.keyZ(k);
            for (int dx = -ENVELOPE; dx <= ENVELOPE; dx++) {
                for (int dz = -ENVELOPE; dz <= ENVELOPE; dz++) {
                    long n = Shape.key(x + dx, z + dz);
                    if (!r.cells.containsKey(n)) ring.add(n);
                }
            }
        }
        for (long k : ring) {
            for (int y = r.bottom; y <= r.top; y++) p.set(Shape.keyX(k), y, Shape.keyZ(k), Slot.BACKING);
        }
        for (Long2ObjectMap.Entry<Zone> entry : r.cells.long2ObjectEntrySet()) {
            int x = Shape.keyX(entry.getLongKey()), z = Shape.keyZ(entry.getLongKey());
            Zone zone = entry.getValue();
            for (int y = r.bottom; y < zone.lo(); y++) p.set(x, y, z, Slot.BACKING);
            for (int y = zone.lo(); y < zone.ceiling; y++) p.air(x, y, z);
            if (zone.ceilingType != Roles.Ceiling.OPEN) {
                for (int y = zone.ceiling; y <= r.top; y++) p.set(x, y, z, Slot.BACKING);
            }
        }
    }

    // ---- Wall runs ---------------------------------------------------------------------------

    private static int bit(Direction dir) {
        return 1 << dir.get2DDataValue();
    }

    /** For every wall column next to the play volume: the directions it faces the room in. */
    private static Long2IntOpenHashMap faces(ShellResult r) {
        Long2IntOpenHashMap faces = new Long2IntOpenHashMap();
        for (long k : r.cells.keySet()) {
            int x = Shape.keyX(k), z = Shape.keyZ(k);
            for (Direction side : SIDES) {
                long n = Shape.key(x + side.getStepX(), z + side.getStepZ());
                if (!r.cells.containsKey(n)) faces.put(n, faces.get(n) | bit(side.getOpposite()));
            }
        }
        return faces;
    }

    private static void traceRuns(ShellResult r, Long2IntOpenHashMap faces) {
        for (Direction in : SIDES) {
            Direction along = in.getAxis() == Direction.Axis.Z ? Direction.EAST : Direction.SOUTH;
            List<int[]> wall = new ArrayList<>();
            for (Long2IntMap.Entry entry : faces.long2IntEntrySet()) {
                if (entry.getIntValue() != bit(in)) continue;
                int x = Shape.keyX(entry.getLongKey()), z = Shape.keyZ(entry.getLongKey());
                wall.add(along == Direction.EAST ? new int[] {z, x} : new int[] {x, z});
            }
            wall.sort(Comparator.<int[]>comparingInt(c -> c[0]).thenComparingInt(c -> c[1]));
            Run run = null;
            for (int[] cell : wall) {
                int line = cell[0], pos = cell[1];
                int x = along == Direction.EAST ? pos : line, z = along == Direction.EAST ? line : pos;
                Zone zone = r.zoneAt(x + in.getStepX(), z + in.getStepZ());
                boolean follows = run != null && line == run.line && pos == run.start + run.length;
                if (!follows || zone != run.zone) {
                    Run next = new Run(in, along, line, pos, zone);
                    if (follows) {
                        // The same wall carrying on in front of another zone: a pilaster each side of the join.
                        run.right = EndKind.POST;
                        next.left = EndKind.POST;
                    }
                    r.runs.add(next);
                    run = next;
                }
                run.length++;
            }
        }
    }

    // ---- Bay layout --------------------------------------------------------------------------

    /** The zone's lowest coordinate along a wall direction. */
    private static int zoneMin(Zone zone, Direction along) {
        int min = Integer.MAX_VALUE;
        for (long k : zone.shape.cells) min = Math.min(min, along == Direction.EAST ? Shape.keyX(k) : Shape.keyZ(k));
        return min;
    }

    private static Direction alongOf(Direction face) {
        return face.getAxis() == Direction.Axis.Z ? Direction.EAST : Direction.SOUTH;
    }

    private static void layout(Shell shell, ShellResult r, LayerKit kit, long seed) {
        Map<Run, Map<Integer, String>> doors = new HashMap<>();
        for (Shell.SocketSpec spec : shell.sockets) {
            int first = zoneMin(spec.zone(), alongOf(spec.face())) + spec.offset();
            Run run = null;
            for (Run candidate : r.runs) {
                if (candidate.zone == spec.zone() && candidate.face() == spec.face()
                        && candidate.start <= first - 1 && first + 4 <= candidate.start + candidate.length) {
                    run = candidate;
                }
            }
            if (run == null) {
                throw new IllegalStateException("Socket '" + spec.name() + "' does not fit a " + spec.face().getName()
                        + " wall of zone '" + spec.zone().name + "': it needs a straight wall with a block to spare each side");
            }
            doors.computeIfAbsent(run, k -> new HashMap<>()).put(first - 1 - run.start, spec.name());
            Direction out = run.in.getOpposite();
            int mid = first + 1;
            r.sockets.add(new ShellResult.Socket(spec.name(), run.x(mid) + out.getStepX() * (ENVELOPE - 1), spec.zone().floor,
                    run.z(mid) + out.getStepZ() * (ENVELOPE - 1), out, spec.zone()));
        }

        int pilaster = LayerKit.PILASTER_WIDTH, panel = LayerKit.PANEL_WIDTH;
        for (Run run : r.runs) {
            byte[] mark = new byte[run.length];
            Map<Integer, String> runDoors = doors.getOrDefault(run, Map.of());
            for (int u0 : runDoors.keySet()) {
                for (int u = u0; u < u0 + DOOR_WIDTH; u++) {
                    if (mark[u] != 0) throw new IllegalStateException("Two sockets overlap on the " + run.face().getName() + " wall of '" + run.zone.name + "'");
                    mark[u] = 1;
                }
            }
            for (Shell.WallSpec spec : shell.walls) {
                if (spec.zone != run.zone || spec.face != run.face()) continue;
                int base = zoneMin(run.zone, run.along) - run.start;
                for (int[] bare : spec.bare) {
                    for (int u = Math.max(0, base + bare[0]); u <= Math.min(run.length - 1, base + bare[1]); u++) {
                        if (mark[u] == 0) mark[u] = 2;
                    }
                }
            }

            int u = 0;
            while (u < run.length) {
                int from = u;
                if (mark[u] == 1) {
                    Bay door = new Bay(BayKind.DOOR, run.start + u, DOOR_WIDTH);
                    door.socket = runDoors.get(u);
                    run.bays.add(door);
                    u += DOOR_WIDTH;
                } else if (mark[u] == 2) {
                    while (u < run.length && mark[u] == 2) u++;
                    run.bays.add(new Bay(BayKind.BARE, run.start + from, u - from));
                } else {
                    while (u < run.length && mark[u] == 0) u++;
                    boolean postLeft = from == 0 ? run.left == EndKind.POST : mark[from - 1] == 1;
                    boolean postRight = u == run.length ? run.right == EndKind.POST : mark[u] == 1;
                    if (run.length < 3) run.bays.add(new Bay(BayKind.FLUSH, run.start + from, u - from));
                    else run.bays.addAll(fill(run.start + from, u - from, postLeft, postRight, pilaster, panel));
                }
            }
            pickPanels(run, kit, seed);
        }

        // Pins last, so they win over the seeded picks.
        for (Shell.WallSpec spec : shell.walls) {
            for (Shell.Pin pin : spec.pins) {
                Bay target = null;
                if (pin.offset() < 0) {
                    Run longest = null;
                    for (Run run : r.runs) {
                        if (run.zone == spec.zone && run.face() == spec.face && (longest == null || run.length > longest.length)) longest = run;
                    }
                    if (longest != null) {
                        List<Bay> panels = panels(longest);
                        if (!panels.isEmpty()) target = panels.get(panels.size() / 2);
                    }
                } else {
                    int pos = zoneMin(spec.zone, alongOf(spec.face)) + pin.offset();
                    for (Run run : r.runs) {
                        if (run.zone != spec.zone || run.face() != spec.face) continue;
                        for (Bay bay : panels(run)) {
                            if (bay.start <= pos && pos < bay.start + bay.width) target = bay;
                        }
                    }
                }
                if (target == null) {
                    throw new IllegalStateException("pin(" + pin.role() + ") on the " + spec.face.getName() + " wall of '" + spec.zone.name
                            + "' does not land on a panel");
                }
                target.role = pin.role();
            }
        }
    }

    private static List<Bay> panels(Run run) {
        List<Bay> panels = new ArrayList<>();
        for (Bay bay : run.bays) {
            if (bay.kind == BayKind.PANEL) panels.add(bay);
        }
        return panels;
    }

    /**
     * Fills a span with the kit's module: panels with a pilaster between each pair, and one at an
     * end that needs it. What is left over is flush wall: split evenly between two like ends (an odd
     * block widens the middle piece), or put at the corner end when the other end is a door.
     */
    static List<Bay> fill(int start, int length, boolean postLeft, boolean postRight, int pilaster, int panel) {
        List<Bay> out = new ArrayList<>();
        int posts = (postLeft ? 1 : 0) + (postRight ? 1 : 0);
        int room = length - posts * pilaster + pilaster;
        int n = room > 0 ? room / (panel + pilaster) : 0;
        if (n <= 0) {
            out.add(new Bay(BayKind.FLUSH, start, length));
            return out;
        }
        int rest = length - (n * panel + (n - 1) * pilaster + posts * pilaster);
        int restLeft, restRight, extra = 0;
        if (postLeft && !postRight) {
            restLeft = 0;
            restRight = rest;
        } else if (postRight && !postLeft) {
            restLeft = rest;
            restRight = 0;
        } else {
            restLeft = rest / 2;
            restRight = rest / 2;
            extra = rest % 2;
        }
        List<Bay> pieces = new ArrayList<>();
        if (postLeft) pieces.add(new Bay(BayKind.PILASTER, 0, pilaster));
        for (int i = 0; i < n; i++) {
            pieces.add(new Bay(BayKind.PANEL, 0, panel));
            if (i < n - 1) pieces.add(new Bay(BayKind.PILASTER, 0, pilaster));
        }
        if (postRight) pieces.add(new Bay(BayKind.PILASTER, 0, pilaster));
        if (extra > 0) pieces.get(pieces.size() / 2).width += extra;

        int pos = start;
        if (restLeft > 0) {
            out.add(new Bay(BayKind.FLUSH, pos, restLeft));
            pos += restLeft;
        }
        for (Bay piece : pieces) {
            Bay placed = new Bay(piece.kind, pos, piece.width);
            out.add(placed);
            pos += piece.width;
        }
        if (restRight > 0) out.add(new Bay(BayKind.FLUSH, pos, restRight));
        return out;
    }

    /**
     * Gives each panel a role. Light bays go in first, at the kit's spacing; the rest is a seeded
     * weighted pick for the first half of the wall, reflected onto the second. Two special bays
     * never sit side by side. The seed uses the wall's axis and length, not its place, so two
     * walls that face each other get the same sequence. It is the room's shape seed, so every skin
     * gets the same bays: an alcove is a foothold, and dressing stands in front of plain panels.
     */
    private static void pickPanels(Run run, LayerKit kit, long seed) {
        List<Bay> panels = panels(run);
        int n = panels.size();
        if (n == 0) return;
        Roles.Bay[] roles = new Roles.Bay[n];
        int every = LayerKit.LIGHT_EVERY;
        if (n >= 3 && n % 2 == 1) {
            for (int i = n / 2; i >= 0; i -= every) roles[i] = roles[n - 1 - i] = Roles.Bay.LIGHT;
        } else if (n >= 4) {
            for (int i = n / 2 - 2; i >= 0; i -= every) roles[i] = roles[n - 1 - i] = Roles.Bay.LIGHT;
        }
        long runSeed = Mix.hash(seed, run.in.getAxis().ordinal(), run.length, n);
        int half = (n + 1) / 2;
        for (int i = 0; i < half; i++) {
            if (roles[i] != null) continue;
            boolean afterSpecial = i > 0 && roles[i - 1] != Roles.Bay.PLAIN;
            boolean beforeLight = i + 1 < n && roles[i + 1] != null;
            boolean meetsItsMirror = n % 2 == 0 && i == half - 1;
            roles[i] = afterSpecial || beforeLight || meetsItsMirror ? Roles.Bay.PLAIN : LayerKit.pickBay(Mix.unit(Mix.hash(runSeed, i, 0, 0)));
            roles[n - 1 - i] = roles[i];
        }
        for (int i = 0; i < n; i++) panels.get(i).role = roles[i];
    }

    // ---- Zone areas: the rhythm floors and ceilings follow -----------------------------------

    private static void areas(Shell shell, ShellResult r, LayerKit kit) {
        Map<Zone, ZoneArea> byZone = new HashMap<>();
        for (Long2ObjectMap.Entry<Zone> entry : r.cells.long2ObjectEntrySet()) {
            ZoneArea area = byZone.computeIfAbsent(entry.getValue(), zone -> new ZoneArea(zone, r));
            int x = Shape.keyX(entry.getLongKey()), z = Shape.keyZ(entry.getLongKey());
            area.columns.add(new int[] {x, z});
            area.minX = Math.min(area.minX, x);
            area.maxX = Math.max(area.maxX, x);
            area.minZ = Math.min(area.minZ, z);
            area.maxZ = Math.max(area.maxZ, z);
        }
        for (Zone zone : shell.zones) {
            ZoneArea area = byZone.get(zone);
            if (area == null) continue;
            area.columns.sort(Comparator.<int[]>comparingInt(c -> c[0]).thenComparingInt(c -> c[1]));
            area.kindX = rhythm(r, kit, zone, Direction.EAST, area.minX, area.maxX - area.minX + 1);
            area.kindZ = rhythm(r, kit, zone, Direction.SOUTH, area.minZ, area.maxZ - area.minZ + 1);
            r.areas.add(area);
        }
    }

    /** Copies the rhythm of a door-less wall that spans the zone, so beams meet pilasters; otherwise a centred one. */
    private static byte[] rhythm(ShellResult r, LayerKit kit, Zone zone, Direction along, int min, int length) {
        List<Bay> bays = null;
        for (Run run : r.runs) {
            if (run.zone == zone && run.along == along && run.start == min && run.length == length && !run.hasFixed()) {
                bays = run.bays;
                break;
            }
        }
        if (bays == null) bays = fill(min, length, false, false, LayerKit.PILASTER_WIDTH, LayerKit.PANEL_WIDTH);
        byte[] kinds = new byte[length];
        for (Bay bay : bays) {
            for (int i = 0; i < bay.width; i++) {
                kinds[bay.start - min + i] = bay.kind == BayKind.PILASTER ? ZoneArea.BEAM : bay.kind == BayKind.PANEL ? ZoneArea.PANEL : ZoneArea.FLUSH;
            }
            if (bay.kind == BayKind.PANEL) {
                kinds[bay.start - min + (bay.width - 1) / 2] = ZoneArea.CENTRE;
                kinds[bay.start - min + bay.width / 2] = ZoneArea.CENTRE;
            }
        }
        return kinds;
    }

    // ---- Risers, posts, walls ----------------------------------------------------------------

    /** Skins the faces between zones at different heights: the riser under a higher floor, the header over a lower ceiling. */
    private static void risers(ShellResult r, Painter p) {
        for (Long2ObjectMap.Entry<Zone> entry : r.cells.long2ObjectEntrySet()) {
            int x = Shape.keyX(entry.getLongKey()), z = Shape.keyZ(entry.getLongKey());
            Zone zone = entry.getValue();
            for (Direction side : SIDES) {
                Zone other = r.zoneAt(x + side.getStepX(), z + side.getStepZ());
                if (other == null || other == zone) continue;
                if (other.lo() < zone.lo()) {
                    Slot face = zone.lo() - other.lo() <= 2 ? Slot.WALL_BASE : Slot.WALL_MAIN;
                    for (int y = other.lo(); y <= zone.lo() - 2; y++) p.set(x, y, z, face);
                    if (!zone.isPit()) p.set(x, zone.lo() - 1, z, Slot.RIM);
                }
                if (other.ceiling > zone.ceiling && zone.ceilingType != Roles.Ceiling.OPEN) {
                    for (int y = zone.ceiling + 1; y < other.ceiling; y++) p.set(x, y, z, Slot.WALL_MAIN);
                }
            }
        }
    }

    /** A post at every corner: where a wall column faces the room two ways, or only touches it diagonally. */
    private static void posts(ShellResult r, Long2IntOpenHashMap faces, LayerKit kit, Painter p) {
        LongOpenHashSet posts = new LongOpenHashSet();
        for (Long2IntMap.Entry entry : faces.long2IntEntrySet()) {
            if (Integer.bitCount(entry.getIntValue()) >= 2) posts.add(entry.getLongKey());
        }
        for (long k : r.cells.keySet()) {
            int x = Shape.keyX(k), z = Shape.keyZ(k);
            for (int dx = -1; dx <= 1; dx += 2) {
                for (int dz = -1; dz <= 1; dz += 2) {
                    long n = Shape.key(x + dx, z + dz);
                    if (!r.cells.containsKey(n) && !faces.containsKey(n)) posts.add(n);
                }
            }
        }
        for (long k : posts) {
            int x = Shape.keyX(k), z = Shape.keyZ(k);
            int y0 = Integer.MAX_VALUE, y1 = Integer.MIN_VALUE;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    Zone zone = r.zoneAt(x + dx, z + dz);
                    if (zone == null) continue;
                    y0 = Math.min(y0, zone.lo());
                    y1 = Math.max(y1, zone.ceiling - 1);
                }
            }
            kit.post(p, x, z, y0, y1);
        }
    }

    private static void walls(ShellResult r, LayerKit kit, Painter p) {
        for (Run run : r.runs) {
            Zone zone = run.zone;
            int height = zone.ceiling - zone.floor;
            if (zone.isPit()) {
                for (int pos = run.start; pos < run.start + run.length; pos++) {
                    for (int y = zone.lo(); y < zone.floor; y++) p.set(run.x(pos), y, run.z(pos), Slot.WALL_MAIN);
                }
            }
            for (Bay bay : run.bays) {
                Frame frame = p.frame(run.x(bay.start), zone.floor, run.z(bay.start), run.along, run.in, bay.width, height);
                switch (bay.kind) {
                    case FLUSH -> kit.flush(frame);
                    case PILASTER -> kit.pilaster(frame);
                    case PANEL -> kit.bay(bay.role, frame);
                    case DOOR -> kit.door(frame);
                    case BARE -> {
                        for (int u = 0; u < frame.w; u++) {
                            for (int v = 0; v < frame.h; v++) frame.put(u, v, 0, Slot.BACKING);
                        }
                    }
                }
            }
        }
    }

    /** The kit's motif gets every floor block that touches a wall, except in front of doors. */
    private static void motif(ShellResult r, LayerKit kit, Painter p) {
        LongOpenHashSet doorFront = new LongOpenHashSet();
        for (Run run : r.runs) {
            for (Bay bay : run.bays) {
                if (bay.kind != BayKind.DOOR) continue;
                for (int u = 0; u < bay.width; u++) {
                    for (int d = 1; d <= 2; d++) {
                        doorFront.add(Shape.key(run.x(bay.start + u) + run.in.getStepX() * d, run.z(bay.start + u) + run.in.getStepZ() * d));
                    }
                }
            }
        }
        List<long[]> edge = new ArrayList<>();
        for (Long2ObjectMap.Entry<Zone> entry : r.cells.long2ObjectEntrySet()) {
            long k = entry.getLongKey();
            if (entry.getValue().isPit() || doorFront.contains(k)) continue;
            int x = Shape.keyX(k), z = Shape.keyZ(k);
            for (Direction side : SIDES) {
                if (r.zoneAt(x + side.getStepX(), z + side.getStepZ()) == null) {
                    edge.add(new long[] {x, entry.getValue().floor, z});
                    break;
                }
            }
        }
        edge.sort(Comparator.<long[]>comparingLong(c -> c[0]).thenComparingLong(c -> c[2]));
        for (long[] cell : edge) kit.motif(p, (int) cell[0], (int) cell[1], (int) cell[2]);
    }
}
