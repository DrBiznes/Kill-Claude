package com.killclaude.combat.gun.own.breakingchange;

import static com.killclaude.combat.gun.own.breakingchange.BreakingChangeTuning.*;
import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.own.GunTests;
import com.killclaude.dev.GunRange;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What Breaking Change does. That its damage stays what it was is {@code gun_balance_breaking_change}'s to say, and that all its files are there {@code own_gun_breaking_change}'s. */
@GameTestHolder(KillClaude.MODID)
public final class BreakingChangeGameTests {
    private BreakingChangeGameTests() {}

    /** Every gun's tests run by themselves, so no other gun's shots are about. */
    private static final String BATCH = "gun_breaking_change";

    /** Breaking Change: down in the air lifts, speed is kept, and a shot along the ground only nudges. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void kickbackThrows(GameTestHelper helper) {
        Vec3 falling = BreakingChange.kick(new Vec3(0.4, -1.5, 0), new Vec3(0, -1, 0), false);
        check(helper, Math.abs(falling.y - KICK_AIR) < 1e-6 && Math.abs(falling.x - 0.4) < 1e-6, "falling: " + falling);
        Vec3 fast = BreakingChange.kick(new Vec3(0, 0, 2), new Vec3(0, 0, -1), false);
        check(helper, Math.abs(fast.z - 2) < 1e-6, "speed above the cap was changed: " + fast);
        Vec3 ground = BreakingChange.kick(Vec3.ZERO, new Vec3(0, 0, -1), true);
        check(helper, Math.abs(ground.z - KICK_GROUND) < 1e-6 && ground.y == 0, "on the ground: " + ground);
        helper.succeed();
    }

    /** The cracks hurt whoever stands beside the target once, and add nothing to the target. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void theGroundCracks(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 100, -10), 3);
        IronGolem beside = GunRange.golem(range, 2, 3), far = GunRange.golem(range, 0, 10);
        GunTests.hold(range, BreakingChange.GUN);
        helper.runAtTickTime(8, () -> {
            range.reset();
            check(helper, range.fire(), "it did not fire");
        });
        helper.runAtTickTime(20, () -> {
            check(helper, Math.abs(GunTests.hurt(beside) - FRACTURE_DAMAGE) < 0.3, "the cracks did " + GunTests.hurt(beside));
            check(helper, GunTests.hurt(far) == 0, "somebody seven blocks behind lost " + GunTests.hurt(far));
            check(helper, range.dealt() > 5 * FRACTURE_DAMAGE - 1, "the target lost only " + range.dealt());
            beside.discard();
            far.discard();
            range.done(helper);
        });
    }
}
