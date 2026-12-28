package com.killclaude.rooms.content.cache;

import com.killclaude.KillClaude;
import com.killclaude.physics.torpedo.Tube;
import com.killclaude.rooms.level.LevelChecks;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Reachable;
import com.killclaude.rooms.level.SecretChecks;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.VolumeView;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Cache's ground, before its buildings are there. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class CacheGameTests {
    private CacheGameTests() {}

    /** Every builder gets a plot that is flat, empty and at the end of a way anyone can walk. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void cachePlotsAreReady(GameTestHelper helper) {
        Site bare = Levels.sculpt("cache, bare", () -> Cache.build(true)).join();
        List<String> problems = LevelChecks.run(bare);
        helper.assertTrue(bare.plots.size() == Cache.PLOTS.size(), "the plots are not checked");
        helper.assertTrue(problems.isEmpty(), String.join("; ", problems));
        helper.succeed();
    }

    /** Straight from the entry ledge down the ramp and across the causeway to the chest's front never needs more than a 1-block step. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void cacheMainPathIsAWalk(GameTestHelper helper) {
        Site site = Levels.sculpt("cache", Cache::build).join();
        Reachable feet = new Reachable(site);
        BlockPos at = BlockPos.containing(site.arrivals.get("in").pos());
        for (int z = at.getZ() - 1; z >= 34; z--) {
            BlockPos next = null;
            for (int y = at.getY() + 1; y >= at.getY() - 1 && next == null; y--) {
                if (feet.standable(at.getX(), y, z)) next = new BlockPos(at.getX(), y, z);
            }
            helper.assertTrue(next != null, "the way to the chest stops at " + at.toShortString());
            at = next;
        }
        helper.succeed();
    }

    /** No secret can be had by speed alone, and each lets you out again without a move. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void cacheSecretsTakeAMove(GameTestHelper helper) {
        List<String> problems = SecretChecks.run(Cache.build());
        helper.assertTrue(problems.isEmpty(), String.join("; ", problems));
        helper.succeed();
    }

    /** Whoever climbs into a torpedo tube comes down where it says, and hits nothing on the way. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void cacheTubesAreClear(GameTestHelper helper) {
        VolumeView land = new VolumeView(Levels.get("cache").join().volume);
        for (Tube tube : CacheTubes.TUBES) {
            List<String> way = tube.inTheWay(land);
            helper.assertTrue(way.isEmpty(), "in the way of the tube " + tube.id() + ": " + way);
        }
        helper.succeed();
    }

    /** The tide stays in the lagoon, moves no more blocks than it may, and has a wall wherever its water ends. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void cacheTideStaysInTheLagoon(GameTestHelper helper) {
        com.killclaude.rooms.level.Site cache = Levels.sculpt("cache", Cache::build).join();
        List<List<BlockPos>> layers = CacheTide.layers(cache);
        for (BlockPos p : CacheTide.reach(cache)) helper.assertTrue(p.getY() > CacheTide.LOW, "the tide runs down into a dry hollow at " + p.toShortString());
        int all = layers.stream().mapToInt(List::size).sum();
        helper.assertTrue(all > 10_000 && all <= Tide.MAX_MOVING_BLOCKS + 2_000, "the tide moves " + all + " blocks");
        for (List<BlockPos> layer : layers) for (BlockPos p : layer) helper.assertTrue(Math.hypot(p.getX(), p.getZ()) < CacheTide.LIMIT - 2, "the tide runs out over the sand at " + p.toShortString());
        helper.succeed();
    }

    /** The cellar of The Pump House: no quick way, and none to get stuck, whatever somebody pours. */
    @GameTest(template = "empty")
    public static void pumpTanksAreAPuzzle(GameTestHelper helper) {
        int pours = PumpTanks.solve(PumpTanks.start()).size();
        helper.assertTrue(pours == 7, "the tanks take " + pours + " pours");
        Random random = new Random(5);
        int[] holds = PumpTanks.start();
        for (int i = 0; i < 500; i++) {
            int from = random.nextInt(3);
            holds = PumpTanks.poured(holds, from, (from + 1 + random.nextInt(2)) % 3);
            List<int[]> way = PumpTanks.solve(holds);
            helper.assertTrue(way.size() <= 9 && (PumpTanks.solved(holds) || !way.isEmpty()), "no short way on from " + Arrays.toString(holds));
        }
        helper.succeed();
    }
}
