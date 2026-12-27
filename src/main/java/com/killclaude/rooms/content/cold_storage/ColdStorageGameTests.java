package com.killclaude.rooms.content.cold_storage;

import com.killclaude.KillClaude;
import com.killclaude.rooms.level.LevelChecks;
import com.killclaude.rooms.level.Levels;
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
}
