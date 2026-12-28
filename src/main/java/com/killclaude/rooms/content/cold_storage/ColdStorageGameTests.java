package com.killclaude.rooms.content.cold_storage;

import com.killclaude.KillClaude;
import com.killclaude.rooms.level.LevelChecks;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.SecretChecks;
import com.killclaude.rooms.level.Reachable;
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

    /** The slide off the mountain can be ridden, with both jumps. */
    @GameTest(template = "empty", batch = "sable", timeoutTicks = 1300)
    public static void sledRidesTheMountain(GameTestHelper helper) {
        com.killclaude.dev.SlideGameTests.ride(helper, Slide.CHUTE.moved(new net.minecraft.world.phys.Vec3(500, 0, 600)), "test/mountain", 1200);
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
        helper.assertTrue(ColdStorageLayer.LAYER.branches().size() == 4, "expected 4 branches, got " + ColdStorageLayer.LAYER.branches().size());
        java.util.Map<String, String> dealt = ColdStorageLayer.LAYER.deal(site.slots, 4711L);
        helper.assertTrue(dealt.size() == 3, "expected 3 dealt branches, got " + dealt);
        helper.assertTrue(LevelChecks.run(Levels.get("thaw").join()).isEmpty(), "thaw level checks failed");
        helper.succeed();
    }
}
