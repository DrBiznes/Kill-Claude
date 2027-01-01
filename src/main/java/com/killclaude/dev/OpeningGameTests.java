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
import net.minecraft.world.phys.Vec3;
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
            helper.assertTrue(lines == 4, "the talk in " + world + " ends after " + lines + " lines");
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

    /** The quay has a complete, ordered exchange and a line for Claude alone. */
    @GameTest(template = "empty")
    public static void openingQuayHasAllItsSpeakers(GameTestHelper helper) {
        Language language = Language.getInstance();
        String quay = Stop.BASE + "quay.";
        List<String> speakers = List.of("mailman", "claude", "mailman", "claude", "greeter",
                "claude", "claude", "claude.you", "claude.you");
        List<String> lines = Stop.QUAY.lines();
        helper.assertTrue(lines.size() == speakers.size(), "the quay has the wrong number of lines");
        for (int i = 0; i < speakers.size(); i++) {
            String key = quay + (i + 1) + "." + speakers.get(i);
            helper.assertTrue(lines.get(i).equals(key), "unexpected key for quay line " + (i + 1));
            helper.assertTrue(language.has(key), "no translation for " + key);
        }
        helper.assertTrue(language.has(quay + "alone.1"), "Claude has no fallback for the quay");
        long keys = language.getLanguageData().keySet().stream().filter(key -> key.startsWith(quay)).count();
        helper.assertTrue(keys == lines.size() + 1, "the quay has an extra translation key");
        helper.succeed();
    }

    /** From south to north, each on the ground and with something to say. */
    @GameTest(template = "empty")
    public static void openingStopsLeadToTheGate(GameTestHelper helper) {
        Site site = Levels.get(HubLayout.LAND.id(false)).join();
        helper.assertTrue(Stop.ALL.equals(List.of(Stop.QUAY, Stop.CHEST, Stop.GATE)), "the opening must go from quay by the chest to gate");
        helper.assertTrue(Language.getInstance().has(Stop.BASE + "send.1") && Language.getInstance().has(Stop.BASE + "wait.found"), "he has nothing to say at the chest");
        double before = Double.MAX_VALUE;
        for (Stop stop : Stop.ALL) {
            helper.assertTrue(!stop.lines().isEmpty(), stop.id() + " has no line");
            helper.assertTrue(stop.at().z < before, stop.id() + " is not on the way");
            before = stop.at().z;
            assertGround(helper, site, stop.at(), stop.id());
        }
        assertGround(helper, site, Stop.MAILMAN, "the mailman's quay spot");
        helper.succeed();
    }

    private static void assertGround(GameTestHelper helper, Site site, Vec3 at, String name) {
        BlockPos feet = site.standNear(at);
        helper.assertTrue(feet != null && Math.sqrt(feet.distToCenterSqr(at)) < 2, "nowhere to stand at " + name + ", nearest " + feet);
    }
}
