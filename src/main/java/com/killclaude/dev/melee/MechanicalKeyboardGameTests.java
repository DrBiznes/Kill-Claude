package com.killclaude.dev.melee;

import com.killclaude.KillClaude;
import com.killclaude.combat.melee.weapons.MechanicalKeyboard;
import com.killclaude.dev.MeleeBench;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
public final class MechanicalKeyboardGameTests {
    private MechanicalKeyboardGameTests() {}

    /** The fan reaches far and to the sides, hurts each enemy once however many keys cross it, and leaves those behind alone. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_mechanical_keyboard", timeoutTicks = 100)
    public static void mechanicalKeyboardScattersKeys(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "mechanical_keyboard", 0);
        LivingEntity near = bench.enemy(0, 1.2), far = bench.enemy(0, 8), side = bench.enemy(3, 4), behind = bench.enemy(0, -3);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(7, () -> bench.release(true));
        helper.runAtTickTime(5 + MechanicalKeyboard.LANDS + MechanicalKeyboard.FLIGHT + 5, () -> {
            bench.lost(near, MechanicalKeyboard.KEY_DAMAGE, "close in front");
            bench.lost(far, MechanicalKeyboard.KEY_DAMAGE, "eight blocks off");
            bench.lost(side, MechanicalKeyboard.KEY_DAMAGE, "off to the side");
            bench.lost(behind, 0, "behind");
            bench.done();
        });
    }
}
