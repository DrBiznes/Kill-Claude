package com.killclaude.rooms.content.onboarding.built.clock;

import com.killclaude.KillClaude;
import com.killclaude.layout.Layers;
import com.killclaude.rooms.level.LevelChecks;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Clock Tower: the map it stands on, and its ring of bells. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class ClockGameTests {
    private ClockGameTests() {}

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void clockTowerStandsOnItsMap(GameTestHelper helper) {
        List<String> maps = Layers.get("terraces").maps();
        String map = maps.stream().filter(m -> m.contains(ClockTower.ID)).findFirst().orElseThrow();
        Site site = Levels.get(map).join();
        List<String> problems = LevelChecks.run(site);
        helper.assertTrue(problems.isEmpty(), String.join("; ", problems));
        helper.assertTrue(site.buildings.containsKey(ClockTower.ID) && !site.buildings.containsKey("drop_tower"), "it has " + site.buildings.keySet());
        helper.succeed();
    }

    /** The ring is easy to get right, and a dark dial never leaves anybody stuck. */
    @GameTest(template = "empty")
    public static void clockBellsHaveAWay(GameTestHelper helper) {
        int easy = Strikes.solutions(3, 2, 2, 1, 1, 2).size();
        helper.assertTrue(easy >= 2, "the hall has " + easy + " ways");
        // What Claude's last hint says: whoever rings by these lamps, taking any bell that fits, gets through.
        helper.assertTrue(byLamps(new Strikes(3, 2, 2, 1, 1, 2), 0, 3, 1, 2, 1, 2, 2), "the hall's hint is wrong");
        Strikes bells = new Strikes(1, 1, 1, 1);
        helper.assertTrue(bells.ring(0) == Strikes.Rung.ON && bells.ring(2) == Strikes.Rung.NOTHING, "a bell no hand points at was rung");
        bells.reset();
        helper.assertTrue(bells.last() == -1 && bells.open(2), "after a reset not every bell may be the first");
        helper.succeed();
    }

    private static boolean byLamps(Strikes at, int step, int... lamps) {
        if (step == lamps.length) return java.util.stream.IntStream.range(0, at.size()).noneMatch(at::lit);
        boolean any = false;
        for (int bell = 0; bell < at.size(); bell++) {
            if (!at.open(bell) || at.number(bell) != lamps[step]) continue;
            any = true;
            Strikes next = at.copy();
            next.ring(bell);
            if (!byLamps(next, step + 1, lamps)) return false;
        }
        return any;
    }
}
