package com.killclaude.rooms.level;

import com.killclaude.rooms.sculpt.Volume;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.DoorBlock;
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
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private final Site site;
    private final Volume v;
    private final int floor;
    private final int range;
    private final boolean rides;
    private Long2ObjectOpenHashMap<LongArrayList> links;
    private final Grid open, wet, ladder;
    /** Where a way down a column can end or be stopped: every cell that is not open, and every spot to stand. */
    private final Grid stops;
    private final Long2LongOpenHashMap from = new Long2LongOpenHashMap();
    /** The keys of {@link #from}, quicker to ask. */
    private final Grid been;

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
        this.open = new Grid(v.bounds(), true);
        this.wet = new Grid(v.bounds(), false);
        this.ladder = new Grid(v.bounds(), false);
        read();
        for (Site.Door door : site.doors.values()) for (BlockPos cell : door.cells()) open.set(cell.getX(), cell.getY(), cell.getZ(), true);
        this.stops = new Grid(v.bounds(), false);
        this.been = new Grid(v.bounds(), false);
        findStops();
    }

    /**
     * One yes or no for every cell of the level, a bit each. The search asks about the same cells hundreds of times, and
     * working out a block's shape each time took most of the game tests' time. Columns lie next to each other along z, as
     * {@link #flood} walks them: across, nearly every look was a cache miss.
     */
    private static final class Grid {
        private final int x0, y0, z0, wide, high, deep, words;
        private final long[] bits;
        private final boolean outside;

        Grid(int[] box, boolean outside) {
            x0 = box[0];
            y0 = box[1];
            z0 = box[2];
            wide = box[3] - x0 + 1;
            // Room to stand on the topmost block.
            high = box[4] - y0 + 1 + 3;
            deep = box[5] - z0 + 1;
            words = high + 63 >> 6;
            bits = new long[Math.multiplyExact(Math.multiplyExact(wide, deep), words)];
            this.outside = outside;
            if (outside) java.util.Arrays.fill(bits, -1L);
        }

        boolean at(int x, int y, int z) {
            x -= x0;
            y -= y0;
            z -= z0;
            if (x < 0 || y < 0 || z < 0 || x >= wide || y >= high || z >= deep) return outside;
            return (bits[(x * deep + z) * words + (y >> 6)] >>> (y & 63) & 1) != 0;
        }

        /** The highest cell that is set, from {@code y} down to {@code low}, or less than {@code low} if none is. */
        int down(int x, int y, int z, int low) {
            x -= x0;
            z -= z0;
            if (x < 0 || z < 0 || x >= wide || z >= deep) return low - 1;
            int top = Math.min(y - y0, high - 1), column = (x * deep + z) * words;
            if (top < 0) return low - 1;
            int word = top >> 6;
            long some = bits[column + word] & -1L >>> (63 - (top & 63));
            while (some == 0) {
                if (--word < 0 || (word << 6) + 63 + y0 < low) return low - 1;
                some = bits[column + word];
            }
            return (word << 6) + 63 - Long.numberOfLeadingZeros(some) + y0;
        }

        void set(int x, int y, int z, boolean value) {
            x -= x0;
            y -= y0;
            z -= z0;
            if (x < 0 || y < 0 || z < 0 || x >= wide || y >= high || z >= deep) return;
            int word = (x * deep + z) * words + (y >> 6);
            if (value) bits[word] |= 1L << (y & 63);
            else bits[word] &= ~(1L << (y & 63));
        }
    }

    private void read() {
        // Not through the volume: it remembers its last section, so two searches at once would trip each other up.
        Map<BlockState, Boolean> shapeless = new IdentityHashMap<>();
        v.forEachSection((key, states) -> {
            int sx = SectionPos.x(key) << 4, sy = SectionPos.y(key) << 4, sz = SectionPos.z(key) << 4;
            for (int i = 0; i < 4096; i++) {
                BlockState state = states[i];
                if (state == null || state.isAir()) continue;
                int x = sx + (i & 15), y = sy + (i >> 8), z = sz + (i >> 4 & 15);
                if (!shapeless.computeIfAbsent(state, k -> ajar(k) || k.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty())) open.set(x, y, z, false);
                if (!state.getFluidState().isEmpty()) wet.set(x, y, z, true);
                if (state.getBlock() instanceof LadderBlock) ladder.set(x, y, z, true);
            }
        });
    }

    /** A house door that stands open: thin enough to walk past. */
    private static boolean ajar(BlockState state) {
        return state.getBlock() instanceof DoorBlock && state.getValue(DoorBlock.OPEN);
    }

    /** Doors count as open: whether a fight or a puzzle opens them is not this check's business. */
    private void findStops() {
        for (int x = 0; x < open.wide; x++) {
            for (int z = 0; z < open.deep; z++) {
                int column = (x * open.deep + z) * open.words;
                // Below the lowest cell it is open.
                long under = 1;
                for (int w = 0; w < open.words; w++) {
                    long free = open.bits[column + w];
                    // What standable() asks of the cell itself and of the one below, 64 cells at a time.
                    long maybe = (free | ladder.bits[column + w]) & (~(free << 1 | under) | wet.bits[column + w] | ladder.bits[column + w]);
                    under = free >>> 63;
                    long found = ~free;
                    while (maybe != 0) {
                        int bit = Long.numberOfTrailingZeros(maybe);
                        maybe &= maybe - 1;
                        if (standable(x + open.x0, (w << 6) + bit + open.y0, z + open.z0)) found |= 1L << bit;
                    }
                    stops.bits[column + w] = found;
                }
            }
        }
    }

    private boolean open(int x, int y, int z) {
        return open.at(x, y, z);
    }

    private boolean wet(int x, int y, int z) {
        return wet.at(x, y, z);
    }

    private boolean ladder(int x, int y, int z) {
        return ladder.at(x, y, z);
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
        been.set(start.getX(), start.getY(), start.getZ(), true);
        queue.enqueue(start.asLong());
        while (!queue.isEmpty()) {
            long at = queue.dequeueLong();
            int ax = BlockPos.getX(at), ay = BlockPos.getY(at), az = BlockPos.getZ(at);
            for (BlockPos to : routes.getOrDefault(at, List.of())) add(to.asLong(), at, queue);
            if (ladder(ax, ay, az) || wet(ax, ay, az)) {
                for (int dy = -1; dy <= 1; dy += 2) if (standable(ax, ay + dy, az)) add(BlockPos.asLong(ax, ay + dy, az), at, queue);
            }
            // Swimming along under something that keeps one from the surface, as planks and lily pads do.
            if (wet(ax, ay, az)) {
                for (int[] by : SIDES) if (wet(ax + by[0], ay, az + by[1]) && standable(ax + by[0], ay, az + by[1])) add(BlockPos.asLong(ax + by[0], ay, az + by[1]), at, queue);
            }
            int widest = far(-MAX_DROP);
            for (int dx = -widest; dx <= widest; dx++) {
                for (int dz = -widest; dz <= widest; dz++) {
                    if ((dx == 0 && dz == 0) || dx * dx + dz * dz > (widest + 0.5) * (widest + 0.5)) continue;
                    int x = ax + dx, z = az + dz, low = Math.max(floor, ay - MAX_DROP);
                    for (int y = stops.down(x, ay + UP, z, low); y >= low; y = stops.down(x, y - 1, z, low)) {
                        // An open cell among the stops is one to stand on, that is why it is there.
                        if (!open(x, y, z)) {
                            if (!ladder(x, y, z)) {
                                // Coming down this column, the first thing met is where you land.
                                if (y <= ay) break;
                                continue;
                            }
                            if (!standable(x, y, z)) continue;
                        }
                        double far = far(y - ay) + 0.5;
                        if (dx * dx + dz * dz > far * far) {
                            if (y <= ay) break;
                            continue;
                        }
                        if ((links != null || !been.at(x, y, z)) && clear(ax, ay, az, x, y, z)) add(BlockPos.asLong(x, y, z), at, queue);
                        // A ladder can be taken at any height, so look at its lower rungs too.
                        if (y > ay && ladder(x, y, z)) continue;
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
        been.set(BlockPos.getX(to), BlockPos.getY(to), BlockPos.getZ(to), true);
        queue.enqueue(to);
    }

    /** Room for a body on the way from one spot to the next. A ladder at either end is something to get on or off, not a wall. */
    private boolean clear(int ax, int ay, int az, int bx, int by, int bz) {
        int top = Math.max(ay, by), dx = bx - ax, dz = bz - az, steps = Math.max(Math.abs(dx), Math.abs(dz));
        int height = steps > 1 || by > ay ? 3 : 2;
        for (int y = ay + 1; y < top + height; y++) if (!open(ax, y, az) && !ladder(ax, y, az)) return false;
        for (int y = by + 1; y < top + height; y++) if (!open(bx, y, bz) && !ladder(bx, y, bz)) return false;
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
