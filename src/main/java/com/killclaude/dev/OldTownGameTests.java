package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.rooms.content.hub.Homestead;
import com.killclaude.rooms.content.hub.HubOldTown;
import com.killclaude.rooms.content.hub.HubShed;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Reachable;
import com.killclaude.rooms.level.Site;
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
        for (String level : List.of("homestead_before", "homestead")) {
            Site site = Levels.get(level).join();
            Reachable reach = new Reachable(site).flood(BlockPos.containing(site.arrivals.get("in").pos()));
            for (List<String> ids : List.of(HOUSES, OTHERS)) for (String id : ids) {
                helper.assertTrue(site.labels.containsKey(id), level + ": nobody can live at " + id);
                boolean met = reach.reached(BlockPos.containing(site.labels.get(id)));
                helper.assertTrue(met != id.equals("opus_35"), level + ": " + id + (met ? " can be reached" : " is out of reach"));
            }
            List<BlockPos> rooms = HubShed.feet();
            for (int n = 0; n < rooms.size(); n++) helper.assertTrue(reach.reached(rooms.get(n)), level + ": room " + n + " of the shed is out of reach at " + rooms.get(n).toShortString());
            helper.assertTrue(reach.reached(HubOldTown.upstairs()), level + ": nobody gets to Opus 4's second floor at " + HubOldTown.upstairs().toShortString());
        }
        helper.succeed();
    }
}
