package com.killclaude.dev.melee;

import com.killclaude.KillClaude;
import com.killclaude.combat.melee.weapons.GodObject;
import com.killclaude.dev.MeleeBench;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
public final class GodObjectGameTests {
    private GodObjectGameTests() {}

    /** The hands clap on everyone on the field, and crush those near its middle. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_god_object", timeoutTicks = 160)
    public static void godObjectClapsAndCrushes(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "god_object", 5);
        LivingEntity middle = bench.enemy(0, GodObject.AHEAD);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(6, () -> bench.release(true));
        helper.runAtTickTime(5 + GodObject.CLAPPED + 4, () -> bench.lost(middle, GodObject.CLAP, "the clap"));
        helper.runAtTickTime(5 + GodObject.CRUSHED + 10, () -> {
            bench.lost(middle, GodObject.CLAP + GodObject.CRUSH, "clap and crush");
            bench.done();
        });
    }

    /** Putting the fists away takes the hands with them: no clap. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_god_object_away", timeoutTicks = 160)
    public static void godObjectEndsWhenPutAway(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "god_object", 6);
        LivingEntity middle = bench.enemy(0, GodObject.AHEAD);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(6, () -> bench.release(true));
        helper.runAtTickTime(15, bench::putAway);
        helper.runAtTickTime(90, () -> {
            bench.lost(middle, 0, "with the fists put away");
            bench.done();
        });
    }
}
