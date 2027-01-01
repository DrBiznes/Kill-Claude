package com.killclaude.combat.gun.own.notfound;

import static com.killclaude.combat.gun.own.GunTests.flying;
import static com.killclaude.combat.gun.own.GunTests.hold;
import static com.killclaude.combat.gun.own.GunTests.hurt;
import static com.killclaude.combat.gun.own.notfound.NotFoundTuning.*;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What 404 does. That its damage stays what it was is {@code gun_balance_not_found}'s to say, and that all its files are there {@code own_gun_not_found}'s. */
@GameTestHolder(KillClaude.MODID)
public final class NotFoundGameTests {
    private NotFoundGameTests() {}

    /** Every gun's tests run by themselves, so no other gun's shots are about. */
    private static final String BATCH = "gun_not_found";

    /** Shot at a wall, it finds the one behind it. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void lostBulletsArrive(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 134, -10), 5);
        for (int x = -2; x <= 2; x++) for (int y = 1; y <= 4; y++) range.level().setBlockAndUpdate(range.base().offset(x, y, 2), Blocks.STONE.defaultBlockState());
        hold(range, NotFound.GUN);
        helper.runAtTickTime(5, () -> {
            range.reset();
            check(helper, range.fire(), "did not fire");
        });
        helper.runAtTickTime(20, () -> {
            for (int x = -2; x <= 2; x++) for (int y = 1; y <= 4; y++) range.level().setBlockAndUpdate(range.base().offset(x, y, 2), Blocks.AIR.defaultBlockState());
            check(helper, GunRange.near(range.dealt(), (float) LOST_DAMAGE, 1), "dealt " + range.dealt());
            check(helper, flying(range, LostShot.class).isEmpty(), "it is still there");
            range.done(helper);
        });
    }

    /** With nobody about, the round comes back. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void lostBulletsComeBack(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 190, -10), 5);
        range.target().discard();
        hold(range, NotFound.GUN);
        helper.runAtTickTime(5, () -> {
            check(helper, ArtificeBridge.fireForTest(range.player(), new Vec3(0, 0, 1)), "did not fire");
            check(helper, ArtificeBridge.magazineCount(range.player().getMainHandItem()) == LOST_MAGAZINE - 1, "it cost no round");
        });
        helper.runAtTickTime(20, () -> {
            check(helper, ArtificeBridge.magazineCount(range.player().getMainHandItem()) == LOST_MAGAZINE, "the round is gone");
            range.done(helper);
        });
    }

    /** The fourth that finds somebody does more, to those beside them too, and the count starts again. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 160)
    public static void theFourthDeletes(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 160, -10), 5);
        IronGolem beside = GunRange.golem(range, 2, 6);
        hold(range, NotFound.GUN);
        float[] three = {0};
        for (int i = 0; i < LOST_CHARGE; i++) {
            int shot = i;
            helper.runAtTickTime(5 + i * 20, () -> {
                if (shot == 0) range.reset();
                if (shot == LOST_CHARGE - 1) three[0] = range.dealt();
                check(helper, range.fire(), "shot " + shot);
            });
        }
        helper.runAtTickTime(5 + LOST_CHARGE * 20 + 10, () -> {
            check(helper, GunRange.near(three[0], (float) LOST_DAMAGE, LOST_CHARGE - 1), "the first ones dealt " + three[0]);
            check(helper, GunRange.near(range.dealt() - three[0], (float) LOST_DAMAGE, 1 + LOST_DELETE), "the last dealt " + (range.dealt() - three[0]));
            check(helper, GunRange.near(hurt(beside), (float) LOST_DAMAGE, LOST_DELETE_NEAR), "beside it " + hurt(beside));
            check(helper, Charge.get(range.player().getMainHandItem()) == 0, "the count goes on");
            beside.discard();
            range.done(helper);
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void notFoundSays(GameTestHelper helper) {
        GunTests.says(helper, NotFound.GUN, LOST_CHARGE);
    }
}
