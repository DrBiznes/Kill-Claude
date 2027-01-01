package com.killclaude.dev.melee;

import com.killclaude.KillClaude;
import com.killclaude.combat.melee.weapons.TwoFactor;
import com.killclaude.dev.MeleeBench;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
public final class TwoFactorGameTests {
    private TwoFactorGameTests() {}

    /** One jab is two blows: most of it at once, the rest a moment later. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_two_factor_jab", timeoutTicks = 80)
    public static void twoFactorLandsTwice(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "two_factor", 2);
        LivingEntity one = bench.enemy(0, 2);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(false));
        helper.runAtTickTime(6, () -> {
            bench.release(false);
            bench.lost(one, TwoFactor.JAB * TwoFactor.FIRST, "the first part");
        });
        helper.runAtTickTime(20, () -> {
            bench.lost(one, TwoFactor.JAB, "both parts");
            bench.done();
        });
    }

    /** The clap's wave comes twice; putting the fists away between the two stops the second. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_two_factor_clap", timeoutTicks = 80)
    public static void twoFactorClapsTwice(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "two_factor", 3);
        LivingEntity far = bench.enemy(0, 6), beyond = bench.enemy(0, 10);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(6, () -> bench.release(true));
        helper.runAtTickTime(12, () -> bench.lost(far, TwoFactor.CLAP, "one wave"));
        helper.runAtTickTime(30, () -> {
            bench.lost(far, 2 * TwoFactor.CLAP, "both waves");
            bench.lost(beyond, 0, "past its reach");
            bench.done();
        });
    }
}
