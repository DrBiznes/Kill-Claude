package com.killclaude.dev.melee;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.melee.weapons.BitShift;
import com.killclaude.dev.MeleeBench;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
public final class BitShiftGameTests {
    private BitShiftGameTests() {}

    private static double blow(MeleeBench bench, LivingEntity by) {
        double before = bench.player().getHealth();
        Combat.api().damage(DamageEvent.of(by, bench.player(), KcIds.id("test"), DamageEvent.Kind.MELEE, 20).noCrit());
        double lost = before - bench.player().getHealth();
        bench.player().setHealth(bench.player().getMaxHealth());
        return lost;
    }

    /** The guard takes most of a blow from the front and none from behind, and each it catches doubles the counter, twice at most. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_bit_shift", timeoutTicks = 100)
    public static void bitShiftGuardsAndCounters(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "bit_shift", 0);
        LivingEntity front = bench.enemy(0, 3);
        LivingEntity behind = bench.enemy(0, -3);
        double[] plain = {0};
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(3, () -> plain[0] = blow(bench, front));
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(9, () -> bench.check(Math.abs(blow(bench, behind) - plain[0]) < 0.01, "a blow from behind was caught"));
        helper.runAtTickTime(12, () -> {
            double took = blow(bench, front);
            bench.check(Math.abs(took - plain[0] * (1 - BitShift.BLOCK)) < 0.01, "guarded it took " + took + " of " + plain[0]);
        });
        helper.runAtTickTime(16, () -> blow(bench, front));
        helper.runAtTickTime(20, () -> blow(bench, front));
        helper.runAtTickTime(24, () -> bench.release(true));
        helper.runAtTickTime(40, () -> {
            bench.lost(front, BitShift.COUNTER * 4, "the counter after three blows");
            bench.lost(behind, 0, "the counter does not reach behind");
            bench.check(Math.abs(blow(bench, front) - plain[0]) < 0.01, "the guard stayed up after the counter");
            bench.done();
        });
    }

    /** Put away, the guard is gone and the walk is as it was. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_bit_shift_away", timeoutTicks = 100)
    public static void bitShiftGuardEndsWithTheWeapon(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "bit_shift", 1);
        LivingEntity front = bench.enemy(0, 3);
        double[] plain = {0};
        double speed = bench.player().getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(3, () -> plain[0] = blow(bench, front));
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(10, bench::putAway);
        helper.runAtTickTime(16, () -> {
            bench.check(Math.abs(blow(bench, front) - plain[0]) < 0.01, "the guard stayed up");
            bench.check(Math.abs(bench.player().getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) - speed) < 1e-6, "still slow");
            bench.lost(front, 0, "no counter from a weapon put away");
            bench.done();
        });
    }
}
