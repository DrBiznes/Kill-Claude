package com.killclaude.rooms.content.onboarding.built.playhouse;

import com.killclaude.KillClaude;
import com.killclaude.layout.Layers;
import com.killclaude.rooms.level.LevelChecks;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Playhouse: the maps it stands on, its roof, and the hecklers under its stage. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class PlayhouseGameTests {
    private PlayhouseGameTests() {}

    @GameTest(template = "empty", timeoutTicks = 900)
    public static void playhouseStandsOnItsMaps(GameTestHelper helper) {
        List<String> maps = Layers.get("terraces").maps().stream().filter(m -> m.contains(Playhouse.ID)).toList();
        helper.assertTrue(maps.size() == 2, "it is on " + maps);
        for (String map : maps) {
            Site site = Levels.get(map).join();
            List<String> problems = new ArrayList<>(LevelChecks.run(site));
            problems.addAll(LevelChecks.unguarded(site));
            helper.assertTrue(problems.isEmpty(), map + ": " + String.join("; ", problems));
            helper.assertTrue(site.buildings.containsKey(Playhouse.ID) && !site.buildings.containsKey("greenhouse"), map + " has " + site.buildings.keySet());
        }
        helper.succeed();
    }

    /** Nobody looks out of the house, or drops into it, through its roof. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void playhouseRoofIsClosed(GameTestHelper helper) {
        String map = Layers.get("terraces").maps().stream().filter(m -> m.contains(Playhouse.ID)).findFirst().orElseThrow();
        Site site = Levels.get(map).join();
        List<String> open = new ArrayList<>();
        for (int dx = -26; dx <= 26; dx++) for (int dz = -26; dz <= 26; dz++) {
            if (dx * dx + dz * dz > 26 * 26) continue;
            boolean roof = false;
            for (int y = Playhouse.EAVES; y <= Playhouse.EAVES + 16 && !roof; y++) roof = !site.authored(new BlockPos(Playhouse.X + dx, y, Playhouse.Z + dz)).isAir();
            if (!roof) open.add(dx + ", " + dz);
        }
        helper.assertTrue(open.isEmpty(), open.size() + " columns are open to the sky, first " + (open.isEmpty() ? "" : open.getFirst()));
        helper.succeed();
    }

    /** How many footlights are lit after so many ticks, with somebody who pulls whenever {@code pulls} says so. */
    private static int play(long seed, int ticks, Predicate<Hecklers.Event> pulls, List<String> problems) {
        Hecklers game = new Hecklers(seed, false);
        int round = 0, floor = 0;
        for (int tick = 0; tick < ticks && !game.won(); tick++) {
            for (Hecklers.Event event : game.tick(true)) {
                if (pulls.test(event)) game.pull(event.window());
                if (event.what() == Hecklers.Heard.MISS && game.lamps() < floor) problems.add("a miss took a footlight of an earlier round, seed " + seed);
            }
            if (game.round() != round) {
                round = game.round();
                floor = game.lamps();
            }
            if (game.up().size() > (round == 2 ? 2 : 1)) problems.add(game.up().size() + " hecklers at once in round " + round);
        }
        return game.lamps();
    }

    /** A pull at the breath always wins, in about a minute. A pull as it comes up, or none at all, wins nothing: the breath is what counts. */
    @GameTest(template = "empty")
    public static void playhouseHecklersWantTheBreath(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        for (long seed = 0; seed < 40; seed++) {
            int breath = play(seed, 1600, event -> event.what() == Hecklers.Heard.BREATH, problems);
            if (breath < Hecklers.LAMPS) problems.add("pulling at every breath lit " + breath + ", seed " + seed);
            int early = play(seed, 3000, event -> event.what() == Hecklers.Heard.UP, problems);
            if (early > 0) problems.add("pulling as they come up lit " + early + ", seed " + seed);
            int none = play(seed, 3000, event -> false, problems);
            if (none > 0) problems.add("no pull at all lit " + none + ", seed " + seed);
            // Somebody who gets every other one still gets through the first two rounds.
            int[] nth = {0};
            int half = play(seed, 6000, event -> event.what() == Hecklers.Heard.BREATH && nth[0]++ % 3 != 2, problems);
            if (half < 4) problems.add("two breaths in three lit only " + half + ", seed " + seed);
        }
        helper.assertTrue(problems.isEmpty(), String.join("; ", problems.stream().distinct().limit(6).toList()));
        // Without an audience nobody comes up, and a shutter is free again after it was down.
        Hecklers empty = new Hecklers(1, false);
        for (int tick = 0; tick < 400; tick++) helper.assertTrue(empty.tick(false).isEmpty() && empty.up().isEmpty(), "a heckler came up for nobody");
        helper.assertTrue(empty.pull(0) && !empty.pull(0), "a shutter can be pulled twice at once");
        for (int tick = 0; tick < Hecklers.HANGS; tick++) empty.tick(false);
        helper.assertTrue(empty.high(0) == 0, "the shutter is not down after " + Hecklers.HANGS + " ticks");
        for (int tick = 0; tick < Hecklers.HOLDS + 20; tick++) empty.tick(false);
        helper.assertTrue(empty.high(0) == Hecklers.HANGS && empty.pull(0), "the shutter does not go up again");
        helper.succeed();
    }
}
