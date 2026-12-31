package com.killclaude.dev.melee;

import com.killclaude.KillClaude;
import com.killclaude.combat.melee.weapons.DaisyChain;
import com.killclaude.combat.status.Status;
import com.killclaude.combat.status.Statuses;
import com.killclaude.dev.MeleeBench;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
public final class DaisyChainGameTests {
    private DaisyChainGameTests() {}

    /** The chain runs from one to the next, shocks them, and yanks them together. Whoever is too far for a link is left alone. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_lash", timeoutTicks = 120)
    public static void daisyChainStringsAndYanks(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "daisy_chain", 0);
        LivingEntity first = bench.enemy(0, 8), second = bench.enemy(3, 10), third = bench.enemy(6, 11), away = bench.enemy(-10, 0);
        Vec3 heap = first.position().add(second.position()).add(third.position()).scale(1.0 / 3);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(7, () -> bench.release(true));
        helper.runAtTickTime(20, () -> {
            // At least: shock passes a part of each blow on by itself.
            for (LivingEntity one : new LivingEntity[] {first, second, third}) bench.check(bench.lost(one) >= DaisyChain.LINK - 0.01, "not on the chain: " + bench.lost(one));
            bench.check(Statuses.has(third, Status.SHOCK), "not shocked");
        });
        helper.runAtTickTime(80, () -> {
            double both = DaisyChain.LINK + DaisyChain.YANK;
            for (LivingEntity one : new LivingEntity[] {first, second, third}) bench.check(bench.lost(one) >= both - 0.01, "not yanked: " + bench.lost(one));
            bench.lost(away, 0, "the one too far for a link");
            // Bench enemies have no AI and so never move: what the chain gave them to move by says where it drags them.
            for (LivingEntity one : new LivingEntity[] {first, third}) bench.check(one.getDeltaMovement().dot(heap.subtract(one.position())) > 0, "not drawn together: " + one.getDeltaMovement());
            bench.done();
        });
    }

    /** Thrown between two, the chain still finds them. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_lash_between", timeoutTicks = 100)
    public static void daisyChainThrownBetweenTwoFindsBoth(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "daisy_chain", 2);
        LivingEntity left = bench.enemy(2.2, 5), right = bench.enemy(-2.2, 5);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(7, () -> bench.release(true));
        helper.runAtTickTime(25, () -> {
            for (LivingEntity one : new LivingEntity[] {left, right}) bench.check(bench.lost(one) >= DaisyChain.LINK - 0.01, "not on the chain: " + bench.lost(one));
            bench.done();
        });
    }

    /** While they are strung, a cut on one reaches the rest; put away, the chain lets go and yanks nobody. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_lash_share", timeoutTicks = 120)
    public static void daisyChainSharesAndLetsGo(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "daisy_chain", 1);
        LivingEntity near = bench.enemy(0, 3), beside = bench.enemy(4, 5);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(7, () -> bench.release(true));
        helper.runAtTickTime(15, () -> bench.press(false));
        helper.runAtTickTime(16, () -> bench.release(false));
        double[] then = {0};
        helper.runAtTickTime(24, () -> {
            then[0] = bench.lost(beside);
            bench.check(then[0] >= DaisyChain.LINK + DaisyChain.CUT * DaisyChain.SHARE - 0.01, "no share: " + then[0]);
            bench.putAway();
        });
        helper.runAtTickTime(90, () -> {
            bench.lost(beside, then[0], "nothing after it was put away");
            bench.done();
        });
    }
}
