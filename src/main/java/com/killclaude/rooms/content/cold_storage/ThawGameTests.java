package com.killclaude.rooms.content.cold_storage;

import com.killclaude.KillClaude;
import com.killclaude.rooms.content.cold_storage.PoolMap.State;
import com.killclaude.rooms.content.cold_storage.PoolMap.Step;
import com.killclaude.rooms.level.LevelChecks;
import com.killclaude.rooms.level.Levels;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Thaw's pools can be solved, and not by pulling the lever until something happens. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class ThawGameTests {
    private ThawGameTests() {}

    private static void needs(GameTestHelper helper, String what, PoolMap map, int pushes, boolean heights) {
        List<Step> way = map.solve(null);
        helper.assertTrue(way != null, what + " has no solution");
        KillClaude.LOGGER.info("[thaw] {}: {} steps, {}", what, way.size(), way);
        helper.assertTrue(way.stream().filter(Step::isPush).count() >= pushes, what + " is too easy: " + way);
        if (!heights) return;
        for (int level = 1; level <= map.high; level++) helper.assertTrue(map.solve(new int[] {level}) == null, what + " can be solved at height " + level + " alone");
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void thawPoolsAreRealPuzzles(GameTestHelper helper) {
        needs(helper, "the weight", Thaw.FIRST, 4, false);
        needs(helper, "the barrels", Thaw.SECOND, 4, true);
        needs(helper, "the two pools", Thaw.THIRD, 4, true);
        helper.succeed();
    }

    /** From any muddle the reset leads back to the start, so nobody can lock themselves out. */
    @GameTest(template = "empty")
    public static void thawLoadsStopOnlyWhereTheyMay(GameTestHelper helper) {
        for (PoolMap map : List.of(Thaw.FIRST, Thaw.SECOND, Thaw.THIRD)) {
            java.util.Random random = new java.util.Random(7);
            State s = map.start();
            for (int i = 0; i < 4000; i++) {
                int[] way = new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}[random.nextInt(4)];
                s = random.nextInt(5) == 0 ? map.freeze(s, map.zones == 1 ? 0 : 1 - s.frozen(), random.nextInt(map.high + 1)) : map.push(s, random.nextInt(s.loads().size()), way[0], way[1]);
                for (var load : s.loads()) helper.assertTrue(map.wet(load.col(), load.row()), "a load is in the wall: " + load);
                for (int a = 0; a < s.loads().size(); a++) for (int b = 0; b < a; b++) {
                    var p = s.loads().get(a);
                    var q = s.loads().get(b);
                    helper.assertFalse(p.col() == q.col() && p.row() == q.row() && p.z() != PoolMap.AFLOAT && q.z() != PoolMap.AFLOAT && Math.abs(p.z() - q.z()) < 2, "two loads in one place: " + p + ", " + q);
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void thawIsValid(GameTestHelper helper) {
        List<String> problems = LevelChecks.run(Levels.sculpt("thaw", Thaw::build).join());
        helper.assertTrue(problems.isEmpty(), String.join("; ", problems));
        helper.succeed();
    }
}
