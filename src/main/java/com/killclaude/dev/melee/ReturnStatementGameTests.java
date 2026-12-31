package com.killclaude.dev.melee;

import com.killclaude.KillClaude;
import com.killclaude.combat.melee.MeleeItem;
import com.killclaude.combat.melee.weapons.ReturnStatement;
import com.killclaude.dev.MeleeBench;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
public final class ReturnStatementGameTests {
    private ReturnStatementGameTests() {}

    private static boolean away(MeleeBench bench) {
        return bench.player().getInventory().getItem(0).has(DataComponents.CUSTOM_MODEL_DATA);
    }

    /** Thrown and let go: it hurts on the way out and again on the way back, and is in the hand again. LMB does nothing meanwhile. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_return_statement", timeoutTicks = 100)
    public static void returnStatementComesBack(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "return_statement", 0);
        LivingEntity target = bench.enemy(0, 7);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(6, () -> {
            bench.check(away(bench), "still looks held");
            bench.release(true);
            bench.press(false);
        });
        helper.runAtTickTime(8, () -> {
            bench.check(MeleeItem.swings(bench.player()) == 0, "swung with an empty hand");
            bench.release(false);
        });
        helper.runAtTickTime(5 + ReturnStatement.OUT + ReturnStatement.BACK + 5, () -> {
            bench.lost(target, ReturnStatement.OUT_DAMAGE + ReturnStatement.BACK_DAMAGE, "out and back");
            bench.check(!away(bench), "not back in the hand");
            bench.done();
        });
    }

    /** Held, it chews where it stopped. Put away in the middle, it is whole again. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_return_statement", timeoutTicks = 100)
    public static void returnStatementHangsAndIsPutAway(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "return_statement", 1);
        LivingEntity target = bench.enemy(0, ReturnStatement.THROW);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(5 + ReturnStatement.OUT + ReturnStatement.CHEW_EVERY * 2 + 3, () -> {
            bench.lost(target, ReturnStatement.OUT_DAMAGE + 2 * ReturnStatement.CHEW, "the way out and two bites");
            bench.putAway();
        });
        helper.runAtTickTime(5 + ReturnStatement.OUT + ReturnStatement.CHEW_EVERY * 2 + 6, () -> {
            bench.check(!away(bench), "put away and still looks thrown");
            bench.done();
        });
    }
}
