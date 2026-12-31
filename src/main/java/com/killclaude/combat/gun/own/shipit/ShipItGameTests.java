package com.killclaude.combat.gun.own.shipit;

import static com.killclaude.combat.gun.own.GunTests.flying;
import static com.killclaude.combat.gun.own.GunTests.hold;
import static com.killclaude.combat.gun.own.GunTests.hurt;
import static com.killclaude.combat.gun.own.shipit.ShipItTuning.*;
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

/** What Ship It does. That its damage stays what it was is {@code gun_balance_ship_it}'s to say, and that all its files are there {@code own_gun_ship_it}'s. */
@GameTestHolder(KillClaude.MODID)
public final class ShipItGameTests {
    private ShipItGameTests() {}

    /** Every gun's tests run by themselves, so no other gun's shots are about. */
    private static final String BATCH = "gun_ship_it";

    /** Ship It: the rocket takes the one beside too, for less, and all its hotfixes arrive at somebody. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void rocketsShipHotfixes(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(128, 100, -10), 8);
        IronGolem beside = GunRange.golem(range, 3, 8);
        hold(range, ShipIt.GUN);
        helper.runAtTickTime(5, () -> {
            range.reset();
            check(helper, range.fire(), "did not fire");
            check(helper, flying(range, RocketShot.class).size() == 1, "rockets: " + flying(range, RocketShot.class).size());
        });
        helper.runAtTickTime(90, () -> {
            double fixes = SHIP_HOTFIXES * SHIP_HOTFIX * SHIP_DAMAGE;
            float both = range.dealt() + hurt(beside);
            check(helper, range.dealt() >= SHIP_DAMAGE - 1, "the rocket dealt " + range.dealt());
            check(helper, hurt(beside) >= SHIP_DAMAGE * SHIP_EDGE - 1 && hurt(beside) < SHIP_DAMAGE + fixes, "beside it " + hurt(beside));
            // All four went to one of the two.
            check(helper, both >= SHIP_DAMAGE * (1 + SHIP_EDGE) + fixes - 2, "rocket and hotfixes dealt " + both);
            check(helper, range.level().getEntitiesOfClass(HotfixShot.class, range.player().getBoundingBox().inflate(40)).isEmpty(), "a hotfix is still out");
            beside.discard();
            range.done(helper);
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void shipItSays(GameTestHelper helper) {
        GunTests.says(helper, ShipIt.GUN, SHIP_HOTFIXES);
    }
}
