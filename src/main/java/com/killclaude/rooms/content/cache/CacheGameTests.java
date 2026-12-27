package com.killclaude.rooms.content.cache;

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
}
