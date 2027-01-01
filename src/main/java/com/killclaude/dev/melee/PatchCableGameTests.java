package com.killclaude.dev.melee;

import com.killclaude.KillClaude;
import com.killclaude.combat.melee.weapons.PatchCable;
import com.killclaude.dev.MeleeBench;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
public final class PatchCableGameTests {
    private PatchCableGameTests() {}

    /** A sweep does more to whoever only the tip reaches. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_patch_cable_tip", timeoutTicks = 80)
    public static void patchCableTipHurtsMore(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "patch_cable", 0);
        LivingEntity near = bench.enemy(0, 2.5), far = bench.enemy(0, 5.2);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(false));
        helper.runAtTickTime(6, () -> bench.release(false));
        helper.runAtTickTime(14, () -> {
            bench.lost(near, PatchCable.SWEEP, "the near one");
            bench.lost(far, PatchCable.TIP_SWEEP, "the one at the tip");
            bench.done();
        });
    }

    /** RMB cracks straight out, much harder at the far end. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_patch_cable_crack", timeoutTicks = 80)
    public static void patchCableCracks(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "patch_cable", 1);
        LivingEntity near = bench.enemy(0, 3), far = bench.enemy(0, 8), beside = bench.enemy(3, 6);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(7, () -> bench.release(true));
        helper.runAtTickTime(20, () -> {
            bench.lost(near, PatchCable.CRACK, "along the cable");
            bench.lost(far, PatchCable.CRACK_TIP, "at its end");
            bench.lost(beside, 0, "beside it");
            bench.done();
        });
    }
}
