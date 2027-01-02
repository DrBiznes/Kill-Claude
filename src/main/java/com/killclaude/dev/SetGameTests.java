package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.rooms.level.LevelChecks;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sets.Layout;
import com.killclaude.rooms.sets.Layouts;
import com.killclaude.rooms.sets.RoomSet;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Branches made from a set (docs/ROOMS_AND_PUZZLES.md §3c), without playing them. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class SetGameTests {
    private SetGameTests() {}

    private static final String BATCH = "sets";
    /** Every handover checks more: {@code KC_LAYOUTS=300 ./gradlew runGameTestServer}. */
    private static final int LAYOUTS = Integer.parseInt(System.getenv().getOrDefault("KC_LAYOUTS", "12"));

    /** Each layout can be walked from its lift to its wool, with nothing in the way and no hole in it. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void everyLayoutHolds(GameTestHelper helper) {
        for (RoomSet set : Layouts.SETS) {
            List<String> problems = java.util.stream.LongStream.range(0, LAYOUTS).parallel().boxed().flatMap(seed -> {
                try {
                    Layout layout = new Layout(set, Layout.plan(set, seed, null));
                    Site site = layout.site;
                    site.sculpt.connect();
                    com.killclaude.rooms.level.Reachable reach = new com.killclaude.rooms.level.Reachable(site);
                    site.traps = reach.traps(net.minecraft.core.BlockPos.containing(site.arrivals.get("in").pos()));
                    return java.util.stream.Stream.concat(LevelChecks.run(site).stream(), layout.buriedKegs().stream().map(at -> "a keg inside a block at " + at.toShortString()))
                            .map(p -> seed + ": " + p);
                } catch (RuntimeException e) {
                    return java.util.stream.Stream.of(seed + ": " + e);
                }
            }).toList();
            KillClaude.LOGGER.info("[sets] {}: {} layouts, {} problems", set.id(), LAYOUTS, problems.size());
            problems.forEach(p -> KillClaude.LOGGER.error("[sets] {} {}", set.id(), p));
            helper.assertTrue(problems.isEmpty(), set.id() + " " + problems.stream().limit(3).toList());
        }
        helper.succeed();
    }

    /** A number gives the same branch today and tomorrow, block for block. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void aSeedAlwaysGivesTheSameLayout(GameTestHelper helper) {
        for (RoomSet set : Layouts.SETS) {
            Site a = Levels.get(set.id() + ":7").join(), b = Levels.get(set.id() + ":7").join();
            int[] box = a.volume.bounds();
            helper.assertTrue(java.util.Arrays.equals(box, b.volume.bounds()), "another size");
            for (int x = box[0]; x <= box[3]; x++) {
                for (int y = box[1]; y <= box[4]; y++) {
                    for (int z = box[2]; z <= box[5]; z++) if (a.volume.get(x, y, z) != b.volume.get(x, y, z)) helper.fail("another block at " + x + " " + y + " " + z);
                }
            }
        }
        helper.succeed();
    }

    /** Two in a row are plainly different, every room turns up, and asking for a boss changes nothing else. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void layoutsDiffer(GameTestHelper helper) {
        for (RoomSet set : Layouts.SETS) {
            Set<String> seen = new HashSet<>();
            Set<List<String>> orders = new HashSet<>();
            for (long seed = 0; seed < 500; seed++) {
                Layout.Plan plan = Layout.plan(set, seed, null);
                seen.addAll(plan.names());
                orders.add(plan.names());
                Layout.Plan asked = Layout.plan(set, seed, set.bosses().getLast().id());
                helper.assertTrue(asked.fights().equals(plan.fights()) && asked.breather().equals(plan.breather()), "asking for a boss changed the rooms of " + seed);
            }
            List<RoomSet.Room> all = new ArrayList<>(set.fights());
            all.addAll(set.breathers());
            all.addAll(set.bosses());
            for (RoomSet.Room room : all) helper.assertTrue(seen.contains(room.id()), room.id() + " never turns up");
            helper.assertTrue(orders.size() >= 20, "only " + orders.size() + " orders of rooms");
            Random random = new Random(1);
            for (int i = 0; i < 50; i++) {
                Layout.Plan last = Layouts.held(set), next = Layouts.fresh(set, random);
                helper.assertTrue(last == null || !next.fights().getFirst().equals(last.fights().getFirst()), "the same first fight twice in a row");
            }
        }
        helper.succeed();
    }
}
