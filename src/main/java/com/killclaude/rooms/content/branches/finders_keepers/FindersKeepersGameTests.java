package com.killclaude.rooms.content.branches.finders_keepers;

import com.killclaude.KillClaude;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.TokenEntity;
import com.killclaude.rooms.level.LevelChecks;
import com.killclaude.rooms.level.Site;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Game tests for Finders Keepers: level reachability/unguarded checks and the treasure-heist rules
 * (thief steals, damage event drops immediately, walk-over returns, tipped shelf blocks hole).
 */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class FindersKeepersGameTests {
    private FindersKeepersGameTests() {}

    private static final String BATCH = "finders_keepers";

    /** The two-room slice passes LevelChecks.run and has no unguarded wool. */
    @GameTest(template = "empty", batch = BATCH)
    public static void levelChecksPass(GameTestHelper helper) {
        Site site = FindersKeepers.build();
        site.sculpt.connect();
        List<String> problems = LevelChecks.run(site);
        helper.assertTrue(problems.isEmpty(), "LevelChecks.run failed: " + problems);
        List<String> unguarded = LevelChecks.unguarded(site);
        helper.assertTrue(unguarded.isEmpty(), "LevelChecks.unguarded failed: " + unguarded);
        helper.succeed();
    }

    /** Thief steals a treasure, taking damage drops it via LivingDamageEvent.Post, and walking over it returns it. */
    @GameTest(template = "empty", batch = BATCH)
    public static void stealHitDropAndReturn(GameTestHelper helper) {
        TreasureHeist.init();
        TreasureHeist.Plan plan = testPlan();
        TreasureHeist.Session session = new TreasureHeist.Session(plan);
        TokenEntity thief = EnemyEntities.TOKEN.get().create(helper.getLevel());
        helper.assertTrue(thief != null, "failed to create TokenEntity");
        BlockPos worldPos = helper.absolutePos(new BlockPos(2, 2, 2));
        thief.moveTo(worldPos.getX() + 0.5, worldPos.getY(), worldPos.getZ() + 0.5, 0, 0);
        thief.addTag(TreasureHeist.THIEF_TAG);
        helper.getLevel().addFreshEntity(thief);

        try {
            TreasureHeist.Treasure first = session.treasures.getFirst();
            helper.assertTrue(first.state == TreasureHeist.State.ON_PLINTH, "expected ON_PLINTH");
            helper.assertTrue(session.steal(thief, first), "thief should steal treasure");
            helper.assertTrue(first.state == TreasureHeist.State.CARRIED, "expected CARRIED after steal");
            helper.assertTrue(thief.getUUID().equals(first.carrierId), "carrierId should match thief");

            // Hitting the tagged thief must trigger LivingDamageEvent.Post and drop the treasure immediately.
            first.pos = new Vec3(4.0, 1.5, 71.0);
            thief.hurt(helper.getLevel().damageSources().generic(), 2.0f);
            helper.assertTrue(first.state == TreasureHeist.State.DROPPED, "expected DROPPED after thief hurt");
            helper.assertTrue(first.carrierId == null, "carrierId should be cleared after drop");

            // Walking outside RETURN_RADIUS does not return it.
            int far = session.returnNear(new Vec3(10.0, 1.0, 71.0), null);
            helper.assertTrue(far == 0 && first.state == TreasureHeist.State.DROPPED, "far walk should not return treasure");

            // Walking within RETURN_RADIUS returns it to the plinth.
            int near = session.returnNear(new Vec3(4.5, 1.0, 71.5), null);
            helper.assertTrue(near == 1 && first.state == TreasureHeist.State.ON_PLINTH, "near walk should return treasure to plinth");
            helper.assertTrue(session.savedCount() == 5 && session.bonusTokens() == 5 * TreasureHeist.TOKENS_PER_SAVED,
                    "expected 5 saved treasures and full bonus payout");
        } finally {
            session.dispose();
            thief.discard();
        }
        helper.succeed();
    }

    /** Tipping a shelf blocks its wall hole so thieves route to the other hole, and blocking both leaves no escape. */
    @GameTest(template = "empty", batch = BATCH)
    public static void tippedShelfBlocksHole(GameTestHelper helper) {
        TreasureHeist.Session session = new TreasureHeist.Session(testPlan());
        try {
            Vec3 nearWest = new Vec3(-12.0, 1.0, 71.0);
            TreasureHeist.Hole before = session.nearestUnblockedHole(nearWest);
            helper.assertTrue(before != null && "west".equals(before.id()), "west hole should be nearest initially");

            helper.assertTrue(session.blockHole("west"), "blocking west hole should succeed");
            helper.assertTrue(!session.blockHole("west"), "blocking west hole twice should return false");
            helper.assertTrue(session.isHoleBlocked("west"), "west hole should be marked blocked");

            TreasureHeist.Hole after = session.nearestUnblockedHole(nearWest);
            helper.assertTrue(after != null && "east".equals(after.id()), "east hole should be nearest once west is blocked");

            helper.assertTrue(session.blockHole("east"), "blocking east hole should succeed");
            helper.assertTrue(session.nearestUnblockedHole(nearWest) == null, "no unblocked hole should remain");
            helper.assertTrue(session.unblockedHoles().isEmpty(), "unblockedHoles should be empty");

            // Losing all 5 treasures gives 0 bonus tokens (never negative, never fails).
            for (TreasureHeist.Treasure t : session.treasures) session.lose(t);
            helper.assertTrue(session.savedCount() == 0 && session.bonusTokens() == 0, "losing all 5 should yield 0 bonus tokens");
        } finally {
            session.dispose();
        }
        helper.succeed();
    }

    private static TreasureHeist.Plan testPlan() {
        TreasureHeist.Hole west = new TreasureHeist.Hole("west", new BlockPos(-16, 1, 71), new BlockPos(-15, 1, 71), "shelf_west", null);
        TreasureHeist.Hole east = new TreasureHeist.Hole("east", new BlockPos(16, 1, 71), new BlockPos(15, 1, 71), "shelf_east", null);
        return new TreasureHeist.Plan("shelves", Site.box(-16, 1, 54, 16, 11, 88), new BlockPos(0, 1, 71),
                List.of(west, east), false, TreasureHeist.THIEF_SPEED);
    }
}
