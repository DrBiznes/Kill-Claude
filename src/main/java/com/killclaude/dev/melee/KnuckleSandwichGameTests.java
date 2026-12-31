package com.killclaude.dev.melee;

import com.killclaude.KillClaude;
import com.killclaude.combat.melee.weapons.KnuckleSandwich;
import com.killclaude.dev.MeleeBench;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
public final class KnuckleSandwichGameTests {
    private KnuckleSandwichGameTests() {}

    /** The uppercut hits whoever stands close ahead, once, and nobody behind. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_knuckle_sandwich", timeoutTicks = 80)
    public static void knuckleSandwichUppercut(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "knuckle_sandwich", 1);
        LivingEntity ahead = bench.enemy(0, 2.5), behind = bench.enemy(0, -2.5), far = bench.enemy(0, 7);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(6, () -> bench.release(true));
        helper.runAtTickTime(20, () -> {
            bench.lost(ahead, KnuckleSandwich.UPPERCUT, "the uppercut");
            bench.lost(behind, 0, "behind");
            bench.lost(far, 0, "out of reach");
            bench.done();
        });
    }
}
