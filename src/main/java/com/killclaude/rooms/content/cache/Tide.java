package com.killclaude.rooms.content.cache;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The Cache's lagoon tide (docs/layers/cache/README.md §3): a ring of water (inner radius 46, outer 57,
 * excluding the dry south causeway) that rises from ankle-deep (39) to sand edge (43) over 4 seconds,
 * one layer per second, using source blocks without neighbor updates.
 */
public final class Tide {
    private Tide() {}

    public static final int INNER_RADIUS = 46;
    public static final int OUTER_RADIUS = 57;
    public static final int FLOOR_Y = 38;
    public static final int LOW_Y = 39;
    public static final int HIGH_Y = 43;
    public static final int MOVING_LAYERS = HIGH_Y - LOW_Y;
    public static final int CAUSEWAY_HALF_WIDTH = 6;
    public static final int TICKS_PER_LAYER = 20;
    public static final int MAX_MOVING_BLOCKS = 15_000;
    public static final int SET_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private static final List<BlockPos> RING_COLUMNS = buildRingColumns();
    private static final List<BlockPos> EDGE_SAMPLES = buildEdgeSamples();
    private static final Map<String, Ring> RINGS = new LinkedHashMap<>();
    private static boolean initialized;

    /** The columns {@link Cache} authors as lagoon. */
    private static List<BlockPos> buildRingColumns() {
        List<BlockPos> columns = new ArrayList<>();
        for (int dx = -OUTER_RADIUS; dx <= OUTER_RADIUS; dx++) {
            for (int dz = -OUTER_RADIUS; dz <= OUTER_RADIUS; dz++) {
                if (dz > 0 && Math.abs(dx) <= CAUSEWAY_HALF_WIDTH) continue;
                double dist = Math.hypot(dx, dz);
                if (dist >= INNER_RADIUS && dist <= OUTER_RADIUS - 0.5) {
                    columns.add(new BlockPos(dx, 0, dz));
                }
            }
        }
        return List.copyOf(columns);
    }

    private static List<BlockPos> buildEdgeSamples() {
        List<BlockPos> samples = new ArrayList<>();
        int count = 48;
        int[] radii = { INNER_RADIUS, OUTER_RADIUS };
        for (int i = 0; i < count; i++) {
            double angle = (2.0 * Math.PI * i) / count;
            for (int radius : radii) {
                int dx = (int) Math.round(Math.cos(angle) * radius);
                int dz = (int) Math.round(Math.sin(angle) * radius);
                if (dz > 0 && Math.abs(dx) <= CAUSEWAY_HALF_WIDTH) continue;
                samples.add(new BlockPos(dx, 0, dz));
            }
        }
        return List.copyOf(samples);
    }

    public static void init() {
        if (initialized) return;
        initialized = true;
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            for (Ring ring : List.copyOf(RINGS.values())) {
                if (ring.level().players().isEmpty()) continue;
                ring.tick();
            }
        });
        NeoForge.EVENT_BUS.addListener((LevelEvent.Unload event) -> {
            RINGS.values().removeIf(r -> r.level() == event.getLevel());
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> RINGS.clear());
    }

    /** Precomputed (dx, 0, dz) columns in the ring, excluding the dry south causeway. */
    public static List<BlockPos> ringColumns() {
        return RING_COLUMNS;
    }

    /** Total blocks written across a full 4-layer transition. */
    public static int movingBlockCount() {
        return RING_COLUMNS.size() * MOVING_LAYERS;
    }

    /** Registers a live tide ring to be ticked by {@link Tide}. */
    public static Ring register(String id, ServerLevel level, BlockPos center, int floorY) {
        Ring ring = new Ring(id, level, center, floorY);
        RINGS.put(id, ring);
        return ring;
    }

    public static @Nullable Ring get(String id) {
        return RINGS.get(id);
    }

    public static void unregister(String id) {
        RINGS.remove(id);
    }

    public static final class Ring {
        private final String id;
        private final ServerLevel level;
        private final BlockPos center;
        private final int floorY;

        private int currentWaterY;
        private boolean targetHigh;
        private boolean moving;
        private int tickCounter;
        private double lastLayerMs;
        private double maxLayerMs;
        private double lastTotalMs;
        private double currentTransitionMs;

        public Ring(String id, ServerLevel level, BlockPos center, int floorY) {
            this.id = id;
            this.level = level;
            this.center = center.immutable();
            this.floorY = floorY;
            this.currentWaterY = detectWaterY();
            this.targetHigh = this.currentWaterY >= highY();
        }

        private int detectWaterY() {
            if (RING_COLUMNS.isEmpty()) return lowY();
            BlockPos sample = RING_COLUMNS.get(0);
            int sx = center.getX() + sample.getX();
            int sz = center.getZ() + sample.getZ();
            BlockPos check = new BlockPos(sx, highY(), sz);
            if (!level.isLoaded(check)) return lowY();
            for (int y = highY(); y >= lowY(); y--) {
                if (level.getBlockState(new BlockPos(sx, y, sz)).is(Blocks.WATER)) {
                    return y;
                }
            }
            return lowY();
        }

        public String id() { return id; }
        public ServerLevel level() { return level; }
        public BlockPos center() { return center; }
        public int floorY() { return floorY; }
        public int lowY() { return floorY + (LOW_Y - FLOOR_Y); }
        public int highY() { return floorY + (HIGH_Y - FLOOR_Y); }
        public int currentWaterY() { return currentWaterY; }
        public boolean isHigh() { return currentWaterY >= highY(); }
        public boolean isMoving() { return moving; }
        public double lastLayerMs() { return lastLayerMs; }
        public double maxLayerMs() { return maxLayerMs; }
        public double lastTotalMs() { return lastTotalMs; }

        public void startToggle() {
            setTarget(!targetHigh);
        }

        public void setTarget(boolean high) {
            int targetY = high ? highY() : lowY();
            if (this.targetHigh == high && (this.moving || this.currentWaterY == targetY)) {
                return;
            }
            this.targetHigh = high;
            if (this.currentWaterY == targetY) {
                this.moving = false;
                return;
            }
            this.moving = true;
            this.tickCounter = 0;
            this.currentTransitionMs = 0;
            playStartCues(high);
        }

        public void setImmediate(boolean high) {
            this.moving = false;
            this.tickCounter = 0;
            this.targetHigh = high;

            BlockState water = Blocks.WATER.defaultBlockState();
            BlockState air = Blocks.AIR.defaultBlockState();
            double total = 0;

            if (high) {
                writeLayer(lowY(), water);
                for (int y = lowY() + 1; y <= highY(); y++) {
                    double ms = writeLayer(y, water);
                    lastLayerMs = ms;
                    if (ms > maxLayerMs) maxLayerMs = ms;
                    total += ms;
                }
                this.currentWaterY = highY();
            } else {
                for (int y = highY(); y > lowY(); y--) {
                    double ms = writeLayer(y, air);
                    lastLayerMs = ms;
                    if (ms > maxLayerMs) maxLayerMs = ms;
                    total += ms;
                }
                writeLayer(lowY(), water);
                this.currentWaterY = lowY();
            }
            this.lastTotalMs = total;
            this.currentTransitionMs = total;
        }

        /** Advances the tide by one tick; returns true when a horizontal water layer was written. */
        public boolean tick() {
            if (!moving) return false;
            tickCounter++;
            if (tickCounter < TICKS_PER_LAYER) return false;
            tickCounter = 0;

            int targetY = targetHigh ? highY() : lowY();
            if (currentWaterY == targetY) {
                moving = false;
                return false;
            }

            double ms;
            if (targetHigh) {
                currentWaterY++;
                ms = writeLayer(currentWaterY, Blocks.WATER.defaultBlockState());
            } else {
                ms = writeLayer(currentWaterY, Blocks.AIR.defaultBlockState());
                currentWaterY--;
            }

            lastLayerMs = ms;
            if (ms > maxLayerMs) maxLayerMs = ms;
            currentTransitionMs += ms;
            lastTotalMs = currentTransitionMs;

            spawnFoam(currentWaterY + 1);

            if (currentWaterY == targetY) {
                moving = false;
            }
            return true;
        }

        public void resetStats() {
            lastLayerMs = 0;
            maxLayerMs = 0;
            lastTotalMs = 0;
            currentTransitionMs = 0;
        }

        public void cleanup() {
            setImmediate(false);
        }

        public String statusLine() {
            String state = moving
                    ? (targetHigh ? "RISING" : "FALLING")
                    : (isHigh() ? "HIGH" : "LOW");
            double serverMspt = level.getServer().getAverageTickTimeNanos() / 1_000_000.0;
            return String.format(
                    Locale.ROOT,
                    "Tide: %s | y=%d | layer %.2f ms (max %.2f ms) | server %.2f ms/tick",
                    state,
                    currentWaterY,
                    lastLayerMs,
                    maxLayerMs,
                    serverMspt);
        }

        private double writeLayer(int y, BlockState state) {
            long start = System.nanoTime();
            int cx = center.getX();
            int cz = center.getZ();
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int i = 0, n = RING_COLUMNS.size(); i < n; i++) {
                BlockPos col = RING_COLUMNS.get(i);
                pos.set(cx + col.getX(), y, cz + col.getZ());
                if (!level.isLoaded(pos)) continue;
                BlockState was = level.getBlockState(pos);
                // What stands in the lagoon stays.
                if (was.isAir() || was.is(Blocks.WATER)) level.setBlock(pos, state, SET_FLAGS);
            }
            return (System.nanoTime() - start) / 1_000_000.0;
        }

        private void playStartCues(boolean rising) {
            float pitch = rising ? 0.85f : 0.65f;
            level.playSound(
                    null,
                    center.getX() + 0.5,
                    highY() + 1.0,
                    center.getZ() + 0.5,
                    SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(0).value(),
                    SoundSource.AMBIENT,
                    6.0f,
                    pitch);
            spawnFoam(currentWaterY + 1);
        }

        private void spawnFoam(int y) {
            int cx = center.getX();
            int cz = center.getZ();
            double py = y + 0.15;
            for (int i = 0, n = EDGE_SAMPLES.size(); i < n; i++) {
                BlockPos sample = EDGE_SAMPLES.get(i);
                double px = cx + sample.getX() + 0.5;
                double pz = cz + sample.getZ() + 0.5;
                level.sendParticles(ParticleTypes.SPLASH, px, py, pz, 4, 0.4, 0.15, 0.4, 0.05);
                level.sendParticles(ParticleTypes.BUBBLE_POP, px, py, pz, 3, 0.35, 0.1, 0.35, 0.02);
            }
        }
    }
}
