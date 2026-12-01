package com.killclaude.rooms.bake;

import com.killclaude.rooms.shell.ShellResult;
import com.killclaude.rooms.shell.Zone;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;

/**
 * Walk-and-jump reachability (ROOM_KIT §9b): a flood fill over the blocks a player can stand on.
 * The moves are deliberately a little short of what a player can really do, so "reachable" here
 * means reachable in play. What it says is unreachable may only need a move it does not model yet
 * (hookshot, wall kick, moving platforms).
 *
 * <p>A move goes from one standing block to another within {@code gap + 1} blocks, up at most
 * {@code jumpUp} or down any distance, with a clear lane between them three blocks high. A fall
 * into a pit zone is not a move: that is the pit rule's respawn.
 */
public final class Reach {
    /** Everyone has Double Jump (ROOMS §4a): two blocks up, a four-block gap. Without it: one up, a two-block gap. */
    public static final int DOUBLE_JUMP_UP = 2, DOUBLE_JUMP_GAP = 4, PLAIN_JUMP_UP = 1, PLAIN_JUMP_GAP = 2;
    private static final int MAX_DROP = 24;

    private final Canvas c;
    private final ShellResult r;
    private final int jumpUp, gap;
    /** Standing block -> the standing block it was reached from. The start maps to itself. */
    private final Long2LongOpenHashMap from = new Long2LongOpenHashMap();

    public Reach(Canvas canvas, ShellResult shell, int jumpUp, int gap) {
        this.c = canvas;
        this.r = shell;
        this.jumpUp = jumpUp;
        this.gap = gap;
    }

    /** Feet and head free, something solid underneath, and not down in a pit. */
    public boolean standable(int x, int y, int z) {
        if (c.get(x, y - 1, z) == null || c.isOpen(x, y - 1, z)) return false;
        if (!c.isOpen(x, y, z) || !c.isOpen(x, y + 1, z)) return false;
        Zone zone = r.zoneAt(x, z);
        return zone == null || !zone.isPit() || y >= zone.floor();
    }

    /** Hand-marked moves the model lacks (a lift ride, a climb over a pushed crate): {x0, y0, z0, x1, y1, z1}, one way. */
    private final List<int[]> routes = new ArrayList<>();
    private int routesUsed;

    public void routes(List<int[]> routes) {
        this.routes.addAll(routes);
    }

    /** How many hand-marked routes the flood took. */
    public int routesUsed() {
        return routesUsed;
    }

    public void flood(int x, int y, int z) {
        if (!standable(x, y, z)) return;
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        long start = BlockPos.asLong(x, y, z);
        from.put(start, start);
        queue.enqueue(start);
        int range = gap + 1;
        while (!queue.isEmpty()) {
            long at = queue.dequeueLong();
            int ax = BlockPos.getX(at), ay = BlockPos.getY(at), az = BlockPos.getZ(at);
            // A route's far end need not be a standing block on the canvas (the top of a lift's run):
            // it is a place to move on from all the same.
            for (int[] route : routes) {
                if (route[0] != ax || route[1] != ay || route[2] != az) continue;
                long to = BlockPos.asLong(route[3], route[4], route[5]);
                if (from.containsKey(to)) continue;
                from.put(to, at);
                queue.enqueue(to);
                routesUsed++;
            }
            for (int dx = -range; dx <= range; dx++) {
                for (int dz = -range; dz <= range; dz++) {
                    if (dx == 0 && dz == 0) continue;
                    if (dx * dx + dz * dz > (range + 0.5) * (range + 0.5)) continue;
                    for (int by = ay + jumpUp; by >= ay - MAX_DROP && by >= c.minY(); by--) {
                        int bx = ax + dx, bz = az + dz;
                        long to = BlockPos.asLong(bx, by, bz);
                        if (from.containsKey(to) || !standable(bx, by, bz)) continue;
                        if (!clear(ax, ay, az, bx, by, bz)) continue;
                        from.put(to, at);
                        queue.enqueue(to);
                    }
                }
            }
        }
    }

    /** Is the lane from a to b free: three high above the higher of the two, in every column on the way. */
    private boolean clear(int ax, int ay, int az, int bx, int by, int bz) {
        int top = Math.max(ay, by);
        int dx = bx - ax, dz = bz - az;
        int steps = Math.max(Math.abs(dx), Math.abs(dz));
        boolean jump = steps > 1 || by > ay;
        int height = jump ? 3 : 2;
        // Leaving a: room to rise. Arriving at b: room to come down.
        for (int y = ay; y < top + height; y++) {
            if (!c.isOpen(ax, y, az)) return false;
        }
        for (int y = by; y < top + height; y++) {
            if (!c.isOpen(bx, y, bz)) return false;
        }
        // Columns in between, sampled twice per block so a diagonal does not slip between two corners.
        for (int i = 1; i < steps * 2; i++) {
            double t = i / (steps * 2.0);
            int x0 = (int) Math.floor(ax + 0.5 + dx * t - 0.3), x1 = (int) Math.floor(ax + 0.5 + dx * t + 0.3);
            int z0 = (int) Math.floor(az + 0.5 + dz * t - 0.3), z1 = (int) Math.floor(az + 0.5 + dz * t + 0.3);
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    if ((x == ax && z == az) || (x == bx && z == bz)) continue;
                    for (int y = top; y < top + height; y++) {
                        if (!c.isOpen(x, y, z)) return false;
                    }
                }
            }
        }
        return true;
    }

    public boolean reached(int x, int y, int z) {
        return from.containsKey(BlockPos.asLong(x, y, z));
    }

    /** Can a player who got somewhere touch this block: a reached standing block within two blocks of it. */
    public boolean canTouch(int x, int y, int z) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -2; dy <= 1; dy++) {
                    if (reached(x + dx, y + dy, z + dz)) return true;
                }
            }
        }
        return false;
    }

    public int count() {
        return from.size();
    }

    /** The standing blocks from the start to this one, or an empty list if it was not reached. */
    public List<int[]> path(int x, int y, int z) {
        List<int[]> path = new ArrayList<>();
        long at = BlockPos.asLong(x, y, z);
        if (!from.containsKey(at)) return path;
        while (true) {
            path.add(new int[] {BlockPos.getX(at), BlockPos.getY(at), BlockPos.getZ(at)});
            long before = from.get(at);
            if (before == at) break;
            at = before;
        }
        Collections.reverse(path);
        return path;
    }
}
