package com.killclaude.dev.melee;

import com.killclaude.KillClaude;
import com.killclaude.combat.melee.Stasis;
import com.killclaude.combat.melee.weapons.KillSwitch;
import com.killclaude.dev.MeleeBench;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
public final class KillSwitchGameTests {
    private KillSwitchGameTests() {}

    /** The button stops everyone round the player, and no one farther off; a boss is hurt and not held. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_kill_switch", timeoutTicks = 100)
    public static void killSwitchStopsAllButBosses(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "kill_switch", 0);
        LivingEntity near = bench.enemy(0, 3), behind = bench.enemy(0, -3), far = bench.enemy(0, 7), boss = bench.enemy(3, 0);
        boss.addTag(Stasis.AS_BOSS);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(7, () -> bench.release(true));
        helper.runAtTickTime(5 + KillSwitch.PRESS_LANDS + 3, () -> {
            bench.lost(near, KillSwitch.PRESS_DAMAGE, "in front");
            bench.lost(behind, KillSwitch.PRESS_DAMAGE, "behind");
            bench.lost(boss, KillSwitch.PRESS_DAMAGE, "the boss");
            bench.lost(far, 0, "out of reach");
            bench.check(Stasis.held(near) && Stasis.held(behind), "not stopped");
            bench.check(!Stasis.held(boss), "a boss was held");
        });
        helper.runAtTickTime(5 + KillSwitch.PRESS_LANDS + KillSwitch.PRESS_STUN + 8, () -> {
            bench.check(!Stasis.held(near), "still stopped");
            bench.done();
        });
    }
}
