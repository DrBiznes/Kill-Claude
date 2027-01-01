package com.killclaude.dev.melee;

import com.killclaude.KillClaude;
import com.killclaude.combat.melee.weapons.HeapDump;
import com.killclaude.dev.MeleeBench;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
public final class HeapDumpGameTests {
    private HeapDumpGameTests() {}

    /** The load is a cone: far ahead yes, beside and behind no. Nothing lands before the shovel comes up. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_heap_cone", timeoutTicks = 100)
    public static void heapDumpFlingsACone(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "heap_dump", 41);
        LivingEntity near = bench.enemy(0, 2.5), far = bench.enemy(1.5, 8), beside = bench.enemy(5, 2), behind = bench.enemy(0, -3);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(7, () -> bench.release(true));
        helper.runAtTickTime(5 + HeapDump.FLING - 2, () -> bench.lost(near, 0, "before the shovel is up"));
        helper.runAtTickTime(30, () -> {
            bench.lost(near, HeapDump.LOAD, "right ahead");
            bench.lost(far, HeapDump.LOAD, "far ahead");
            bench.lost(beside, 0, "beside");
            bench.lost(behind, 0, "behind");
            bench.done();
        });
    }
}
