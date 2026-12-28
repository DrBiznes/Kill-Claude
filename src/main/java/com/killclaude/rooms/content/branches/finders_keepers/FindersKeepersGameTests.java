package com.killclaude.rooms.content.branches.finders_keepers;

import com.killclaude.KillClaude;
import com.killclaude.director.Economy;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.EvictorEntity;
import com.killclaude.rooms.level.LevelChecks;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.save.Facts;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Game tests for Finders Keepers: level reachability/unguarded checks, real EvictorEntity + GoldenThings
 * pickup cancellation and plinth return, mutual-exclusion shelf tipping, Economy.pay scaling, and Facts
 * persistence of lost treasures.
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

    /**
     * GoldenThings pickup is always cancelled for players (never lands in bag), walking over a dropped
     * golden thing teleports it back to its plinth slot, and EvictorEntity.steal wires up cleanly.
     */
    @GameTest(template = "empty", batch = BATCH)
    public static void evictorAndGoldenPickupReturn(GameTestHelper helper) {
        TreasureHeist.init();
        Vec3 plinthWorld = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 2, 2))).add(0, 0.55, 0);
        Vec3 droppedWorld = plinthWorld.add(4.0, 0, 0);
        Vec3 holeWorld = plinthWorld.add(-6.0, 0, 0);

        ItemEntity golden = GoldenThings.put(helper.getLevel(), GoldenThings.SPOON.get(), droppedWorld);
        AtomicInteger returns = new AtomicInteger();
        TreasureHeist.trackGoldenItem(golden, plinthWorld, returns::incrementAndGet);

        EvictorEntity evictor = EnemyEntities.EVICTOR.get().create(helper.getLevel());
        helper.assertTrue(evictor != null, "failed to create EvictorEntity");
        evictor.moveTo(holeWorld.x, holeWorld.y, holeWorld.z, 0, 0);
        evictor.steal(List.of(holeWorld), thing -> {});
        helper.getLevel().addFreshEntity(evictor);

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        try {
            helper.assertTrue(!golden.hasPickUpDelay(), "golden item should keep pickup delay at 0 for Evictors");

            // Player touching dropped golden item: pickup cancelled and item teleported back to plinth.
            ItemEntityPickupEvent.Pre firstTouch = new ItemEntityPickupEvent.Pre(player, golden);
            NeoForge.EVENT_BUS.post(firstTouch);
            helper.assertTrue(firstTouch.canPickup() == TriState.FALSE, "player must never pick up a golden thing");
            helper.assertTrue(golden.position().distanceTo(plinthWorld) < 0.05,
                    "dropped golden thing should return to plinth, was at " + golden.position());
            helper.assertTrue(returns.get() == 1, "expected 1 return callback, got " + returns.get());

            // Touching it again while already on the plinth still cancels pickup without re-triggering return.
            ItemEntityPickupEvent.Pre plinthTouch = new ItemEntityPickupEvent.Pre(player, golden);
            NeoForge.EVENT_BUS.post(plinthTouch);
            helper.assertTrue(plinthTouch.canPickup() == TriState.FALSE, "plinth golden thing must still block pickup");
            helper.assertTrue(returns.get() == 1, "already-on-plinth golden thing should not fire return again");
        } finally {
            TreasureHeist.untrackGoldenItem(golden);
            golden.discard();
            evictor.discard();
        }
        helper.succeed();
    }

    /** Tipping one shelf shuts its hole and lifts the other so both holes are never blocked at once. */
    @GameTest(template = "empty", batch = BATCH)
    public static void mutualExclusionShelfTipping(GameTestHelper helper) {
        TreasureHeist.Session session = new TreasureHeist.Session(testPlan());
        helper.assertTrue(session.unblockedHoles().size() == 2, "both holes should start unblocked");

        helper.assertTrue(session.tipHole("west"), "tipping west shelf should succeed");
        helper.assertTrue(!session.tipHole("west"), "tipping west shelf twice should return false");
        helper.assertTrue(session.isHoleBlocked("west") && !session.isHoleBlocked("east"),
                "only west hole should be blocked");
        helper.assertTrue(session.unblockedHoles().size() == 1 && "east".equals(session.unblockedHoles().getFirst().id()),
                "only east hole should remain open");

        // Tipping east immediately lifts west back up.
        helper.assertTrue(session.tipHole("east"), "tipping east shelf should succeed");
        helper.assertTrue(session.isHoleBlocked("east") && !session.isHoleBlocked("west"),
                "tipping east should lift west back up");
        helper.assertTrue(session.unblockedHoles().size() == 1 && "west".equals(session.unblockedHoles().getFirst().id()),
                "only west hole should remain open");
        helper.succeed();
    }

    /** Three against three and then one against one finds the brass one, wherever it is. */
    @GameTest(template = "empty", batch = BATCH)
    public static void twoWeighingsAreEnough(GameTestHelper helper) {
        for (int brass = 0; brass < LostScales.THINGS; brass++) {
            int three = third(LostScales.weigh(new int[] {1, 1, 1, 2, 2, 2, 0, 0, 0}, brass)) * 3;
            int[] on = new int[LostScales.THINGS];
            on[three] = 1;
            on[three + 1] = 2;
            int found = three + third(LostScales.weigh(on, brass));
            helper.assertTrue(found == brass, "found " + found + " and it was " + brass);
        }
        helper.succeed();
    }

    /** The light side holds it, or it was not on the scales. */
    private static int third(int weighed) {
        return weighed < 0 ? 0 : weighed > 0 ? 1 : 2;
    }

    /** Payout scales via Economy.pay and lost treasure indices persist in Facts across re-entry. */
    @GameTest(template = "empty", batch = BATCH)
    public static void economyPayAndFactsPersistence(GameTestHelper helper) {
        TreasureHeist.Plan plan = testPlan();
        Facts facts = new Facts();
        Facts.Place place = facts.at(FindersKeepers.ID);

        TreasureHeist.Session first = new TreasureHeist.Session(plan);
        helper.assertTrue(first.bonusTokens(1) == 5 * Economy.pay(TreasureHeist.BASE_TOKENS_PER_SAVED, 1),
                "layer 1 full payout should use Economy.pay");
        helper.assertTrue(first.bonusTokens(2) == 5 * Economy.pay(TreasureHeist.BASE_TOKENS_PER_SAVED, 2),
                "layer 2 full payout should use Economy.pay");
        helper.assertTrue(first.bonusTokens(1) == 25 && first.bonusTokens(2) == 40,
                "expected 25 on L1 and 40 on L2, got " + first.bonusTokens(1) + " / " + first.bonusTokens(2));

        // Lose treasures 1 and 3 and persist them into Facts.
        helper.assertTrue(first.markLost(first.treasures.get(1), place), "marking index 1 lost should return true");
        helper.assertTrue(!first.markLost(first.treasures.get(1), place), "marking index 1 lost twice should return false");
        helper.assertTrue(first.markLost(first.treasures.get(3), place), "marking index 3 lost should return true");
        helper.assertTrue(first.savedCount() == 3, "expected 3 saved treasures");
        helper.assertTrue(first.bonusTokens(2) == 3 * Economy.pay(TreasureHeist.BASE_TOKENS_PER_SAVED, 2),
                "partial payout should scale with saved count");

        // Re-entering the room creates a fresh Session and restores lost items from Facts.
        TreasureHeist.Session reloaded = new TreasureHeist.Session(plan);
        reloaded.restoreLost(place);
        helper.assertTrue(reloaded.treasures.get(1).lost && reloaded.treasures.get(3).lost,
                "lost treasures 1 and 3 should stay lost after re-entry");
        helper.assertTrue(!reloaded.treasures.get(0).lost && !reloaded.treasures.get(2).lost && !reloaded.treasures.get(4).lost,
                "saved treasures should remain present after re-entry");
        helper.assertTrue(reloaded.savedCount() == 3, "reloaded session should still have 3 saved treasures");

        // Losing all remaining treasures pays 0.
        for (TreasureHeist.Treasure t : reloaded.treasures) reloaded.markLost(t, place);
        helper.assertTrue(reloaded.savedCount() == 0 && reloaded.bonusTokens(2) == 0,
                "losing all 5 should yield 0 bonus tokens");
        helper.succeed();
    }

    private static TreasureHeist.Plan testPlan() {
        TreasureHeist.Hole west = new TreasureHeist.Hole("west", new BlockPos(-16, 1, 71), new BlockPos(-15, 1, 71), "shelf_west");
        TreasureHeist.Hole east = new TreasureHeist.Hole("east", new BlockPos(16, 1, 71), new BlockPos(15, 1, 71), "shelf_east");
        return new TreasureHeist.Plan("shelves", Site.box(-16, 1, 54, 16, 11, 88), new BlockPos(0, 1, 71),
                List.of(west, east), false);
    }
}
