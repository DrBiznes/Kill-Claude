package com.killclaude.combat.gun.own.ducklauncher;

import static com.killclaude.combat.gun.own.GunTests.flying;
import static com.killclaude.combat.gun.own.GunTests.hold;
import static com.killclaude.combat.gun.own.GunTests.hurt;
import static com.killclaude.combat.gun.own.ducklauncher.DuckLauncherTuning.*;
import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.loot.WeaponVersions;
import com.killclaude.dev.GunRange;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What Rubber Duck Launcher does. That its damage stays what it was is {@code gun_balance_duck_launcher}'s to say, and that all its files are there {@code own_gun_duck_launcher}'s. */
@GameTestHolder(KillClaude.MODID)
public final class DuckLauncherGameTests {
    private DuckLauncherGameTests() {}

    /** Every gun's tests run by themselves, so no other gun's shots are about. */
    private static final String BATCH = "gun_duck_launcher";

    /** A duck bursts on whom it hits, and the one beside them gets as much. A gun found on layer 3 hits harder. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void ducksBurst(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 110, -10), 5);
        IronGolem beside = GunRange.golem(range, 2, 5);
        WeaponVersions.set(hold(range, DuckLauncher.GUN), 3);
        helper.runAtTickTime(5, () -> {
            range.reset();
            check(helper, range.fire(), "did not fire");
            check(helper, flying(range, DuckShot.class).size() == 1, "ducks: " + flying(range, DuckShot.class).size());
        });
        helper.runAtTickTime(20, () -> {
            float want = (float) (DUCK_DAMAGE * WeaponVersions.power(3));
            check(helper, GunRange.near(range.dealt(), want, 1), "dealt " + range.dealt() + ", not " + want);
            check(helper, GunRange.near(hurt(beside), want, 1), "beside it " + hurt(beside));
            beside.discard();
            range.done(helper);
        });
    }

    /** Shot at the floor it comes up again, twice, and bursts at the third touch. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void ducksBounce(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 118, -10), 5);
        range.target().discard();
        hold(range, DuckLauncher.GUN);
        int[] turns = {0};
        double[] fell = {0};
        helper.runAtTickTime(5, () -> check(helper, ArtificeBridge.fireForTest(range.player(), new Vec3(0, -1, 0.05).normalize()), "did not fire"));
        for (int i = 6; i < 100; i++) helper.runAtTickTime(i, () -> flying(range, DuckShot.class).forEach(duck -> {
            double y = duck.getDeltaMovement().y;
            if (fell[0] < 0 && y > 0) turns[0]++;
            fell[0] = y;
        }));
        // The first touch may come within the tick it was shot in.
        helper.runAtTickTime(100, () -> {
            check(helper, flying(range, DuckShot.class).isEmpty(), "it never burst");
            check(helper, turns[0] >= 1 && turns[0] <= DUCK_BOUNCES, "it came up " + turns[0] + " times");
            range.done(helper);
        });
    }
}
