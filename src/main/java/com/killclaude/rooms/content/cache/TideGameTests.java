package com.killclaude.rooms.content.cache;

import com.killclaude.KillClaude;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Timing, block-budget, and zero-leftover cleanup checks for The Cache's lagoon tide engine. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class TideGameTests {
    private TideGameTests() {}

    /** Full-size lagoon ring stays within the 15,000 moving-block budget. */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void cacheTideBlockCountUnderLimit(GameTestHelper helper) {
        int moving = Tide.movingBlockCount();
        helper.assertTrue(
                moving > 10_000 && moving <= Tide.MAX_MOVING_BLOCKS,
                "expected 10,000 < movingBlockCount <= " + Tide.MAX_MOVING_BLOCKS + ", got " + moving);
        helper.succeed();
    }

    /** Full low -> high -> low cycle logs per-layer and max ms, leaves water only at lowY, and cleans up. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void cacheTideCycleTimingAndCleanup(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = helper.absolutePos(new BlockPos(64, 10, 64));
        int floorY = center.getY();
        List<BlockPos> columns = Tide.ringColumns();

        // Ensure every chunk touched by the ring is loaded before timing.
        int minChunkX = (center.getX() - Tide.OUTER_RADIUS) >> 4;
        int maxChunkX = (center.getX() + Tide.OUTER_RADIUS) >> 4;
        int minChunkZ = (center.getZ() - Tide.OUTER_RADIUS) >> 4;
        int maxChunkZ = (center.getZ() + Tide.OUTER_RADIUS) >> 4;
        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                level.getChunk(cx, cz);
            }
        }

        Tide.Ring ring = new Tide.Ring("gametest", level, center, floorY);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        try {
            // Lay a test floor under the ring and start at clean low tide.
            BlockState sand = Blocks.SAND.defaultBlockState();
            for (BlockPos col : columns) {
                pos.set(center.getX() + col.getX(), floorY, center.getZ() + col.getZ());
                level.setBlock(pos, sand, Tide.SET_FLAGS);
            }
            ring.setImmediate(false);
            ring.resetStats();

            helper.assertTrue(!ring.isHigh(), "ring should start at low tide");
            helper.assertTrue(!ring.isMoving(), "ring should not be moving initially");
            helper.assertTrue(ring.currentWaterY() == ring.lowY(), "currentWaterY should equal lowY");

            // Low -> high (4 layers over 80 ticks).
            ring.startToggle();
            helper.assertTrue(ring.isMoving(), "ring should be moving after startToggle (rise)");
            List<String> riseLayerMs = new ArrayList<>();
            int maxTicks = Tide.MOVING_LAYERS * Tide.TICKS_PER_LAYER + 5;
            int riseTicks = 0;
            while (ring.isMoving() && riseTicks < maxTicks) {
                if (ring.tick()) {
                    riseLayerMs.add(String.format(Locale.ROOT, "%.2f", ring.lastLayerMs()));
                }
                riseTicks++;
            }
            helper.assertTrue(!ring.isMoving(), "ring should finish rising within " + maxTicks + " ticks");
            helper.assertTrue(ring.isHigh(), "ring should be high after rising");
            helper.assertTrue(ring.currentWaterY() == ring.highY(), "currentWaterY should equal highY");
            helper.assertTrue(riseLayerMs.size() == Tide.MOVING_LAYERS, "expected " + Tide.MOVING_LAYERS + " rising layers, got " + riseLayerMs.size());

            // Verify every column has water source blocks from lowY through highY at high tide.
            for (BlockPos col : columns) {
                for (int y = ring.lowY(); y <= ring.highY(); y++) {
                    pos.set(center.getX() + col.getX(), y, center.getZ() + col.getZ());
                    BlockState state = level.getBlockState(pos);
                    helper.assertTrue(
                            state.is(Blocks.WATER) && state.getFluidState().isSource(),
                            "expected water source at high tide " + pos.toShortString() + ", got " + state);
                }
            }

            // High -> low (4 layers over 80 ticks).
            ring.startToggle();
            helper.assertTrue(ring.isMoving(), "ring should be moving after startToggle (fall)");
            List<String> fallLayerMs = new ArrayList<>();
            int fallTicks = 0;
            while (ring.isMoving() && fallTicks < maxTicks) {
                if (ring.tick()) {
                    fallLayerMs.add(String.format(Locale.ROOT, "%.2f", ring.lastLayerMs()));
                }
                fallTicks++;
            }
            helper.assertTrue(!ring.isMoving(), "ring should finish falling within " + maxTicks + " ticks");
            helper.assertTrue(!ring.isHigh(), "ring should be low after falling");
            helper.assertTrue(ring.currentWaterY() == ring.lowY(), "currentWaterY should equal lowY after falling");
            helper.assertTrue(fallLayerMs.size() == Tide.MOVING_LAYERS, "expected " + Tide.MOVING_LAYERS + " falling layers, got " + fallLayerMs.size());

            KillClaude.LOGGER.info(
                    "[cache] tide timing: columns={}, movingBlocks={}, riseMs=[{}], fallMs=[{}], maxLayerMs={}, lastTotalMs={}",
                    columns.size(),
                    Tide.movingBlockCount(),
                    String.join(", ", riseLayerMs),
                    String.join(", ", fallLayerMs),
                    String.format(Locale.ROOT, "%.2f", ring.maxLayerMs()),
                    String.format(Locale.ROOT, "%.2f", ring.lastTotalMs()));

            // Assert all columns have water at lowY and air at lowY+1..highY after returning to low.
            for (BlockPos col : columns) {
                pos.set(center.getX() + col.getX(), ring.lowY(), center.getZ() + col.getZ());
                BlockState lowState = level.getBlockState(pos);
                helper.assertTrue(
                        lowState.is(Blocks.WATER) && lowState.getFluidState().isSource(),
                        "expected water source at lowY " + pos.toShortString() + ", got " + lowState);
                for (int y = ring.lowY() + 1; y <= ring.highY(); y++) {
                    pos.set(center.getX() + col.getX(), y, center.getZ() + col.getZ());
                    BlockState aboveState = level.getBlockState(pos);
                    helper.assertTrue(
                            aboveState.isAir(),
                            "expected air above lowY at " + pos.toShortString() + ", got " + aboveState);
                }
            }

            // Also verify cleanup() works cleanly from high tide.
            ring.setImmediate(true);
            ring.cleanup();
            helper.assertTrue(!ring.isHigh() && !ring.isMoving(), "cleanup() should reset to idle low tide");
            for (BlockPos col : columns) {
                for (int y = ring.lowY() + 1; y <= ring.highY(); y++) {
                    pos.set(center.getX() + col.getX(), y, center.getZ() + col.getZ());
                    helper.assertTrue(
                            level.getBlockState(pos).isAir(),
                            "expected air after cleanup() at " + pos.toShortString());
                }
            }
        } finally {
            // Remove all blocks placed by this test so nothing is left behind.
            BlockState air = Blocks.AIR.defaultBlockState();
            for (int y = ring.highY(); y >= floorY; y--) {
                for (BlockPos col : columns) {
                    pos.set(center.getX() + col.getX(), y, center.getZ() + col.getZ());
                    level.setBlock(pos, air, Tide.SET_FLAGS);
                }
            }
        }

        helper.succeed();
    }
}
