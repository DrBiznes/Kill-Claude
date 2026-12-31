package com.killclaude.dev.melee;

import com.killclaude.KillClaude;
import com.killclaude.combat.melee.weapons.AbsoluteZero;
import com.killclaude.combat.status.Statuses;
import com.killclaude.dev.MeleeBench;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
public final class AbsoluteZeroGameTests {
    private AbsoluteZeroGameTests() {}

    /** Held, the ice reaches far ahead and to the sides, freezes, and shatters for more. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_absolute_zero", timeoutTicks = 120)
    public static void absoluteZeroFreezesAndShatters(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "absolute_zero", 0);
        LivingEntity far = bench.enemy(0, 13), aside = bench.enemy(5, 9.4), behind = bench.enemy(0, -4);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(3, () -> bench.press(true));
        helper.runAtTickTime(3 + AbsoluteZero.CHARGE + 4, () -> bench.release(true));
        helper.runAtTickTime(45, () -> {
            bench.lost(far, AbsoluteZero.SPIKE_HELD, "the ice far ahead");
            bench.lost(aside, AbsoluteZero.SPIKE_HELD, "the line to the side");
            bench.check(Statuses.frozen(far), "not frozen");
        });
        helper.runAtTickTime(95, () -> {
            bench.lost(far, AbsoluteZero.SPIKE_HELD + AbsoluteZero.SHATTER, "after the shatter");
            bench.lost(behind, 0, "somebody behind");
            bench.check(!Statuses.frozen(far), "still frozen");
            bench.done();
        });
    }

    /** A tap makes one short line that freezes nobody, and the walk is as before. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_absolute_zero", timeoutTicks = 80)
    public static void absoluteZeroTapIsSmall(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "absolute_zero", 1);
        LivingEntity near = bench.enemy(0, 5), far = bench.enemy(0, 14);
        double[] walk = {0};
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(2, () -> walk[0] = bench.player().getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED));
        helper.runAtTickTime(3, () -> bench.press(true));
        helper.runAtTickTime(5, () -> bench.release(true));
        helper.runAtTickTime(40, () -> {
            bench.check(bench.lost(near) >= AbsoluteZero.SPIKE && bench.lost(near) < AbsoluteZero.SPIKE_HELD, "a tap did " + bench.lost(near));
            bench.lost(far, 0, "beyond the short line");
            bench.check(!Statuses.frozen(near), "a tap froze");
            bench.check(Math.abs(bench.player().getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) - walk[0]) < 1e-6, "still slowed");
            bench.done();
        });
    }
}
