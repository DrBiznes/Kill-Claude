package com.killclaude.combat.gun.own.spraypray;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.own.GunTests;
import com.killclaude.dev.GunRange;
import net.minecraft.core.BlockPos;
import static com.killclaude.dev.TestKit.check;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What Spray and Pray does. That its damage stays what it was is {@code gun_balance_spray_pray}'s to say, and that all its files are there {@code own_gun_spray_pray}'s. */
@GameTestHolder(KillClaude.MODID)
public final class SprayPrayGameTests {
    private SprayPrayGameTests() {}

    /** Every gun's tests run by themselves, so no other gun's shots are about. */
    private static final String BATCH = "gun_spray_pray";

    /** It fires, hits the one in front of it, and has fewer rounds after. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void sprayPrayHits(GameTestHelper helper) {
        GunTests.hits(helper, SprayPray.GUN);
    }

    /** There is something to see on the bullet's way, and it is gone when the bullet has arrived. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void sprayPrayIsSeen(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 100, -10), 5);
        GunTests.hold(range, SprayPray.GUN);
        helper.runAtTickTime(8, () -> {
            range.reset();
            check(helper, range.fire(), "did not fire");
            check(helper, !GunTests.flying(range, DropShot.class).isEmpty(), "nothing to see");
        });
        helper.runAtTickTime(30, () -> {
            check(helper, GunTests.flying(range, DropShot.class).isEmpty(), "it is still there");
            range.done(helper);
        });
    }
}
