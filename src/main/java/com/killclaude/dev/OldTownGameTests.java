package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.rooms.content.hub.Homestead;
import com.killclaude.rooms.content.hub.HubOldTown;
import com.killclaude.rooms.content.hub.HubShed;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Reachable;
import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Old Town and the hub's small finds (docs/HUB.md §6). */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class OldTownGameTests {
    private OldTownGameTests() {}

    private static final String BATCH = "levels";
    private static final List<String> HOUSES = List.of("claude_2", "opus_3", "sonnet_35", "opus_35", "sonnet_37", "haiku", "opus_4");
    private static final List<String> OTHERS = List.of("opus_35_voice", "claudius", "bridge", "lost", "jetty", "archivist");

    /** Nobody thought the early houses worth improving: they are block for block the same in both versions. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void theOldTownIsTheSameInBothHubs(GameTestHelper helper) {
        Site before = Levels.get("homestead_before").join(), after = Levels.get("homestead").join();
        for (String id : HOUSES) {
            Plot p = Homestead.plot(id);
            for (BlockPos at : BlockPos.betweenClosed(p.x() - p.radius(), p.y(), p.z() - p.radius(), p.x() + p.radius(), p.y() + 22, p.z() + p.radius())) {
                if (Math.hypot(at.getX() - p.x(), at.getZ() - p.z()) > p.radius()) continue;
                helper.assertTrue(before.authored(at) == after.authored(at), id + " differs at " + at.toShortString() + ": " + before.authored(at) + " and " + after.authored(at));
            }
        }
        helper.succeed();
    }

    /** Everybody can be met but the one under the sheet, all of the shed's rooms can be walked, and there is a way to the floor without stairs. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void theOldTownCanBeVisited(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        for (String level : List.of("homestead_before", "homestead")) {
            Site site = Levels.get(level).join();
            Reachable reach = new Reachable(site).flood(BlockPos.containing(site.arrivals.get("in").pos()));
            for (List<String> ids : List.of(HOUSES, OTHERS)) for (String id : ids) {
                if (!site.labels.containsKey(id)) problems.add(level + ": nobody can live at " + id);
                else if (reach.reached(BlockPos.containing(site.labels.get(id))) == id.equals("opus_35")) problems.add(level + ": " + id + (id.equals("opus_35") ? " can be reached" : " is out of reach"));
            }
            // Where the playground's board leads: on dry ground, and not walled in.
            for (String arrival : List.of("old_town", "shed", "red_bridge", "stall", "lost", "jetty")) {
                BlockPos at = BlockPos.containing(site.arrivals.get(arrival).pos());
                if (site.authored(at) != null && !site.authored(at).getFluidState().isEmpty()) problems.add(level + ": " + arrival + " arrives under water");
                if (!reach.reached(at)) problems.add(level + ": " + arrival + " arrives out of reach at " + at.toShortString());
            }
            List<BlockPos> inside = new ArrayList<>(HubShed.feet());
            // Down in the dirt cube, before the throne, and up where Opus 4 has never been.
            inside.add(Homestead.plot("opus_3").feet());
            inside.add(Homestead.plot("sonnet_35").feet());
            inside.add(HubOldTown.upstairs());
            // One higher where there is a carpet.
            for (int n = 0; n < inside.size(); n++) if (!reach.reached(inside.get(n)) && !reach.reached(inside.get(n).above())) problems.add(level + ": room " + n + " is out of reach at " + inside.get(n).toShortString());
        }
        helper.assertTrue(problems.isEmpty(), String.join("; ", problems));
        helper.succeed();
    }
}
