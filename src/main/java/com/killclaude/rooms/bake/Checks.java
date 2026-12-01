package com.killclaude.rooms.bake;

import com.killclaude.rooms.bake.BakeReport.Level;
import com.killclaude.rooms.def.RoomMeta;
import com.killclaude.rooms.kit.LayerKit;
import com.killclaude.rooms.shell.ShellResult;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Validator v0 (ROOM_KIT §9b): identity, sockets and light. Markers, reachability, kit rules,
 * re-skin and physics checks arrive with steps 5 to 6.
 */
public final class Checks {
    private Checks() {}

    public static BakeReport run(RoomMeta meta, String layer, LayerKit kit, Canvas c, ShellResult r, int propsPlaced, int lampsAdded) {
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

        light(report, kit, c, r, lampsAdded);

        report.notes.add("bounds: " + c.minX() + "," + c.minY() + "," + c.minZ() + " to " + c.maxX() + "," + c.maxY() + "," + c.maxZ()
                + " (" + c.sizeX() + " x " + c.sizeY() + " x " + c.sizeZ() + "), depth " + meta.depth + ", props placed by dressing: " + propsPlaced);
        report.notes.add("");
        report.notes.add("walls (P = pilaster, number = width):");
        for (ShellResult.Run run : r.runs) report.notes.add("  " + run.describe());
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
        counts.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue())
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

    private static void light(BakeReport report, LayerKit kit, Canvas c, ShellResult r, int lampsAdded) {
        Lighting lighting = new Lighting(c);
        int darkest = 15, dark = 0, stood = 0;
        String where = "";
        for (int[] spot : Lighting.standing(c, r)) {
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
