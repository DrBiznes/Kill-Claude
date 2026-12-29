package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubPeople;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.world.hub.people.Campfire;
import com.killclaude.world.hub.people.Lines;
import com.killclaude.world.hub.people.People;
import com.killclaude.world.hub.people.Post;
import com.killclaude.world.hub.people.Quiet;
import com.killclaude.world.hub.people.Resident;
import com.killclaude.world.hub.people.ResidentEntity;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The hub's people (docs/HUB_PEOPLE.md): what they say, and that there is a place for them. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class HubPeopleGameTests {
    private HubPeopleGameTests() {}

    /** Short enough for a sign, numbered without a gap, and never the name that nobody may know yet. */
    @GameTest(template = "empty")
    public static void hubLinesFitTheRules(GameTestHelper helper) {
        Map<String, String> all = Language.getInstance().getLanguageData();
        int seen = 0;
        for (Map.Entry<String, String> entry : all.entrySet()) {
            String key = entry.getKey(), line = entry.getValue();
            if (!key.startsWith(Lines.BASE)) continue;
            seen++;
            int max = key.startsWith(Lines.BASE + "haiku.") || key.startsWith(Lines.BASE + Resident.MYTHOS + ".") ? Lines.MAX_ROWS : Lines.MAX;
            helper.assertTrue(line.replace("%s", "").length() <= max, key + " is longer than " + max);
            helper.assertTrue(!line.toLowerCase(Locale.ROOT).contains("grok"), key + " gives the name away");
            int dot = key.lastIndexOf('.');
            if (!key.substring(dot + 1).matches("\\d+")) continue;
            int n = Integer.parseInt(key.substring(dot + 1));
            helper.assertTrue(n == 1 || all.containsKey(key.substring(0, dot + 1) + (n - 1)), key + ": the number before it is missing, so nobody says it");
        }
        helper.assertTrue(seen > 100, "only " + seen + " lines found");
        helper.succeed();
    }

    /** Everybody has a place in both versions, a name and something to say, and every scene is as long as its cast. */
    @GameTest(template = "empty")
    public static void everybodyInTheHubHasAPlaceAndLines(GameTestHelper helper) {
        for (boolean after : new boolean[] {false, true}) {
            Site site = Levels.get(HubLayout.LAND.id(after)).join();
            for (Resident who : Resident.ALL) {
                if (!who.home(after)) continue;
                helper.assertTrue(site.labels.containsKey(who.label()), site.id + " has no place for " + who.id());
                helper.assertTrue(Language.getInstance().has(Lines.BASE + who.id() + ".name"), who.id() + " has no name");
                for (String event : new String[] {"greet", "chat"}) helper.assertTrue(Lines.of(who.id(), after, event).size() > 1, who.id() + " has too little to say for " + event);
                helper.assertTrue(!Lines.first(who.id()).isEmpty(), who.id() + " never introduces themselves");
            }
            for (String event : new String[] {"invite", "writing", "ready", "copied", "failed", "full", "guest", "joined"})
                helper.assertTrue(!Lines.of(Resident.POSTMASTER, after, event).isEmpty(), "the postmaster says nothing for " + event);
            BlockPos letters = HubPeople.LETTERS, bell = HubPeople.BELL;
            helper.assertTrue(site.volume.at(letters.getX(), letters.getY(), letters.getZ()).is(Post.ENVELOPES.get()), site.id + ": no envelopes on the counter");
            helper.assertTrue(site.volume.at(bell.getX(), bell.getY(), bell.getZ()).is(Blocks.BELL), site.id + ": no bell on the counter");
        }
        for (Campfire.Scene scene : Campfire.SCENES) {
            int n = 0;
            while (Language.getInstance().has(Lines.BASE + "scene." + scene.id() + "." + (n + 1))) n++;
            helper.assertTrue(n == scene.cast().size(), scene.id() + " has " + n + " lines for " + scene.cast().size());
        }
        helper.succeed();
    }

    /** What nobody asked for: one of them at a time within earshot, one line in twenty seconds, none to somebody with a screen open (ROOM_KIT §4c). */
    @GameTest(template = "empty")
    public static void hubPeopleKeepQuiet(GameTestHelper helper) {
        ServerPlayer player = TestKit.fakePlayer(helper.getLevel());
        ResidentEntity one = People.RESIDENT.get().create(helper.getLevel()), two = People.RESIDENT.get().create(helper.getLevel());
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 2, 1.5));
        one.settle(Resident.ALL.get(0), true, at);
        two.settle(Resident.ALL.get(1), true, at.add(2, 0, 0));
        helper.getLevel().addFreshEntity(one);
        helper.getLevel().addFreshEntity(two);
        try {
            helper.assertTrue(Quiet.mayTell(two, player, false), "nobody talks, and she may not greet");
            one.speak(Component.literal("One at a time."));
            helper.assertTrue(Quiet.somebodyTalks(two) && !Quiet.mayTell(two, player, true), "two of them talk at once");
            one.hush();
            helper.assertTrue(Quiet.mayTell(two, player, false), "he is quiet again, and she may not greet");
            Quiet.told(player);
            helper.assertTrue(!Quiet.mayTell(two, player, false), "a second greeting within " + Quiet.BETWEEN + " ticks");
            helper.assertTrue(Quiet.mayTell(two, player, true), "an introduction waits for the last greeting");
            Quiet.reading(player, true);
            helper.assertTrue(!Quiet.mayTell(two, player, true), "she talks to somebody who has a screen open");
            Quiet.reading(player, false);
            helper.assertTrue(Quiet.back(player, "baker"), "never met, and not greeted");
            Quiet.left(player, "baker");
            helper.assertTrue(!Quiet.back(player, "baker"), "greeted again at once");
            helper.assertTrue(Campfire.LEAST >= 20 * 60, "the campfire talks more than once a minute");
        } finally {
            Quiet.left(player);
            one.discard();
            two.discard();
        }
        helper.succeed();
    }
}
