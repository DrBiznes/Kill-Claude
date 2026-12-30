package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.layout.Layers;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.world.hub.opening.Stop;
import com.killclaude.world.hub.people.Lines;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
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
            int max = key.startsWith(Stop.BASE + "message.") ? Lines.MAX_ROWS : Lines.MAX;
            helper.assertTrue(line.length() <= max, key + " is longer than " + max);
            helper.assertTrue(!line.toLowerCase(Locale.ROOT).contains("grok"), key + " gives the name away");
        });
        helper.assertTrue(Language.getInstance().has(Stop.BASE + "message.1"), "he writes nothing before the classes");
        // In every world a local stops him, and without one he still has a word of his own.
        for (List<String> worlds : Layers.ROUTE) for (String world : worlds) {
            helper.assertTrue(Language.getInstance().has(Stop.BASE + world + ".1"), "he says nothing on first coming to " + world);
            String talk = Stop.BASE + world + ".talk.";
            helper.assertTrue(Language.getInstance().has(talk + "1.local"), "no local stops him in " + world);
            int lines = 0;
            while (said(talk + (lines + 1)) != null) lines++;
            helper.assertTrue(lines >= 5, "the talk in " + world + " ends after " + lines + " lines");
            int all = lines;
            helper.assertTrue(Language.getInstance().getLanguageData().keySet().stream().filter(k -> k.startsWith(talk)).count() == all, "the talk in " + world + " has a gap, or a line with two speakers");
            helper.assertTrue(said(talk + lines).contains(".claude"), "the last word in " + world + " is not his");
        }
        helper.succeed();
    }

    /** The key of this line of a talk, whoever says it, or null. */
    private static String said(String line) {
        return Stream.of(".local", ".local.you", ".claude", ".claude.off").map(line::concat).filter(Language.getInstance()::has).findFirst().orElse(null);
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
