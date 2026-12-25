package com.killclaude.rooms.bake;

import com.killclaude.rooms.bake.BakeReport.Level;
import com.killclaude.rooms.def.Marker;
import com.killclaude.rooms.def.RoomBuilder;
import com.killclaude.rooms.shell.ShellResult;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The static physics rules (ROOM_KIT §5a, §9b): what can be told about a room's bodies without
 * running them. {@code gradlew roomSim} does the running.
 */
public final class PhysicsChecks {
    private PhysicsChecks() {}

    /** ROOM_KIT §5a: the budget. */
    public static final int MAX_DYNAMIC = 12, MAX_BLOCKS = 64;

    /** The blocks a body is made of: everything in its box but air and the bake's invisible lights. */
    static List<int[]> cells(Canvas c, Marker body) {
        int[] box = body.box();
        List<int[]> cells = new ArrayList<>();
        for (int x = box[0]; x <= box[3]; x++) {
            for (int y = box[1]; y <= box[4]; y++) {
                for (int z = box[2]; z <= box[5]; z++) {
                    BlockState state = c.get(x, y, z);
                    if (state != null && !state.isAir() && !state.is(Blocks.LIGHT)) cells.add(new int[] {x, y, z});
                }
            }
        }
        return cells;
    }

    /**
     * Before dressing: fills in what the room left to the bake (a body's block count, a default
     * mass) and keeps dressing out of every sweep volume.
     */
    public static void prepare(Canvas c, RoomBuilder b) {
        for (Marker body : List.copyOf(b.markers())) {
            if (!body.is(Marker.BODY)) continue;
            int blocks = cells(c, body).size();
            body.data.put("blocks", blocks);
            if (!body.data.containsKey("mass")) body.data.put("mass", blocks * 0.5);
            int[] sweep = body.sweepBox();
            if (sweep != null) b.keepClear(sweep[0], sweep[1], sweep[2], sweep[3], sweep[4], sweep[5]);
        }
    }

    public static void run(BakeReport report, Canvas c, ShellResult r, RoomBuilder b) {
        Map<String, Marker> bodies = new LinkedHashMap<>();
        Map<String, Marker> hinges = new LinkedHashMap<>(), paths = new LinkedHashMap<>();
        int bad = 0;
        for (Marker m : b.markers()) {
            if (m.is(Marker.BODY) && bodies.put(m.name, m) != null) bad += fail(report, "two bodies are named '" + m.name + "'");
        }
        for (Marker m : b.markers()) {
            if (!m.is(Marker.JOINT) && !m.is(Marker.PATH)) continue;
            String body = String.valueOf(m.data.get("body"));
            if (!bodies.containsKey(body)) bad += fail(report, m.kind + " '" + m.name + "' names the body '" + body + "', which does not exist");
            else if ((m.is(Marker.JOINT) ? hinges : paths).put(body, m) != null) bad += fail(report, "body '" + body + "' has two " + m.kind + "s");
        }
        if (bodies.isEmpty()) return;

        LongOpenHashSet owned = new LongOpenHashSet();
        int dynamic = 0, kinematic = 0;
        for (Marker body : bodies.values()) {
            String what = "body '" + body.name + "'";
            List<int[]> cells = cells(c, body);
            LongOpenHashSet own = new LongOpenHashSet();
            for (int[] cell : cells) {
                own.add(BlockPos.asLong(cell[0], cell[1], cell[2]));
                if (!owned.add(BlockPos.asLong(cell[0], cell[1], cell[2]))) bad += fail(report, what + " shares the block at " + at(cell) + " with another body");
                if (r.zoneAt(cell[0], cell[2]) == null) bad += fail(report, what + " has a block outside the play volume at " + at(cell));
            }
            if (cells.isEmpty()) {
                bad += fail(report, what + " has no blocks in its box: build them before calling body()");
                continue;
            }
            if (cells.size() > MAX_BLOCKS) bad += fail(report, what + " has " + cells.size() + " blocks; the limit is " + MAX_BLOCKS);
            if (!connected(cells, own)) bad += fail(report, what + " is not one connected piece");
            if (((Number) body.data.get("mass")).doubleValue() <= 0) bad += fail(report, what + " has no mass");

            boolean driven = !body.dynamic(), hinged = hinges.containsKey(body.name);
            if (driven) kinematic++;
            else dynamic++;
            if (driven && !paths.containsKey(body.name)) bad += fail(report, what + " is kinematic but has no path");
            if (!driven && paths.containsKey(body.name)) bad += fail(report, what + " has a path but is not kinematic()");
            if (hinged) {
                Marker hinge = hinges.get(body.name);
                if (!own.contains(BlockPos.asLong(hinge.x, hinge.y, hinge.z))) {
                    bad += fail(report, what + ": the hinge at " + hinge.x + "," + hinge.y + "," + hinge.z + " is not on a block of the body");
                }
            }

            int[] sweep = body.sweepBox();
            if (sweep == null) {
                if (driven || hinged) bad += fail(report, what + " moves on a path or a hinge and needs sweep(...)");
                else if (rests(c, cells, own, owned) == 0) report.add(Level.WARN, "physics", what + " rests on nothing: it starts by falling");
                continue;
            }
            bad += sweepClear(report, c, b, r, body, what, sweep, own);
        }
        if (dynamic > MAX_DYNAMIC) bad += fail(report, dynamic + " dynamic bodies; the limit is " + MAX_DYNAMIC);

        // No enemy that walks may be told to appear on something that moves (ROOM_KIT §5a).
        for (Marker m : b.markers()) {
            if (!m.is(Marker.SPAWN) || !m.mode().equals("ground")) continue;
            if (owned.contains(BlockPos.asLong(m.x, m.y - 1, m.z))) bad += fail(report, "ground spawn at " + m.x + "," + m.y + "," + m.z + " stands on a physics body");
        }
        if (bad == 0) {
            report.add(Level.PASS, "physics", dynamic + " dynamic and " + kinematic + " driven bodies, " + hinges.size() + " hinge(s), " + paths.size()
                    + " path(s); budget, shape and sweep volumes are fine");
        }
    }

    private static int fail(BakeReport report, String message) {
        report.add(Level.FAIL, "physics", message);
        return 1;
    }

    private static String at(int[] cell) {
        return cell[0] + "," + cell[1] + "," + cell[2];
    }

    private static boolean connected(List<int[]> cells, LongOpenHashSet own) {
        LongOpenHashSet seen = new LongOpenHashSet();
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        long start = BlockPos.asLong(cells.get(0)[0], cells.get(0)[1], cells.get(0)[2]);
        seen.add(start);
        queue.enqueue(start);
        while (!queue.isEmpty()) {
            long at = queue.dequeueLong();
            for (Direction side : Direction.values()) {
                long next = BlockPos.offset(at, side);
                if (own.contains(next) && seen.add(next)) queue.enqueue(next);
            }
        }
        return seen.size() == own.size();
    }

    /** How many of a body's blocks have something under them that is not the body itself. */
    private static int rests(Canvas c, List<int[]> cells, LongOpenHashSet own, LongOpenHashSet anyBody) {
        int resting = 0;
        for (int[] cell : cells) {
            if (own.contains(BlockPos.asLong(cell[0], cell[1] - 1, cell[2]))) continue;
            if (!c.isOpen(cell[0], cell[1] - 1, cell[2])) resting++;
        }
        return resting;
    }

    /** Nothing solid in the sweep volume but the body, and no socket, button or marker a body could sit on. */
    private static int sweepClear(BakeReport report, Canvas c, RoomBuilder b, ShellResult r, Marker body, String what, int[] sweep, LongOpenHashSet own) {
        int bad = 0, blocked = 0;
        String first = "";
        for (int x = sweep[0]; x <= sweep[3]; x++) {
            for (int y = sweep[1]; y <= sweep[4]; y++) {
                for (int z = sweep[2]; z <= sweep[5]; z++) {
                    long key = BlockPos.asLong(x, y, z);
                    if (c.isOpen(x, y, z) || own.contains(key) || body.sweepAllowed.contains(key)) continue;
                    if (blocked++ == 0) first = x + "," + y + "," + z + " (" + BuiltInRegistries.BLOCK.getKey(c.get(x, y, z).getBlock()).getPath() + ")";
                }
            }
        }
        if (blocked > 0) bad += fail(report, what + ": " + blocked + " block(s) stand in its sweep volume, first at " + first);
        for (Marker m : b.markers()) {
            boolean floorMarker = m.is(Marker.SPAWN) || m.is(Marker.CHEST) || m.is(Marker.PICKUP) || m.is(Marker.RESPAWN) || m.is(Marker.RESET_BUTTON);
            if (floorMarker && inside(sweep, m.x, m.y, m.z)) bad += fail(report, what + " sweeps through the " + m.kind + " marker at " + m.x + "," + m.y + "," + m.z);
        }
        for (ShellResult.Socket socket : r.sockets) {
            Direction in = socket.facing().getOpposite();
            for (int step = 0; step <= 5; step++) {
                if (inside(sweep, socket.x() + in.getStepX() * step, socket.y(), socket.z() + in.getStepZ() * step)) {
                    bad += fail(report, what + " sweeps through the socket '" + socket.name() + "'");
                    break;
                }
            }
        }
        return bad;
    }

    private static boolean inside(int[] box, int x, int y, int z) {
        return x >= box[0] && x <= box[3] && y >= box[1] && y <= box[4] && z >= box[2] && z <= box[5];
    }

    /**
     * One line per body that must be the same in every skin (ROOM_KIT §5a): its box, how it moves,
     * its mass and exactly which cells it fills. Joints and paths follow.
     */
    public static List<String> signature(Canvas c, RoomBuilder b) {
        List<String> lines = new ArrayList<>();
        for (Marker m : b.markers()) {
            if (m.is(Marker.BODY)) {
                long hash = 0;
                List<int[]> cells = cells(c, m);
                for (int[] cell : cells) {
                    BlockState state = c.get(cell[0], cell[1], cell[2]);
                    hash += BlockPos.asLong(cell[0], cell[1], cell[2]) * 31
                            + state.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).toAabbs().hashCode();
                }
                lines.add("body " + m.name + " " + java.util.Arrays.toString(m.box()) + " " + m.data.get("motion") + " mass " + m.data.get("mass")
                        + " sweep " + java.util.Arrays.toString(m.sweepBox()) + " cells " + cells.size() + "#" + Long.toHexString(hash));
            } else if (m.is(Marker.JOINT) || m.is(Marker.PATH)) {
                lines.add(m.kind + " " + m.name + " at " + m.x + "," + m.y + "," + m.z + " " + m.data);
            }
        }
        return lines;
    }
}
