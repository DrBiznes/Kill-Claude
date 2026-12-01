package com.killclaude.rooms.bake;

import com.killclaude.rooms.bake.BakeReport.Level;
import com.killclaude.rooms.def.Marker;
import com.killclaude.rooms.def.RoomBuilder;
import com.killclaude.rooms.def.RoomMeta;
import com.killclaude.rooms.kit.LayerKit;
import com.killclaude.rooms.shell.ShellResult;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The validator (ROOM_KIT §9b). Built: identity, sockets, markers, reachability, kit rules and
 * light. Re-skin, physics, construction and hall checks arrive with their steps.
 */
public final class Checks {
    private Checks() {}

    /** The colour language (HUD §1): these mean something in play, so no kit or room may decorate with them. */
    private static final String[] RESERVED_COLOURS = {"orange_", "blue_", "purple_", "cyan_", "red_"};

    public static BakeReport run(RoomMeta meta, String layer, LayerKit kit, Canvas c, ShellResult r, RoomBuilder b, int propsPlaced, int lampsAdded) {
        BakeReport report = new BakeReport(meta.id, layer);

        if (meta.unique == null || meta.unique.isBlank()) report.add(Level.FAIL, "identity", "unique(...) is not set: name the one thing only this room has");
        else report.add(Level.PASS, "identity", meta.unique);

        if (r.sockets.isEmpty()) report.add(Level.WARN, "sockets", "the room has no sockets");
        for (ShellResult.Socket socket : r.sockets) {
            String problem = socketProblem(c, socket);
            if (problem == null) {
                report.add(Level.PASS, "sockets", socket.name() + " at " + socket.x() + "," + socket.y() + "," + socket.z() + " facing " + socket.facing().getName());
            } else {
                report.add(Level.FAIL, "sockets", socket.name() + ": " + problem);
            }
        }

        boolean doubleJump = meta.requires.contains("double_jump");
        Reach reach = new Reach(c, r, doubleJump ? Reach.DOUBLE_JUMP_UP : Reach.PLAIN_JUMP_UP, doubleJump ? Reach.DOUBLE_JUMP_GAP : Reach.PLAIN_JUMP_GAP);
        reach.routes(b.routes());
        markers(report, meta, c, r, b, reach);
        reachability(report, r, b, reach, doubleJump);
        kitRules(report, c, b);
        PhysicsChecks.run(report, c, r, b);
        light(report, kit, c, r, lampsAdded);

        report.notes.add("bounds: " + c.minX() + "," + c.minY() + "," + c.minZ() + " to " + c.maxX() + "," + c.maxY() + "," + c.maxZ()
                + " (" + c.sizeX() + " x " + c.sizeY() + " x " + c.sizeZ() + "), depth " + meta.depth + ", props placed by dressing: " + propsPlaced);
        report.notes.add("");
        report.notes.add("walls (P = pilaster, number = width):");
        for (ShellResult.Run run : r.runs) report.notes.add("  " + run.describe());
        report.notes.add("");
        report.notes.add("markers:");
        Map<String, Integer> kinds = new TreeMap<>();
        for (Marker marker : b.markers()) kinds.merge(marker.is(Marker.SPAWN) ? "spawn/" + marker.mode() : marker.kind, 1, Integer::sum);
        kinds.forEach((kind, count) -> report.notes.add(String.format("  %4d %s", count, kind)));
        report.notes.add("");
        report.notes.add("blocks:");
        Map<String, Integer> counts = new TreeMap<>();
        for (int x = c.minX(); x <= c.maxX(); x++) {
            for (int y = c.minY(); y <= c.maxY(); y++) {
                for (int z = c.minZ(); z <= c.maxZ(); z++) {
                    BlockState state = c.get(x, y, z);
                    if (state == null || state.isAir()) continue;
                    counts.merge(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath(), 1, Integer::sum);
                }
            }
        }
        counts.entrySet().stream().sorted((a, z) -> z.getValue() - a.getValue())
                .forEach(entry -> report.notes.add(String.format("  %6d %s", entry.getValue(), entry.getKey())));
        return report;
    }

    /** The 3 by 4 opening must be clear from the mouth to the room, with a floor to step onto. */
    private static String socketProblem(Canvas c, ShellResult.Socket socket) {
        Direction in = socket.facing().getOpposite();
        Direction across = in.getClockWise();
        for (int step = 0; step <= 4; step++) {
            for (int side = -1; side <= 1; side++) {
                int x = socket.x() + in.getStepX() * step + across.getStepX() * side;
                int z = socket.z() + in.getStepZ() * step + across.getStepZ() * side;
                for (int v = 0; v <= 3; v++) {
                    if (!c.isOpen(x, socket.y() + v, z)) return "blocked at " + x + "," + (socket.y() + v) + "," + z;
                }
                if (c.isOpen(x, socket.y() - 1, z)) return "no floor at " + x + "," + (socket.y() - 1) + "," + z;
            }
        }
        return null;
    }

    private static String at(Marker m) {
        return m.kind + (m.name != null ? " '" + m.name + "'" : "") + " at " + m.x + "," + m.y + "," + m.z;
    }

    /** Every marker sits somewhere that makes sense, and the room has the ones its type needs. */
    private static void markers(BakeReport report, RoomMeta meta, Canvas c, ShellResult r, RoomBuilder b, Reach reach) {
        int bad = 0, groundSpawns = 0, resets = 0;
        for (Marker m : b.markers()) {
            String problem = null;
            if (m.x < c.minX() || m.x > c.maxX() || m.y < c.minY() || m.y > c.maxY() || m.z < c.minZ() || m.z > c.maxZ()) {
                problem = "is outside the room";
            } else if (m.is(Marker.SPAWN) && m.mode().equals("air")) {
                if (!c.isOpen(m.x, m.y, m.z) || !c.isOpen(m.x, m.y + 1, m.z)) problem = "is not in open air";
            } else if (m.is(Marker.SPAWN) || m.is(Marker.CHEST) || m.is(Marker.PICKUP) || m.is(Marker.RESPAWN)) {
                if (!reach.standable(m.x, m.y, m.z)) problem = "is not on a block with two clear blocks above it";
            } else if (m.is(Marker.RESET_BUTTON) && m.facing != null) {
                Direction back = m.facing.getOpposite();
                if (c.isOpen(m.x + back.getStepX(), m.y, m.z + back.getStepZ())) problem = "has no block behind it to sit on";
            }
            if (m.is(Marker.SPAWN) && m.mode().equals("ground")) groundSpawns++;
            if (m.is(Marker.RESET_BUTTON)) resets++;
            if (problem != null) {
                bad++;
                report.add(Level.FAIL, "markers", at(m) + " " + problem);
            }
        }
        for (Map.Entry<String, Map<String, String>> controller : b.controllers().entrySet()) {
            for (Map.Entry<String, String> bind : controller.getValue().entrySet()) {
                boolean found = b.markers().stream().anyMatch(m -> m.is(Marker.ANCHOR) && bind.getValue().equals(m.name));
                if (!found) {
                    bad++;
                    report.add(Level.FAIL, "markers", "controller " + controller.getKey() + " binds '" + bind.getKey() + "' to anchor '" + bind.getValue() + "', which does not exist");
                }
            }
        }
        for (ShellResult.ZoneArea area : r.areas) {
            if (!area.zone.isPit()) continue;
            boolean ledge = b.markers().stream().anyMatch(m -> m.is(Marker.RESPAWN) && area.zone.name.equals(m.data.get("zone")));
            if (!ledge) {
                bad++;
                report.add(Level.FAIL, "markers", "pit zone '" + area.zone.name + "' has no respawn ledge: call pit(zone, name, x, y, z)");
            }
        }
        if (meta.type == RoomMeta.Type.COMBAT && groundSpawns < 4) {
            bad++;
            report.add(Level.FAIL, "markers", "a combat room needs at least 4 ground spawn markers, this one has " + groundSpawns);
        }
        if (meta.type == RoomMeta.Type.PUZZLE) {
            if (resets == 0) {
                bad++;
                report.add(Level.FAIL, "markers", "a puzzle room needs a reset button");
            }
            if (meta.hints.size() != 2) {
                bad++;
                report.add(Level.FAIL, "markers", "a puzzle room needs two hint keys: hints(nudge, pointer)");
            }
        }
        if (bad == 0) report.add(Level.PASS, "markers", b.markers().size() + " markers, all placed sensibly");
    }

    private static void reachability(BakeReport report, ShellResult r, RoomBuilder b, Reach reach, boolean doubleJump) {
        if (r.sockets.isEmpty()) {
            report.add(Level.WARN, "reach", "not checked: there is no socket to start from");
            return;
        }
        ShellResult.Socket start = r.sockets.stream().filter(s -> s.name().equals("in")).findFirst().orElse(r.sockets.get(0));
        reach.flood(start.x(), start.y(), start.z());
        String moves = doubleJump ? "walk, jump, double jump" : "walk, jump";
        int bad = 0;
        for (ShellResult.Socket socket : r.sockets) {
            if (socket == start || reach.reached(socket.x(), socket.y(), socket.z())) continue;
            bad++;
            report.add(Level.FAIL, "reach", "socket '" + socket.name() + "' cannot be reached from '" + start.name() + "' with " + moves);
        }
        for (Marker m : b.markers()) {
            boolean must = m.is(Marker.RESET_BUTTON) || m.is(Marker.RESPAWN) || (m.is(Marker.CHEST) && !m.hidden());
            boolean should = m.is(Marker.PICKUP) || m.is(Marker.HINT_SIGN) || (m.is(Marker.SPAWN) && !m.mode().equals("air"));
            if (!must && !should) continue;
            boolean ok = m.is(Marker.RESPAWN) ? reach.reached(m.x, m.y, m.z) : reach.canTouch(m.x, m.y, m.z);
            if (ok) continue;
            if (must) bad++;
            report.add(must ? Level.FAIL : Level.WARN, "reach", at(m) + " cannot be reached from '" + start.name() + "' with " + moves);
        }
        long hiddenOnPath = b.markers().stream().filter(m -> m.is(Marker.CHEST) && m.hidden() && reach.canTouch(m.x, m.y, m.z)).count();
        ShellResult.Socket out = r.sockets.stream().filter(s -> s.name().equals("out")).findFirst().orElse(null);
        if (out != null) report.criticalPath = reach.path(out.x(), out.y(), out.z());
        if (bad == 0) {
            report.add(Level.PASS, "reach", reach.count() + " standing blocks reached from '" + start.name() + "' with " + moves
                    + (reach.routesUsed() > 0 ? " and " + reach.routesUsed() + " hand-marked route(s)" : "")
                    + (hiddenOnPath > 0 ? "; " + hiddenOnPath + " hidden chest(s) are reachable by plain movement" : ""));
        }
    }

    /** No gravity blocks, no loose fluids, no reserved colours. Blocks placed with {@code block()} are exempt. */
    private static void kitRules(BakeReport report, Canvas c, RoomBuilder b) {
        Map<String, Integer> bad = new TreeMap<>();
        for (int x = c.minX(); x <= c.maxX(); x++) {
            for (int y = c.minY(); y <= c.maxY(); y++) {
                for (int z = c.minZ(); z <= c.maxZ(); z++) {
                    BlockState state = c.get(x, y, z);
                    if (state == null || state.isAir() || b.rawBlocks().contains(BlockPos.asLong(x, y, z))) continue;
                    String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
                    String why = null;
                    if (state.getBlock() instanceof FallingBlock) why = "falls";
                    else if (!state.getFluidState().isEmpty()) why = "is a fluid";
                    else {
                        for (String colour : RESERVED_COLOURS) {
                            if (id.startsWith(colour)) why = "is a reserved colour";
                        }
                    }
                    if (why != null) bad.merge(id + " (" + why + ")", 1, Integer::sum);
                }
            }
        }
        if (bad.isEmpty()) report.add(Level.PASS, "kit rules", "no gravity blocks, fluids or reserved colours");
        else bad.forEach((what, count) -> report.add(Level.FAIL, "kit rules", count + " x " + what));
    }

    private static void light(BakeReport report, LayerKit kit, Canvas c, ShellResult r, int lampsAdded) {
        Lighting lighting = new Lighting(c);
        int darkest = 15, dark = 0, stood = 0;
        String where = "";
        List<int[]> standing = Lighting.standing(c, r);
        for (int[] spot : standing) {
            stood++;
            int level = lighting.at(spot[0], spot[1], spot[2]);
            if (level < kit.lightFloor()) dark++;
            if (level < darkest) {
                darkest = level;
                where = spot[0] + "," + spot[1] + "," + spot[2];
            }
        }
        String message = "darkest floor block is light " + darkest + " at " + where + "; " + dark + " of " + stood + " are under "
                + kit.lightFloor() + "; the fill pass hung " + lampsAdded + " invisible lights";
        report.add(dark == 0 ? Level.PASS : Level.WARN, "light", message);
    }
}
