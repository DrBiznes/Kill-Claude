package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.director.Battle;
import com.killclaude.director.Economy;
import com.killclaude.layout.Wings;
import com.killclaude.rooms.level.LevelChecks;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.SiteLoot;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The sculpted levels, checked without building them in a world (docs/ROOM_KIT.md §14). */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class LevelGameTests {
    private LevelGameTests() {}

    private static final String BATCH = "levels";

    /** Everything in every level can be reached and left again. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void levelsAreSound(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        for (String id : Levels.ids()) LevelChecks.run(Levels.get(id).join()).forEach(p -> problems.add(id + ": " + p));
        problems.forEach(p -> KillClaude.LOGGER.error("[levels] {}", p));
        helper.assertTrue(problems.isEmpty(), problems.size() + " problems in the levels, first: " + (problems.isEmpty() ? "" : problems.get(0)));
        helper.succeed();
    }

    /** Whatever the seed: three different wings, each with a wool that is really there, and every wing turns up sometimes. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void everySeedDealsThreeWings(GameTestHelper helper) {
        for (String map : Levels.MAPS) {
            Site hub = Levels.get(map).join();
            Set<String> seen = new HashSet<>();
            for (long seed = 0; seed < 2000; seed++) {
                Map<String, String> dealt = Wings.deal(hub.slots, seed);
                helper.assertTrue(dealt.size() == 3 && new HashSet<>(dealt.values()).size() == 3, map + " seed " + seed + " deals " + dealt);
                seen.addAll(dealt.values());
            }
            for (String wing : seen) {
                Site home = Wings.get(wing).building() ? hub : Levels.get(wing).join();
                helper.assertTrue(home.wools.containsKey(wing), wing + " has no wool");
            }
            helper.assertTrue(seen.containsAll(Wings.sealed()), map + " never deals some sealed wing: " + seen);
        }
        helper.succeed();
    }

    /** Whatever the seed: money can be spent right by the combat shrine, and there is one golden chest where a spot is hidden. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void everySeedDealsChests(GameTestHelper helper) {
        for (String map : Levels.MAPS) {
            Site hub = Levels.get(map).join();
            helper.assertTrue(hub.shrines.stream().map(Site.Shrine::kind).distinct().count() == 2, map + " lacks a shrine");
            Set<String> used = new HashSet<>();
            for (long seed = 0; seed < 500; seed++) {
                Map<Site.ChestSpot, SiteLoot.Size> dealt = SiteLoot.deal(hub, seed);
                long small = dealt.values().stream().filter(s -> s == SiteLoot.Size.SMALL).count(), golden = dealt.values().stream().filter(s -> s == SiteLoot.Size.GOLDEN).count();
                helper.assertTrue(dealt.size() == Math.ceil(hub.chestSpots.size() * Economy.SPOTS_FILLED), map + " seed " + seed + " fills " + dealt.size());
                helper.assertTrue(small >= Economy.STARTERS && golden == 1 && dealt.containsValue(SiteLoot.Size.LARGE), map + " seed " + seed + " deals " + dealt.values());
                helper.assertTrue(dealt.equals(SiteLoot.deal(hub, seed)), map + " seed " + seed + " deals two ways");
                dealt.keySet().forEach(c -> used.add(c.id()));
            }
            helper.assertTrue(used.size() == hub.chestSpots.size(), map + " never uses some spots");
        }
        helper.succeed();
    }

    /** Time in a branch is free; finished branches and time in the main area are not. */
    @GameTest(template = "empty", batch = BATCH)
    public static void difficultySteps(GameTestHelper helper) {
        helper.assertTrue(Economy.difficulty(0, 0) == 1, "a run does not start at 1");
        helper.assertTrue(Math.abs(Economy.difficulty(2, 8 * 1200) - 1.5) < 1e-9, "two branches and 8 minutes give " + Economy.difficulty(2, 8 * 1200));
        helper.assertTrue(Economy.difficulty(6, 1_000_000) == Economy.MAX_DIFFICULTY, "no cap");
        helper.succeed();
    }

    /** A chunk that never wakes: the fight in it still ends, but not while nobody is there. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void fightEndsWhereNothingCanSpawn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos far = helper.absolutePos(BlockPos.ZERO).offset(4000, 0, 4000);
        helper.assertTrue(!level.isPositionEntityTicking(far), "the test's chunk is awake");
        Battle battle = battleAt(level, far, 2);
        for (int i = 0; i < 2000; i++) helper.assertTrue(!battle.tick(List.of(), 0), "won with nobody there");
        int took = 0;
        while (!battle.tick(List.of(standing(level, far)), 0)) helper.assertTrue(++took < 2000, "the fight never ends");
        helper.assertTrue(took >= 200, "the fight gave up after " + took + " ticks");
        helper.succeed();
    }

    /** An enemy whose chunk falls asleep beside a player, for good. This is what once kept the lifts fight open. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 1200)
    public static void fightEndsWithoutALostEnemy(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos far = helper.absolutePos(BlockPos.ZERO).offset(6000, 40, 6000);
        int cx = far.getX() >> 4, cz = far.getZ() >> 4;
        level.setChunkForced(cx, cz, true);
        Battle battle = battleAt(level, far, 1);
        int[] step = {0};
        helper.onEachTick(() -> {
            if (step[0] == 0 && level.isPositionEntityTicking(far)) step[0] = 1;
            if (step[0] == 1) {
                helper.assertTrue(!battle.tick(List.of(standing(level, far)), 0), "won without a fight");
                if (!battle.enemies().isEmpty()) {
                    level.setChunkForced(cx, cz, false);
                    step[0] = 2;
                }
            } else if (step[0] == 2 && !level.isPositionEntityTicking(far)) {
                step[0] = 3;
                int took = 0;
                while (!battle.tick(List.of(standing(level, far)), 0)) helper.assertTrue(++took < 2000, "the fight never ends");
                helper.assertTrue(took >= 200, "the fight gave its enemy up after " + took + " ticks");
                battle.end();
                helper.succeed();
            }
        });
    }

    private static Battle battleAt(ServerLevel level, BlockPos at, int waves) {
        Site site = new Site("test_fight", at, 1);
        Site.Fight fight = new Site.Fight("test", Site.box(-9, 0, -9, 9, 9, 9), List.of(), List.of(), List.of(Site.air(0, 0, 0)), 3, waves, false, null, null);
        return Battle.of(level, site, fight, 1, 1, 1);
    }

    private static ServerPlayer standing(ServerLevel level, BlockPos at) {
        ServerPlayer player = FakePlayerFactory.getMinecraft(level);
        player.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 10.5);
        return player;
    }
}
