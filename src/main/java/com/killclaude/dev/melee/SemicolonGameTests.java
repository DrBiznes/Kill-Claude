package com.killclaude.dev.melee;

import com.killclaude.KillClaude;
import com.killclaude.combat.melee.weapons.Semicolon;
import com.killclaude.dev.MeleeBench;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
public final class SemicolonGameTests {
    private SemicolonGameTests() {}

    /** RMB puts the player behind whom they face, and stabs once. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_semicolon", timeoutTicks = 80)
    public static void semicolonHopsBehind(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "semicolon", 0);
        LivingEntity target = bench.enemy(0, 5);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(7, () -> bench.release(true));
        helper.runAtTickTime(12, () -> {
            bench.lost(target, Semicolon.BACKSTAB, "the backstab");
            bench.check(bench.player().getZ() > target.getZ(), "not behind it");
            bench.done();
        });
    }
}
