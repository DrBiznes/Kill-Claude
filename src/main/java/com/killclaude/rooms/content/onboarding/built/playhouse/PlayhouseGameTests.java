package com.killclaude.rooms.content.onboarding.built.playhouse;

import com.killclaude.KillClaude;
import com.killclaude.layout.Layers;
import com.killclaude.rooms.level.LevelChecks;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Playhouse: the maps it stands on, its roof, and the hill on its ropes. */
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

    /** The hill takes a few pulls, and no pull anybody can make leaves it without a way back. */
    @GameTest(template = "empty")
    public static void playhouseHillAlwaysHasAWay(GameTestHelper helper) {
        int least = new Strips(Playhouse.START).solution().size();
        helper.assertTrue(least >= 4 && least <= 9, "the hill takes " + least + " pulls");
        Strips strips = new Strips(Playhouse.START);
        for (int pull = 0; pull < 200; pull++) {
            strips.pull(pull * 7 % 11 % Strips.COUNT);
            helper.assertTrue(strips.solution() != null, "no way after " + (pull + 1) + " pulls");
        }
        helper.succeed();
    }
}
