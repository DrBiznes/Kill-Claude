package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.layout.Wings;
import com.killclaude.rooms.level.LevelChecks;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The sculpted levels, checked without building them in a world (docs/ROOM_KIT.md §14). */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class LevelGameTests {
    private LevelGameTests() {}

    private static final String BATCH = "levels";

    /** Everything in every level can be reached and left again. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void levelsAreSound(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        for (String id : Levels.ids()) LevelChecks.run(Levels.get(id).join()).forEach(p -> problems.add(id + ": " + p));
        problems.forEach(p -> KillClaude.LOGGER.error("[levels] {}", p));
        helper.assertTrue(problems.isEmpty(), problems.size() + " problems in the levels, first: " + (problems.isEmpty() ? "" : problems.get(0)));
        helper.succeed();
    }

    /** The Greenhouse's middle island is 14 blocks from the rim, just inside a perfect chained jump, which skips its valves. Until its new layout. */
    private static final Set<String> SKIPS_WE_KNOW = Set.of("wool greenhouse");

    /** Speed alone never gets anyone to a wool that is meant to need rides or the Hookshot. Smaller skips are only logged. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void speedSkipsNoWing(GameTestHelper helper) {
        List<String> whole = new ArrayList<>();
        for (String id : Levels.ids()) {
            List<String> skips = LevelChecks.skips(Levels.get(id).join());
            if (!skips.isEmpty()) KillClaude.LOGGER.info("[levels] {}: speed alone reaches {}", id, skips);
            skips.stream().filter(s -> s.startsWith("wool") && SKIPS_WE_KNOW.stream().noneMatch(s::startsWith)).forEach(s -> whole.add(id + ": " + s));
        }
        helper.assertTrue(whole.isEmpty(), "speed alone reaches " + whole);
        helper.succeed();
    }

    /** Whatever the seed: three different wings, each with a wool that is really there, and every wing turns up sometimes. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void everySeedDealsThreeWings(GameTestHelper helper) {
        for (String map : Levels.MAPS) {
            Site hub = Levels.get(map).join();
            Set<String> seen = new HashSet<>();
            for (long seed = 0; seed < 2000; seed++) {
                Map<String, String> dealt = Wings.deal(hub.slots, seed);
                helper.assertTrue(dealt.size() == 3 && new HashSet<>(dealt.values()).size() == 3, map + " seed " + seed + " deals " + dealt);
                seen.addAll(dealt.values());
            }
            for (String wing : seen) {
                Site home = Wings.get(wing).building() ? hub : Levels.get(wing).join();
                helper.assertTrue(home.wools.containsKey(wing), wing + " has no wool");
            }
            helper.assertTrue(seen.containsAll(Wings.sealed()), map + " never deals some sealed wing: " + seen);
        }
        helper.succeed();
    }
}
