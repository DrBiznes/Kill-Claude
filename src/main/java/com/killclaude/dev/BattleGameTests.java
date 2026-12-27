package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.director.Battle;
import com.killclaude.rooms.level.Site;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** No fight may stay open for ever: a locked room would keep the player in it. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class BattleGameTests {
    private BattleGameTests() {}

    private static final String BATCH = "battle";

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
