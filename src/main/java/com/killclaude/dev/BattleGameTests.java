package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.director.Battle;
import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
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

    /** A whole wave on one marker in a small walled room: everyone appears beside it, inside the walls. This once put them outside The Clock Tower. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void crowdedMarkerStaysInTheRoom(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(0, 20, 0));
        List<BlockPos> room = new ArrayList<>();
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
            room.add(at.offset(x, -1, z));
            if (Math.max(Math.abs(x), Math.abs(z)) == 3) for (int y = 0; y < 3; y++) room.add(at.offset(x, y, z));
        }
        room.forEach(p -> level.setBlockAndUpdate(p, Blocks.STONE.defaultBlockState()));
        Site site = new Site("test_crowd", at, 1);
        Site.Fight fight = new Site.Fight("test", Site.box(-2, 0, -2, 2, 2, 2), List.of(), List.of(), List.of(Site.ground(0, 0, 0)), 20, 1, false, null, null).only("token");
        Battle battle = Battle.of(level, site, fight, 1, 1, 1);
        // Enemies don't move between these ticks, so each is still where it appeared.
        for (int i = 0; i < 60; i++) battle.tick(List.of(standing(level, at)), 0);
        int came = battle.enemies().size();
        helper.assertTrue(came >= 4, "only " + came + " came, too few to crowd a marker");
        for (UUID id : battle.enemies()) {
            Vec3 off = level.getEntity(id).position().subtract(Vec3.atBottomCenterOf(at));
            helper.assertTrue(off.horizontalDistance() < 1.81, "an enemy appeared " + off.horizontalDistance() + " blocks from its marker");
        }
        battle.end();
        room.forEach(p -> level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState()));
        helper.succeed();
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
