package com.killclaude.combat.gun.own.kernelpanic;

import static com.killclaude.combat.gun.own.GunTests.flying;
import static com.killclaude.combat.gun.own.GunTests.hold;
import static com.killclaude.combat.gun.own.GunTests.hurt;
import static com.killclaude.combat.gun.own.kernelpanic.KernelPanicTuning.*;
import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.own.GunTests;
import com.killclaude.dev.GunRange;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.animal.IronGolem;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What Kernel Panic does. That its damage stays what it was is {@code gun_balance_kernel_panic}'s to say, and that all its files are there {@code own_gun_kernel_panic}'s. */
@GameTestHolder(KillClaude.MODID)
public final class KernelPanicGameTests {
    private KernelPanicGameTests() {}

    /** Every gun's tests run by themselves, so no other gun's shots are about. */
    private static final String BATCH = "gun_kernel_panic";

    /** Kernel Panic: the shell goes off on whom it hits and again a moment later, harder, and the one beside them gets both. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 80)
    public static void shellsGoOffTwice(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(64, 100, -10), 5);
        IronGolem beside = GunRange.golem(range, 2, 5);
        hold(range, KernelPanic.GUN);
        float[] first = {0};
        helper.runAtTickTime(5, () -> {
            range.reset();
            check(helper, range.fire(), "did not fire");
        });
        helper.runAtTickTime(5 + PANIC_GAP - 2, () -> first[0] = range.dealt());
        helper.runAtTickTime(40, () -> {
            float both = (float) (PANIC_DAMAGE * (1 + PANIC_AGAIN));
            check(helper, GunRange.near(first[0], (float) PANIC_DAMAGE, 1), "the first blast dealt " + first[0]);
            check(helper, GunRange.near(range.dealt(), both, 1), "both dealt " + range.dealt() + ", not " + both);
            check(helper, GunRange.near(hurt(beside), both, 1), "beside it " + hurt(beside));
            check(helper, flying(range, ShellShot.class).isEmpty(), "the shell is still there");
            beside.discard();
            range.done(helper);
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void kernelPanicSays(GameTestHelper helper) {
        GunTests.says(helper, KernelPanic.GUN, PANIC_AGAIN * 100);
    }
}
