package com.killclaude.run;

import com.killclaude.KillClaude;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class KeeperGameTests {
    private KeeperGameTests() {}

    @GameTest(template = "empty")
    public static void keeperWaitsForTheLastLine(GameTestHelper helper) {
        int won = 12000;
        int arrival = Run.keeperDeadline(won, 0);
        for (int earliest : new int[] {won + 140, won + 240}) {
            helper.assertTrue(Run.waitingForScene(earliest - 1, arrival, earliest, false, false), "left before the Keeper could appear");
            helper.assertTrue(!Run.waitingForScene(earliest, arrival, earliest, false, false), "waited for a missing Keeper");
            helper.assertTrue(Run.waitingForScene(won + 599, arrival, earliest, true, false), "left before Claude got there");
            helper.assertTrue(!Run.waitingForScene(won + 600, arrival, earliest, true, false), "stranded the party without Claude");

            // He arrived one tick before the timeout. Every line must still have all its reading time.
            int now = won + 599, deadline = arrival;
            for (int reading : new int[] {75, 82, 68, 90, 87}) {
                deadline = Run.keeperDeadline(now, reading);
                now += reading;
                helper.assertTrue(Run.waitingForScene(now, deadline, earliest, true, false), "cut off a late conversation");
            }
            helper.assertTrue(!Run.waitingForScene(now, deadline, earliest, true, true), "waited after the last line");
            helper.assertTrue(!Run.waitingForScene(now + 60, deadline, earliest, true, false), "stranded the party mid-scene");
        }
        helper.succeed();
    }
}
