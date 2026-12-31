package com.killclaude.combat.gun.own.flamewar;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.own.GunTests;
import com.killclaude.dev.GunRange;
import net.minecraft.core.BlockPos;
import static com.killclaude.dev.TestKit.check;
import com.killclaude.combat.gun.own.Charge;
import net.minecraft.world.item.ItemStack;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What Flame War does. That its damage stays what it was is {@code gun_balance_flame_war}'s to say, and that all its files are there {@code own_gun_flame_war}'s. */
@GameTestHolder(KillClaude.MODID)
public final class FlameWarGameTests {
    private FlameWarGameTests() {}

    /** Every gun's tests run by themselves, so no other gun's shots are about. */
    private static final String BATCH = "gun_flame_war";

    /** It fires, hits the one in front of it, and has fewer rounds after. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void flameWarHits(GameTestHelper helper) {
        GunTests.hits(helper, FlameWar.GUN);
    }

    /** There is something to see on the bullet's way, and it is gone when the bullet has arrived. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void flameWarIsSeen(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 100, -10), 5);
        GunTests.hold(range, FlameWar.GUN);
        helper.runAtTickTime(8, () -> {
            range.reset();
            check(helper, range.fire(), "did not fire");
            check(helper, !GunTests.flying(range, BubbleShot.class).isEmpty(), "nothing to see");
        });
        helper.runAtTickTime(30, () -> {
            check(helper, GunTests.flying(range, BubbleShot.class).isEmpty(), "it is still there");
            range.done(helper);
        });
    }

    /** The shot that fills the meter is the big one, and the count starts again. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void flameWarPaysOff(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(64, 100, -10), 5);
        ItemStack gun = GunTests.hold(range, FlameWar.GUN);
        helper.runAtTickTime(8, () -> {
            Charge.set(gun, FlameWarTuning.CAPITALS_EVERY - 1);
            range.reset();
            check(helper, range.fire(), "did not fire");
            var seen = GunTests.flying(range, BubbleShot.class);
            check(helper, !seen.isEmpty() && seen.stream().allMatch(BubbleShot::big), "not the big one");
            check(helper, Charge.get(range.player().getMainHandItem()) == 0, "the count stayed");
        });
        helper.runAtTickTime(30, () -> range.done(helper));
    }
}
