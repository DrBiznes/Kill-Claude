package com.killclaude.rooms.level;

import com.killclaude.rooms.sculpt.Volume;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Where a player can get to on foot with Double Jump, on a site's volume. The moves are a little short
 * of what a player can do: two blocks up, a gap of four. Water is swum, ladders are climbed, and
 * {@link Site.Route}s stand in for rides and pushes. Falling into a pit volume is not a move.
 */
public final class Reachable {
    private static final int UP = 2, MAX_DROP = 40;
    /** One more than the widest level gap: 4 for everyone, 15 for someone chaining double jumps with any number of Tail Calls (combat/Momentum). */
    public static final int EVERYONE = 5, FASTEST = 16;
    private static final int FALL_EXTRA = 5;

    private final Site site;
    private final Volume v;
    private final int floor;
    private final int range;
    private final boolean rides;
    private Long2ObjectOpenHashMap<LongArrayList> links;
    private final LongOpenHashSet doors = new LongOpenHashSet();
    private final Long2LongOpenHashMap from = new Long2LongOpenHashMap();

    public Reachable(Site site) {
        this(site, EVERYONE, true);
    }

    /** @param rides whether the site's {@link Site.Route}s count */
    public Reachable(Site site, int range, boolean rides) {
        this.site = site;
        this.range = range;
        this.rides = rides;
        this.v = site.volume;
        this.floor = v.bounds()[1];
        for (Site.Door door : site.doors.values()) for (BlockPos cell : door.cells()) doors.add(cell.asLong());
    }

    /** Doors count as open: whether a fight or a puzzle opens them is not this check's business. */
    private boolean open(int x, int y, int z) {
        return v.isOpen(x, y, z) || doors.contains(BlockPos.asLong(x, y, z));
    }

    private boolean wet(int x, int y, int z) {
        BlockState state = v.get(x, y, z);
        return state != null && !state.getFluidState().isEmpty();
    }

    private boolean ladder(int x, int y, int z) {
        BlockState state = v.get(x, y, z);
        return state != null && state.getBlock() instanceof LadderBlock;
    }

    public boolean standable(int x, int y, int z) {
        if (!open(x, y, z) && !ladder(x, y, z)) return false;
        // Feet inside a low block (a slab, a stair) are handled by standing on the block above it.
        if (!open(x, y + 1, z) && !ladder(x, y + 1, z)) return false;
        if (open(x, y - 1, z) && !wet(x, y, z) && !ladder(x, y, z)) return false;
        for (AABB pit : site.pits) if (pit.contains(x + 0.5, y + 0.1, z + 0.5)) return false;
        return true;
    }

    public Reachable flood(BlockPos start) {
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        Long2ObjectOpenHashMap<List<BlockPos>> routes = new Long2ObjectOpenHashMap<>();
        for (Site.Route route : rides ? site.routes : List.<Site.Route>of()) {
            // Leaving from anywhere right next to the marked spot counts.
            for (BlockPos p : BlockPos.betweenClosed(route.from().offset(-1, -1, -1), route.from().offset(1, 1, 1))) {
                routes.computeIfAbsent(p.asLong(), k -> new ArrayList<>()).add(route.to());
            }
        }
        // Lifts inside the level: standing in one takes you to where it goes.
        for (Site.Portal portal : site.portals) {
            Site.Arrival to = site.arrivals.get(portal.to());
            if (to == null) continue;
            BlockPos.betweenClosed(BlockPos.containing(portal.volume().getMinPosition()), BlockPos.containing(portal.volume().getMaxPosition().subtract(0.1, 0.1, 0.1)))
                    .forEach(p -> routes.computeIfAbsent(p.asLong(), k -> new ArrayList<>()).add(BlockPos.containing(to.pos())));
        }
        from.put(start.asLong(), start.asLong());
        queue.enqueue(start.asLong());
        while (!queue.isEmpty()) {
            long at = queue.dequeueLong();
            int ax = BlockPos.getX(at), ay = BlockPos.getY(at), az = BlockPos.getZ(at);
            for (BlockPos to : routes.getOrDefault(at, List.of())) add(to.asLong(), at, queue);
            if (ladder(ax, ay, az) || wet(ax, ay, az)) {
                for (int dy = -1; dy <= 1; dy += 2) if (standable(ax, ay + dy, az)) add(BlockPos.asLong(ax, ay + dy, az), at, queue);
            }
            int widest = far(-MAX_DROP);
            for (int dx = -widest; dx <= widest; dx++) {
                for (int dz = -widest; dz <= widest; dz++) {
                    if ((dx == 0 && dz == 0) || dx * dx + dz * dz > (widest + 0.5) * (widest + 0.5)) continue;
                    for (int y = ay + UP; y >= Math.max(floor, ay - MAX_DROP); y--) {
                        int x = ax + dx, z = az + dz;
                        if (!open(x, y, z)) {
                            // Coming down this column, the first thing met is where you land.
                            if (y <= ay) break;
                            continue;
                        }
                        if (!standable(x, y, z)) continue;
                        double far = far(y - ay) + 0.5;
                        if (dx * dx + dz * dz > far * far) {
                            if (y <= ay) break;
                            continue;
                        }
                        long to = BlockPos.asLong(x, y, z);
                        if ((links != null || !from.containsKey(to)) && clear(ax, ay, az, x, y, z)) add(to, at, queue);
                        break;
                    }
                }
            }
        }
        return this;
    }

    /** How far a jump to {@code up} blocks higher goes. Speed takes you less far up and further down; the careful figure is the same everywhere. */
    private int far(int up) {
        if (range <= EVERYONE) return range;
        return up > 0 ? range - 3 * up : range + Math.min(FALL_EXTRA, -up / 2);
    }

    private void add(long to, long at, LongArrayFIFOQueue queue) {
        if (links != null) links.computeIfAbsent(to, k -> new LongArrayList()).add(at);
        if (from.containsKey(to)) return;
        from.put(to, at);
        queue.enqueue(to);
    }

    private boolean clear(int ax, int ay, int az, int bx, int by, int bz) {
        int top = Math.max(ay, by), dx = bx - ax, dz = bz - az, steps = Math.max(Math.abs(dx), Math.abs(dz));
        int height = steps > 1 || by > ay ? 3 : 2;
        for (int y = ay + 1; y < top + height; y++) if (!open(ax, y, az)) return false;
        for (int y = by + 1; y < top + height; y++) if (!open(bx, y, bz)) return false;
        for (int i = 1; i < steps * 2; i++) {
            double t = i / (steps * 2.0);
            int x = (int) Math.floor(ax + 0.5 + dx * t), z = (int) Math.floor(az + 0.5 + dz * t);
            if ((x == ax && z == az) || (x == bx && z == bz)) continue;
            for (int y = top; y < top + height; y++) if (!open(x, y, z)) return false;
        }
        return true;
    }

    /**
     * Every spot you can get to but not back from: ledges under a cliff's rim, the gap behind a machine. Call instead
     * of {@link #flood}.
     */
    public LongOpenHashSet traps(BlockPos start) {
        links = new Long2ObjectOpenHashMap<>();
        flood(start);
        LongOpenHashSet good = new LongOpenHashSet();
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        for (long key : from.keySet()) {
            double x = BlockPos.getX(key) + 0.5, y = BlockPos.getY(key) + 0.1, z = BlockPos.getZ(key) + 0.5;
            boolean out = key == start.asLong() || site.launches.stream().anyMatch(l -> l.pad().contains(x, y, z))
                    || site.portals.stream().anyMatch(p -> p.to().equals("back") && p.volume().contains(x, y, z));
            if (out && good.add(key)) queue.enqueue(key);
        }
        while (!queue.isEmpty()) {
            LongArrayList before = links.get(queue.dequeueLong());
            if (before != null) for (long key : before) if (good.add(key)) queue.enqueue(key);
        }
        LongOpenHashSet traps = new LongOpenHashSet(from.keySet());
        traps.removeAll(good);
        links = null;
        return traps;
    }

    /** The jumps on the way to a spot that not everyone can make, for saying how speed got there. */
    public String bigJumps(BlockPos near) {
        StringBuilder out = new StringBuilder();
        for (long at = nearest(near).asLong(), before; (before = from.get(at)) != at; at = before) {
            BlockPos a = BlockPos.of(before), b = BlockPos.of(at);
            if (Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ()) <= EVERYONE + 0.5) continue;
            out.insert(0, (out.isEmpty() ? "" : "; ")).insert(0, a.toShortString() + " to " + b.toShortString());
        }
        return out.toString();
    }

    public boolean reached(BlockPos pos) {
        return from.containsKey(pos.asLong());
    }

    /** Someone who got near could touch it: a reached spot within two blocks. */
    public boolean canTouch(BlockPos pos) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-2, -2, -2), pos.offset(2, 2, 2))) if (from.containsKey(p.asLong())) return true;
        return false;
    }

    public boolean touches(AABB box) {
        for (long key : from.keySet()) {
            if (box.contains(BlockPos.getX(key) + 0.5, BlockPos.getY(key) + 0.1, BlockPos.getZ(key) + 0.5)) return true;
        }
        return false;
    }

    public List<BlockPos> all() {
        List<BlockPos> out = new ArrayList<>();
        for (long key : from.keySet()) out.add(BlockPos.of(key));
        return out;
    }

    public int count() {
        return from.size();
    }

    /** The reached spot nearest to a place, for saying where a route breaks. */
    public BlockPos nearest(BlockPos pos) {
        long best = 0;
        double dist = Double.MAX_VALUE;
        for (long key : from.keySet()) {
            double d = BlockPos.of(key).distSqr(pos);
            if (d < dist) {
                dist = d;
                best = key;
            }
        }
        return BlockPos.of(best);
    }
}
