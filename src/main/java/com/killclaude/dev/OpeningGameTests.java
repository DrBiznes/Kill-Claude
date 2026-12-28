package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.layout.Layers;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.world.hub.opening.Stop;
import com.killclaude.world.hub.people.Lines;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The opening (docs/STORY.md §2c): what is said in it, and that Claude has somewhere to stand. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class OpeningGameTests {
    private OpeningGameTests() {}

    /** As short as a sign, and never the name that nobody may know yet. */
    @GameTest(template = "empty")
    public static void openingLinesFitTheRules(GameTestHelper helper) {
        Language.getInstance().getLanguageData().forEach((key, line) -> {
            if (!key.startsWith(Stop.BASE)) return;
            int max = key.startsWith(Stop.BASE + "letter.") ? Lines.MAX_HAIKU : Lines.MAX;
            helper.assertTrue(line.length() <= max, key + " is longer than " + max);
            helper.assertTrue(!line.toLowerCase(Locale.ROOT).contains("grok"), key + " gives the name away");
        });
        for (String world : Layers.ROUTE.getFirst()) helper.assertTrue(Language.getInstance().has(Stop.BASE + world + ".1"), "he says nothing on first coming to " + world);
        helper.succeed();
    }

    /** From south to north, each on the ground and with something to say. */
    @GameTest(template = "empty")
    public static void openingStopsLeadToTheGate(GameTestHelper helper) {
        Site site = Levels.get(HubLayout.LAND.id(false)).join();
        double before = Double.MAX_VALUE;
        for (Stop stop : Stop.ALL) {
            helper.assertTrue(!stop.lines().isEmpty(), stop.id() + " has no line");
            helper.assertTrue(stop.at().z < before, stop.id() + " is not on the way");
            before = stop.at().z;
            BlockPos feet = site.standNear(stop.at());
            helper.assertTrue(feet != null && Math.sqrt(feet.distToCenterSqr(stop.at())) < 2, "nowhere to stand at " + stop.id() + ", nearest " + feet);
        }
        helper.succeed();
    }
}
