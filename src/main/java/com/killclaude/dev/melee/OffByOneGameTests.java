package com.killclaude.dev.melee;

import com.killclaude.KillClaude;
import com.killclaude.combat.melee.MeleeItem;
import com.killclaude.combat.melee.weapons.OffByOne;
import com.killclaude.dev.MeleeBench;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
public final class OffByOneGameTests {
    private OffByOneGameTests() {}

    /** Holds LMB for four hits of the chain, then lets go. */
    private static void fourHits(GameTestHelper helper, MeleeBench bench) {
        helper.onEachTick(() -> {
            if (helper.getTick() > 2 && MeleeItem.swings(bench.player()) >= 4) bench.release(false);
            bench.tick();
        });
        helper.runAtTickTime(2, () -> bench.press(false));
    }

    /** The cross cut, the fourth, is counted once more. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_obo_count", timeoutTicks = 100)
    public static void offByOneCountsOneMore(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "off_by_one", 20);
        LivingEntity target = bench.enemy(0, 2.2);
        fourHits(helper, bench);
        helper.runAtTickTime(60, () -> {
            bench.lost(target, 3 * OffByOne.CUT + OffByOne.CROSS + OffByOne.AGAIN, "three cuts, the cross and one more");
            bench.done();
        });
    }

    /** The knife cuts going out and coming back, and runs on past the thrower. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_obo_knife", timeoutTicks = 100)
    public static void offByOneRunsOnePast(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "off_by_one", 21);
        LivingEntity ahead = bench.enemy(0, 6), behind = bench.enemy(0, -3);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(7, () -> bench.release(true));
        helper.runAtTickTime(50, () -> {
            bench.lost(ahead, 2 * OffByOne.DAMAGE, "out and back");
            bench.lost(behind, OffByOne.DAMAGE, "one past the end");
            bench.done();
        });
    }

    /** Another thing in the hand, and the knife is gone. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_obo_away", timeoutTicks = 100)
    public static void offByOneKnifeGoesWithTheHand(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "off_by_one", 22);
        LivingEntity behind = bench.enemy(0, -3);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(7, () -> bench.release(true));
        helper.runAtTickTime(10, bench::putAway);
        helper.runAtTickTime(50, () -> {
            bench.lost(behind, 0, "after putting it away");
            bench.done();
        });
    }
}
