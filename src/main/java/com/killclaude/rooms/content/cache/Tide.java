package com.killclaude.rooms.content.cache;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;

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
    public static final int CAUSEWAY_HALF_WIDTH = 5;
    public static final int TICKS_PER_LAYER = 20;
    public static final int MAX_MOVING_BLOCKS = 15_000;
    public static final int SET_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    public static void init() {}

    /** Precomputed (dx, 0, dz) columns in the ring, excluding the dry south causeway. */
    public static List<BlockPos> ringColumns() {
        return List.of();
    }

    /** Total blocks written across a full 4-layer transition. */
    public static int movingBlockCount() {
        return ringColumns().size() * MOVING_LAYERS;
    }

    /** Registers a live tide ring to be ticked by {@link Tide}. */
    public static Ring register(String id, ServerLevel level, BlockPos center, int floorY) {
        return new Ring(id, level, center, floorY);
    }

    public static void unregister(String id) {}

    public static final class Ring {
        private final String id;
        private final ServerLevel level;
        private final BlockPos center;
        private final int floorY;

        public Ring(String id, ServerLevel level, BlockPos center, int floorY) {
            this.id = id;
            this.level = level;
            this.center = center.immutable();
            this.floorY = floorY;
        }

        public String id() { return id; }
        public ServerLevel level() { return level; }
        public BlockPos center() { return center; }
        public int floorY() { return floorY; }
        public int lowY() { return floorY + (LOW_Y - FLOOR_Y); }
        public int highY() { return floorY + (HIGH_Y - FLOOR_Y); }
        public int currentWaterY() { return lowY(); }
        public boolean isHigh() { return false; }
        public boolean isMoving() { return false; }
        public double lastLayerMs() { return 0; }
        public double maxLayerMs() { return 0; }
        public double lastTotalMs() { return 0; }

        public void startToggle() {}
        public void setTarget(boolean high) {}
        public void setImmediate(boolean high) {}
        public boolean tick() { return false; }
        public void resetStats() {}
        public void cleanup() {}
        public String statusLine() { return "Tide: LOW (0.00 ms)"; }
    }
}
