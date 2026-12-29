package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.rooms.content.hub.HubKeepers;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubLighthouse;
import com.killclaude.rooms.content.hub.HubMuseum;
import com.killclaude.rooms.content.hub.HubTrophies;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Reachable;
import com.killclaude.rooms.level.Site;
import com.killclaude.enemy.Enemy;
import com.killclaude.layout.Layers;
import com.killclaude.world.hub.keepsakes.Bestiary;
import com.killclaude.world.hub.keepsakes.Keepsakes;
import com.killclaude.world.hub.keepsakes.RunLog;
import com.killclaude.world.hub.keepsakes.Trophies;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.locale.Language;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The places for what you keep (docs/HUB.md §4c): whatever will stand there later, a player can walk up to it. */
@GameTestHolder(KillClaude.MODID)
public final class KeepsakesGameTests {
    private KeepsakesGameTests() {}

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void keepsakesCanBeReached(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        for (boolean after : new boolean[] {false, true}) {
            Site site = Levels.get(HubLayout.LAND.id(after)).join();
            Reachable reach = new Reachable(site).flood(BlockPos.containing(site.arrivals.get("in").pos()));
            String version = after ? " after" : " before";
            for (String door : List.of("workshop", "museum", "trophies", "lighthouse", "lighthouse_top", "keepers")) {
                if (!reach.reached(BlockPos.containing(site.arrivals.get(door).pos()))) problems.add("nobody gets to " + door + version);
            }
            for (String person : List.of("tinkerer", "curator", "lighthouse_keeper")) {
                if (!reach.canTouch(BlockPos.containing(site.labels.get(person)))) problems.add("nobody gets to the " + person + version);
            }
            for (HubMuseum.Case c : HubMuseum.CASES) if (!reach.canTouch(c.feet())) problems.add("nobody gets to the case at " + c.feet() + version);
            // The upper ring and the board under the roof are looked at from below (TrophyShelves reads from 7 blocks away).
            for (BlockPos shelf : HubTrophies.SHELVES) if (!reach.canTouch(shelf) && !reach.canTouch(shelf.below(2)) && !reach.canTouch(shelf.below(4))) problems.add("nobody gets to the shelf at " + shelf + version);
            for (BlockPos spot : HubKeepers.SPOTS) if (!reach.canTouch(spot)) problems.add("nobody gets to the Keeper at " + spot + version);
            for (BlockPos book : HubLighthouse.BOOKS) if (!reach.canTouch(book)) problems.add("nobody gets to the book at " + book + version);
            if (!reach.canTouch(HubLighthouse.LOG)) problems.add("nobody gets to the log" + version);
        }
        if (problems.isEmpty()) helper.succeed();
        else helper.fail(String.join("; ", problems));
    }

    /** Whatever is added to the game has a place and a text here too. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty")
    public static void keepsakesHaveAPlace(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        Language words = Language.getInstance();
        if (Keepsakes.exhibits().size() > HubMuseum.CASES.size()) problems.add(Keepsakes.exhibits().size() + " enemies and " + HubMuseum.CASES.size() + " cases in the museum (HubMuseum.CASES)");
        int ring = HubTrophies.RING, upper = HubTrophies.SHELVES.size() - ring;
        if (Keepsakes.bosses().size() > upper) problems.add(Keepsakes.bosses().size() + " bosses on a shelf for " + upper);
        if (Trophies.ALL.size() > ring - 1) problems.add(Trophies.ALL.size() + " achievements on a shelf for " + (ring - 1));
        // A Keeper has a bay and things to say, or a place by the hearth while they unpack.
        long unpacking = Layers.ALL.stream().filter(layer -> HubKeepers.BAYS.stream().noneMatch(bay -> bay.world().equals(layer.id()))).count();
        if (unpacking > HubKeepers.SPARE.size()) problems.add(unpacking + " worlds without a bay and " + HubKeepers.SPARE.size() + " places by the hearth (HubKeepers.BAYS)");
        List<String> said = new ArrayList<>(List.of("killclaude.keeper.any.1", "killclaude.keeper.any.lost", "killclaude.keeper.any.lost_once", "killclaude.keeper.any.party", "killclaude.keeper.any.again", "killclaude.keeper.any.every_branch"));
        for (HubKeepers.Bay bay : HubKeepers.BAYS) {
            com.killclaude.layout.Layer layer = Layers.find(bay.world());
            if (layer == null) {
                problems.add("a bay for " + bay.world() + ", which is no world");
                continue;
            }
            said.add("killclaude.keeper." + bay.world() + ".1");
            layer.branches().forEach(branch -> said.add("killclaude.keeper.branch." + branch.id()));
            for (HubKeepers.Bay other : HubKeepers.BAYS) if (words.has("killclaude.keeper.talk." + bay.world() + "." + other.world() + ".1")) said.add("killclaude.keeper.talk." + bay.world() + "." + other.world() + ".2");
        }
        for (String key : said) {
            if (!words.has(key)) problems.add("no text " + key + " (hub_keepers.json)");
            else if (words.getOrDefault(key).length() > 60) problems.add(key + " is longer than a bubble holds");
        }
        List<String> keys = new ArrayList<>();
        for (Enemy<?> enemy : Keepsakes.exhibits()) keys.add("killclaude.museum." + enemy.id().getPath());
        for (Enemy<?> boss : Keepsakes.bosses()) keys.add("killclaude.trophy.boss." + boss.id().getPath());
        for (Trophies.Trophy trophy : Trophies.ALL) keys.addAll(List.of("killclaude.trophy." + trophy.id(), "killclaude.trophy." + trophy.id() + ".card"));
        for (String key : keys) if (!words.has(key)) problems.add("no text " + key + " (hub_museum.json, hub_milestones.json)");
        if (problems.isEmpty()) helper.succeed();
        else helper.fail(String.join("; ", problems));
    }

    /** What a guest's file says is brought into its range, and the order of meeting holds. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty")
    public static void keepsakesAreKept(GameTestHelper helper) {
        Bestiary met = Bestiary.NONE.with("token", 0).with("cursor", 2).with("a_boss", 1).with("token", 5);
        helper.assertTrue(met.inOrder().equals(List.of("token", "cursor", "a_boss")) && met.beaten("token") == 5, "the bestiary: " + met);
        helper.assertTrue(new Bestiary(Map.of("Not an id", new Bestiary.Seen(0, 1))).kinds().isEmpty(), "nonsense in the bestiary");
        RunLog log = RunLog.NONE;
        for (int i = 0; i < 60; i++) log = log.with(new RunLog.Entry("terraces", 1, RunLog.End.LOST, i, 1, 1, "Bad Id", 1, 0));
        helper.assertTrue(log.total() == 60 && log.entries().size() == 40 && log.entries().getFirst().seconds() == 59 && log.entries().getFirst().by().isEmpty(), "the log: " + log.total() + ", " + log.entries().size());
        var written = RunLog.PART.codec().encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, log).getOrThrow();
        helper.assertTrue(RunLog.PART.codec().parse(net.minecraft.nbt.NbtOps.INSTANCE, written).getOrThrow().equals(log), "the log is another one after reading it");
        helper.succeed();
    }
}
