package com.killclaude.combat.gun.own.beamsearch;

import static com.killclaude.combat.gun.own.GunTests.flying;
import static com.killclaude.combat.gun.own.GunTests.hold;
import static com.killclaude.combat.gun.own.GunTests.hurt;
import static com.killclaude.combat.gun.own.beamsearch.BeamSearchTuning.*;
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

/** What Beam Search does. That its damage stays what it was is {@code gun_balance_beam_search}'s to say, and that all its files are there {@code own_gun_beam_search}'s. */
@GameTestHolder(KillClaude.MODID)
public final class BeamSearchGameTests {
    private BeamSearchGameTests() {}

    /** Every gun's tests run by themselves, so no other gun's shots are about. */
    private static final String BATCH = "gun_beam_search";

    /** Beam Search: every round is a pulse that arrives at once, the one beside gets half, and one light stays for all of them. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 80)
    public static void beamsFork(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(96, 100, -10), 5);
        IronGolem beside = GunRange.golem(range, 2, 5);
        hold(range, BeamSearch.GUN);
        for (int i = 0; i < 3; i++) {
            int shot = i;
            helper.runAtTickTime(5 + i * 5, () -> {
                if (shot == 0) range.reset();
                check(helper, range.fire(), "pulse " + shot);
                check(helper, flying(range, BeamShot.class).size() == 1, "lights: " + flying(range, BeamShot.class).size());
            });
        }
        helper.runAtTickTime(18, () -> {
            check(helper, GunRange.near(range.dealt(), (float) (3 * BEAM_DAMAGE), 1), "dealt " + range.dealt());
            check(helper, GunRange.near(hurt(beside), (float) (3 * BEAM_DAMAGE * BEAM_FORK), 1), "the fork dealt " + hurt(beside));
        });
        helper.runAtTickTime(40, () -> {
            check(helper, flying(range, BeamShot.class).isEmpty(), "the light stayed on");
            beside.discard();
            range.done(helper);
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void beamSearchSays(GameTestHelper helper) {
        GunTests.says(helper, BeamSearch.GUN, BEAM_FORKS);
    }
}
