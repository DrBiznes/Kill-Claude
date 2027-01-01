package com.killclaude.dev.melee;

import com.killclaude.KillClaude;
import com.killclaude.combat.melee.weapons.HighVoltage;
import com.killclaude.combat.status.Status;
import com.killclaude.combat.status.Statuses;
import com.killclaude.dev.MeleeBench;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
public final class HighVoltageGameTests {
    private HighVoltageGameTests() {}

    /** The slam strikes what is near, lightning leaps on to who is farther off, and all of them are shocked. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_high_voltage", timeoutTicks = 80)
    public static void highVoltageLeapsOn(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "high_voltage", 4);
        LivingEntity near = bench.enemy(0, 3), next = bench.enemy(0, 10), after = bench.enemy(0, 17);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(6, () -> bench.release(true));
        helper.runAtTickTime(20, () -> {
            bench.lost(near, HighVoltage.SLAM, "the slam");
            bench.lost(next, HighVoltage.LEAP_DAMAGE, "the first leap");
            bench.lost(after, HighVoltage.LEAP_DAMAGE, "the second leap");
            bench.check(Statuses.has(after, Status.SHOCK), "not shocked");
            bench.done();
        });
    }
}
