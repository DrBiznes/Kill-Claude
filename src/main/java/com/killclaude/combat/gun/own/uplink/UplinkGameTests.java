package com.killclaude.combat.gun.own.uplink;

import static com.killclaude.combat.gun.own.GunTests.flying;
import static com.killclaude.combat.gun.own.GunTests.hold;
import static com.killclaude.combat.gun.own.GunTests.hurt;
import static com.killclaude.combat.gun.own.uplink.UplinkTuning.*;
import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.own.Charge;
import com.killclaude.combat.gun.own.GunTests;
import com.killclaude.dev.GunRange;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.animal.IronGolem;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What Uplink does. That its damage stays what it was is {@code gun_balance_uplink}'s to say, and that all its files are there {@code own_gun_uplink}'s. */
@GameTestHolder(KillClaude.MODID)
public final class UplinkGameTests {
    private UplinkGameTests() {}

    /** Every gun's tests run by themselves, so no other gun's shots are about. */
    private static final String BATCH = "gun_uplink";

    /** Uplink: the first rounds only mark the spot, the pillar comes down with a pulse, then every round is one, and it goes when the rounds stop. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void pillarComesDown(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(160, 100, -10), 6);
        hold(range, Uplink.GUN);
        int rounds = 8, every = UPLINK_FIRE_DELAY + 2;
        float[] early = {0};
        for (int i = 0; i < rounds; i++) {
            int shot = i;
            helper.runAtTickTime(5 + i * every, () -> {
                if (shot == 0) range.reset();
                check(helper, range.fire(), "round " + shot);
                check(helper, flying(range, PillarShot.class).size() == 1, "pillars: " + flying(range, PillarShot.class).size());
            });
        }
        helper.runAtTickTime(5 + UPLINK_LOCK - 3, () -> early[0] = range.dealt());
        helper.runAtTickTime(5 + rounds * every + 2, () -> {
            // Its coming down is a pulse. After that a round fired at tick t is one if the pillar, born with the first, is UPLINK_LOCK old by then.
            int pulses = 1;
            for (int i = 0; i < rounds; i++) if (i * every >= UPLINK_LOCK) pulses++;
            check(helper, early[0] == 0, "it hurt before it was down: " + early[0]);
            check(helper, GunRange.near(range.dealt(), (float) (pulses * UPLINK_DAMAGE), 1), "dealt " + range.dealt() + " in " + pulses + " pulses");
        });
        helper.runAtTickTime(5 + rounds * every + UPLINK_LINGER + 6, () -> {
            check(helper, flying(range, PillarShot.class).isEmpty(), "the pillar stayed");
            range.done(helper);
        });
    }

    /** With the last round of the charge the light opens up, and reaches somebody the pillar alone doesn't. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void lightOpensUp(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(160, 130, -10), 6);
        IronGolem beside = GunRange.golem(range, 4, 6);
        Charge.set(hold(range, Uplink.GUN), UPLINK_CHARGE - 5);
        for (int i = 0; i < 5; i++) {
            int shot = i;
            helper.runAtTickTime(5 + i * (UPLINK_FIRE_DELAY + 2), () -> {
                if (shot == 0) range.reset();
                check(helper, shot == 4 || hurt(beside) == 0, "beside it too early: " + hurt(beside));
                check(helper, range.fire(), "round " + shot);
            });
        }
        helper.runAtTickTime(60, () -> {
            check(helper, GunRange.near(hurt(beside), (float) (UPLINK_DAMAGE * UPLINK_FULL), 1), "beside it " + hurt(beside));
            check(helper, range.dealt() > UPLINK_DAMAGE * UPLINK_FULL, "dealt " + range.dealt());
            check(helper, Charge.get(range.player().getMainHandItem()) == 0, "the count goes on");
            beside.discard();
            range.done(helper);
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void uplinkSays(GameTestHelper helper) {
        GunTests.says(helper, Uplink.GUN, UPLINK_CHARGE);
    }
}
