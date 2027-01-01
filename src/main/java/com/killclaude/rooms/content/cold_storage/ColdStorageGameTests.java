package com.killclaude.rooms.content.cold_storage;

import com.killclaude.KillClaude;
import com.killclaude.rooms.content.cold_storage.built.lighthouse.Lighthouse;
import com.killclaude.rooms.content.cold_storage.built.lighthouse.Slide;
import com.killclaude.rooms.level.LevelChecks;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Reachable;
import com.killclaude.rooms.level.SecretChecks;
import com.killclaude.rooms.level.Site;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Cold Storage's ground, before its buildings are there. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class ColdStorageGameTests {
    private ColdStorageGameTests() {}

    /** Barrels let go at the top of the cooperage come down both ramps, turn round between them, and reach the counterweight. */
    @GameTest(template = "empty", batch = "sable", timeoutTicks = 700)
    public static void barrelsReachTheCounterweight(GameTestHelper helper) {
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        BlockPos at = new BlockPos(420, 0, 300);
        for (int x = 31; x <= 33; x++) for (int z = 15; z <= 19; z++) level.setChunkForced(x, z, true);
        com.killclaude.rooms.level.Site hall = Lighthouse.cooperage();
        for (int x = 80; x <= 98; x++) for (int y = 58; y <= 90; y++) for (int z = -40; z <= -5; z++) level.setBlock(at.offset(x, y, z), hall.volume.at(x, y, z), 2);
        java.util.Map<java.util.UUID, Integer> kegs = new java.util.LinkedHashMap<>();
        for (int i = 0; i < 6; i++) {
            int n = i;
            helper.runAtTickTime(20 + i * 60, () -> {
                java.util.UUID keg = com.killclaude.physics.toys.Toys.barrel(level, at.offset(91 + n % 3, 81, -10), net.minecraft.core.Direction.Axis.X, "test/kegs");
                com.killclaude.physics.SableBridge.addVelocity(level, keg, new net.minecraft.world.phys.Vec3(0, 0, -4));
                kegs.put(keg, 0);
            });
        }
        for (int t = 21; t < 680; t++) {
            int now = t;
            helper.runAtTickTime(t, () -> kegs.forEach((keg, when) -> {
                net.minecraft.world.phys.Vec3 is = com.killclaude.physics.SableBridge.position(level, keg);
                if (is == null) return;
                Lighthouse.Works.urge(level, new net.minecraft.world.phys.Vec3(at.getX(), at.getY(), at.getZ()), com.killclaude.physics.SableBridge.info(level, keg));
                is = is.subtract(at.getX(), at.getY(), at.getZ());
                if (when == 0 && is.y < 65 && is.z > -14) kegs.put(keg, now);
                if (now % 40 == 0) com.killclaude.KillClaude.LOGGER.info("[slide] {}: keg {} {} {}", now, Math.round(is.x * 10) / 10.0, Math.round(is.y * 10) / 10.0, Math.round(is.z * 10) / 10.0);
            }));
        }
        helper.runAtTickTime(690, () -> {
            com.killclaude.physics.PhysicsRegistry.remove(level, "test/kegs");
            for (int x = 31; x <= 33; x++) for (int z = 15; z <= 19; z++) level.setChunkForced(x, z, false);
            com.killclaude.KillClaude.LOGGER.info("[slide] down at {}", kegs.values());
            helper.assertTrue(kegs.values().stream().filter(when -> when > 0).count() >= 5, "only these came down: " + kegs.values());
            helper.succeed();
        });
    }

    /** The slide off the mountain can be ridden, with both jumps. */
    @GameTest(template = "empty", batch = "sable", timeoutTicks = 1300)
    public static void sledRidesTheMountain(GameTestHelper helper) {
        com.killclaude.dev.SlideGameTests.ride(helper, Slide.CHUTE.moved(new net.minecraft.world.phys.Vec3(500, 0, 600)), "test/mountain", 1200);
    }

    /** A Lighthouse sled that stands on something that is not ice is put back, though it has not fallen anywhere. */
    @GameTest(template = "empty", batch = "sable", timeoutTicks = 200)
    public static void sledOffTheIceIsPutBack(GameTestHelper helper) {
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        com.killclaude.physics.slide.Chute chute = Slide.CHUTE.moved(new net.minecraft.world.phys.Vec3(1500, 0, 600));
        net.minecraft.world.phys.Vec3 top = chute.at(5), there = chute.at(100);
        List<net.minecraft.world.level.ChunkPos> chunks = java.util.stream.Stream.of(top, there)
                .flatMap(p -> net.minecraft.world.level.ChunkPos.rangeClosed(new net.minecraft.world.level.ChunkPos(BlockPos.containing(p)), 2)).toList();
        chunks.forEach(c -> level.setChunkForced(c.x, c.z, true));
        chute.build(1, 8, (pos, state) -> level.setBlock(pos, state, 2));
        BlockPos middle = BlockPos.containing(there);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-8, -4, -8), middle.offset(8, 4, 8))) {
            if (level.getBlockState(pos).getBlock() instanceof com.killclaude.physics.slide.IceBlock) level.setBlock(pos, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2);
        }
        com.killclaude.physics.slide.SledRun run = com.killclaude.physics.slide.SledRun.open(level, chute, 1, "test/strayed", List.of()).strict();
        com.killclaude.physics.slide.FreeSled sled = run.sleds().getFirst();
        helper.runAtTickTime(40, () -> sled.set(level, there, chute.yaw(100)));
        helper.runAtTickTime(120, () -> {
            double from = sled.position(level).distanceTo(top);
            com.killclaude.physics.slide.SledRun.close(level, "test/strayed");
            chunks.forEach(c -> level.setChunkForced(c.x, c.z, false));
            helper.assertTrue(from < 6, "the sled is still " + from + " from the top");
            helper.succeed();
        });
    }

    /** Every builder gets a plot that is flat, empty, and at the end of a way anyone can walk. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void coldStoragePlotsAreReady(GameTestHelper helper) {
        Site bare = Levels.sculpt("cold_storage, bare", () -> ColdStorage.build(true)).join();
        List<String> problems = LevelChecks.run(bare);
        helper.assertTrue(bare.plots.size() == ColdStorage.PLOTS.size(), "the plots are not checked");
        helper.assertTrue(problems.isEmpty(), String.join("; ", problems));
        helper.succeed();
    }

    /** The full land with stand-ins passes every level check. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void coldStorageFullIsValid(GameTestHelper helper) {
        Site full = Levels.sculpt("cold_storage, full", () -> ColdStorage.build(false)).join();
        List<String> problems = LevelChecks.run(full);
        helper.assertTrue(problems.isEmpty(), String.join("; ", problems));
        helper.succeed();
    }

    /** Six secrets, two for each move, out of reach without it, and with a way out (docs/ROOMS_AND_PUZZLES.md §2d). */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void coldStorageSecretsTakeAMove(GameTestHelper helper) {
        List<String> problems = SecretChecks.run(ColdStorage.build());
        helper.assertTrue(problems.isEmpty(), String.join("; ", problems));
        helper.succeed();
    }

    /** Straight from the way in to the lake's floe edge there is never more than one block to step up. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void coldStorageMainPathIsAWalk(GameTestHelper helper) {
        Site site = Levels.get("cold_storage").join();
        Reachable feet = new Reachable(site);
        BlockPos at = BlockPos.containing(site.arrivals.get("in").pos());
        for (int z = at.getZ() - 1; z >= 26; z--) {
            BlockPos next = null;
            for (int y = at.getY() + 1; y >= at.getY() - 3 && next == null; y--) {
                if (feet.standable(at.getX(), y, z)) next = new BlockPos(at.getX(), y, z);
            }
            helper.assertTrue(next != null, "the way to the lake stops at " + at.toShortString());
            at = next;
        }
        helper.succeed();
    }

    /** The playable main area has its shop, cocoa hut, shrines, monument, bell, exam floor, chests, and Layer. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void coldStorageMainAreaHasEverything(GameTestHelper helper) {
        Site site = Levels.get("cold_storage").join();
        helper.assertTrue(site.goods.size() >= 6, "expected 3 shop goods + 3 meals, got " + site.goods.size());
        helper.assertTrue(site.clerks.size() >= 2, "expected shop and food clerks, got " + site.clerks.size());
        helper.assertTrue(site.shrines.size() >= 2, "expected combat and mountain shrines, got " + site.shrines.size());
        helper.assertTrue(site.shrine != null, "missing reroll shrine");
        helper.assertTrue(site.bigChest != null, "missing big chest");
        helper.assertTrue(site.monument.size() == 3 && site.dial != null, "missing monument");
        helper.assertTrue(site.examBell != null && site.examFloor != null && site.examTrigger != null, "missing finale arena");
        helper.assertTrue(site.chestSpots.size() >= 25, "expected at least 25 chest spots, got " + site.chestSpots.size());
        helper.assertTrue(com.killclaude.layout.Layers.find("cold_storage") == ColdStorageLayer.LAYER, "ColdStorageLayer not registered");
        helper.assertTrue(ColdStorageLayer.LAYER.branches().size() == 5, "expected 5 branches, got " + ColdStorageLayer.LAYER.branches().size());
        java.util.Map<String, String> dealt = ColdStorageLayer.LAYER.deal(site.slots, 4711L);
        helper.assertTrue(dealt.size() == 3, "expected 3 dealt branches, got " + dealt);
        helper.succeed();
    }
}
