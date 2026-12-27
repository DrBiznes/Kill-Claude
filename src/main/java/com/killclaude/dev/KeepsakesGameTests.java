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
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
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
            // The upper ring is looked at from below.
            for (BlockPos shelf : HubTrophies.SHELVES) if (!reach.canTouch(shelf) && !reach.canTouch(shelf.below(2))) problems.add("nobody gets to the shelf at " + shelf + version);
            for (BlockPos spot : HubKeepers.SPOTS) if (!reach.canTouch(spot)) problems.add("nobody gets to the Keeper at " + spot + version);
            for (BlockPos book : HubLighthouse.BOOKS) if (!reach.canTouch(book)) problems.add("nobody gets to the book at " + book + version);
            if (!reach.canTouch(HubLighthouse.LOG)) problems.add("nobody gets to the log" + version);
        }
        if (problems.isEmpty()) helper.succeed();
        else helper.fail(String.join("; ", problems));
    }
}
