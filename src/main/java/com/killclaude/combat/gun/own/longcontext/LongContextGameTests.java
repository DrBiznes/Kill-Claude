package com.killclaude.combat.gun.own.longcontext;

import static com.killclaude.combat.gun.own.GunTests.hold;
import static com.killclaude.combat.gun.own.longcontext.LongContextTuning.*;
import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.own.Charge;
import com.killclaude.combat.gun.own.GunTests;
import com.killclaude.dev.GunRange;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What Long Context does. That its damage stays what it was is {@code gun_balance_long_context}'s to say, and that all its files are there {@code own_gun_long_context}'s. */
@GameTestHolder(KillClaude.MODID)
public final class LongContextGameTests {
    private LongContextGameTests() {}

    /** Every gun's tests run by themselves, so no other gun's shots are about. */
    private static final String BATCH = "gun_long_context";

    /** Long Context: one shot through three, each hit harder than the one before. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void longContextReadsTheLine(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 102, -10), 4);
        IronGolem second = GunRange.golem(range, 0, 7), third = GunRange.golem(range, 0, 10);
        hold(range, LongContext.GUN);
        helper.runAtTickTime(5, () -> {
            check(helper, ArtificeBridge.fireForTest(range.player(), new Vec3(0, 0, 1)), "did not fire");
        });
        helper.runAtTickTime(12, () -> {
            float a = range.dealt(), b = second.getMaxHealth() - second.getHealth(), c = third.getMaxHealth() - third.getHealth();
            KillClaude.LOGGER.info("[weapons] long_context line: {} {} {}", a, b, c);
            check(helper, a > 0 && GunRange.near(b, a, 1 + LINE_PER_ENEMY) && GunRange.near(c, a, 1 + 2 * LINE_PER_ENEMY), "line " + a + " " + b + " " + c);
            second.discard();
            third.discard();
            range.done(helper);
        });
    }

    /** The fourth lance brings the scroll: over all in the lane, not over the one beside it, and once each. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void scrollRollsDownTheLane(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 110, -10), 4);
        BlockPos.betweenClosed(range.base().offset(-4, 1, 1), range.base().offset(4, 4, 14)).forEach(at -> range.level().removeBlock(at, false));
        IronGolem far = GunRange.golem(range, 1, 9), beside = GunRange.golem(range, 3, 6);
        ItemStack gun = hold(range, LongContext.GUN);
        Charge.set(gun, SCROLL_EVERY - 1);
        helper.runAtTickTime(5, () -> {
            range.reset();
            check(helper, ArtificeBridge.fireForTest(range.player(), new Vec3(0, 0, 1)), "did not fire");
            check(helper, Charge.get(range.player().getMainHandItem()) == 0, "the count did not start again");
        });
        float[] lance = new float[1];
        helper.runAtTickTime(8, () -> lance[0] = range.dealt());
        helper.runAtTickTime(45, () -> {
            float near = range.dealt() - lance[0], there = GunTests.hurt(far), aside = GunTests.hurt(beside);
            KillClaude.LOGGER.info("[weapons] long_context scroll: lance {}, then {} {} {}", lance[0], near, there, aside);
            check(helper, lance[0] > 0 && GunRange.near(near, lance[0], SCROLL_PART), "lance " + lance[0] + ", scroll " + near);
            check(helper, there >= near * 0.95f, "the far one lost " + there);
            check(helper, aside == 0, "the one beside the lane lost " + aside);
            far.discard();
            beside.discard();
            range.done(helper);
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void longContextSays(GameTestHelper helper) {
        GunTests.says(helper, LongContext.GUN, LINE_PER_ENEMY * 100, SCROLL_EVERY);
    }
}
