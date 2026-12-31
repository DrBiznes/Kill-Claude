package com.killclaude.dev.melee;

import com.killclaude.KillClaude;
import com.killclaude.combat.melee.weapons.Breakpoint;
import com.killclaude.dev.MeleeBench;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
public final class BreakpointGameTests {
    private BreakpointGameTests() {}

    /** Whoever runs at the player through the stakes is hurt and stays on the far side of them. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_breakpoint", timeoutTicks = 100)
    public static void breakpointStopsAChaser(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "breakpoint", 0);
        LivingEntity runner = bench.enemy(0, 7);
        double line = bench.player().getZ() + Breakpoint.AHEAD;
        helper.onEachTick(() -> {
            bench.tick();
            // It runs at the player all the while. A test's enemy does not move by itself, so it is carried: back when thrown back.
            if (helper.getTick() <= 10 || helper.getTick() >= 70) return;
            double thrown = runner.getDeltaMovement().z;
            runner.teleportTo(runner.getX(), runner.getY(), runner.getZ() + (thrown > 0.01 ? thrown : -0.25));
            runner.setDeltaMovement(Vec3.ZERO);
        });
        helper.runAtTickTime(3, () -> bench.press(true));
        helper.runAtTickTime(5, () -> bench.release(true));
        helper.runAtTickTime(70, () -> {
            bench.check(bench.lost(runner) >= Breakpoint.CATCH, "the stakes did not hurt it");
            bench.check(bench.lost(runner) <= Breakpoint.CATCH * Breakpoint.TIMES + 0.1, "caught more often than it may be");
            bench.check(runner.getZ() > line - 0.3, "it got through: " + (runner.getZ() - line));
            bench.done();
        });
    }

    /** Put away, the stakes are gone and catch nobody. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_breakpoint", timeoutTicks = 80)
    public static void breakpointGoesWithTheSpear(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "breakpoint", 1);
        LivingEntity late = bench.enemy(0, 8);
        double line = bench.player().getZ() + Breakpoint.AHEAD;
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(3, () -> bench.press(true));
        helper.runAtTickTime(5, () -> bench.release(true));
        helper.runAtTickTime(20, bench::putAway);
        helper.runAtTickTime(30, () -> late.teleportTo(late.getX(), late.getY(), line));
        helper.runAtTickTime(45, () -> {
            bench.lost(late, 0, "stakes that are gone");
            bench.done();
        });
    }
}
