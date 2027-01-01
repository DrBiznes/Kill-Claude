package com.killclaude.dev.melee;

import com.killclaude.KillClaude;
import com.killclaude.combat.melee.weapons.Counterweight;
import com.killclaude.dev.MeleeBench;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
public final class CounterweightGameTests {
    private CounterweightGameTests() {}

    /** The further the fall, the harder the slam, up to its most. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_weight_height")
    public static void counterweightHitsHarderFromHigher(GameTestHelper helper) {
        helper.assertTrue(Counterweight.slam(0) == Counterweight.SLAM, "from the floor: " + Counterweight.slam(0));
        helper.assertTrue(Counterweight.slam(Counterweight.FREE_FALL + 2) == Counterweight.SLAM + 2 * Counterweight.PER_BLOCK, "two blocks more");
        helper.assertTrue(Counterweight.slam(100) == Counterweight.SLAM_MOST, "from very high: " + Counterweight.slam(100));
        helper.succeed();
    }

    /** It comes down all round, and only as far as it says. The test's player has no client to lift it. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_weight_slam", timeoutTicks = 120)
    public static void counterweightSlamsAllRound(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "counterweight", 42);
        LivingEntity ahead = bench.enemy(0, 3.5), behind = bench.enemy(0, -3.5), far = bench.enemy(0, 9);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(7, () -> bench.release(true));
        helper.runAtTickTime(60, () -> {
            bench.lost(ahead, Counterweight.SLAM, "ahead");
            bench.lost(behind, Counterweight.SLAM, "behind");
            bench.lost(far, 0, "out of reach");
            bench.done();
        });
    }
}
