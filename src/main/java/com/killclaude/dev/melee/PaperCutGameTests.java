package com.killclaude.dev.melee;

import com.killclaude.KillClaude;
import com.killclaude.combat.melee.MeleeItem;
import com.killclaude.combat.melee.weapons.PaperCut;
import com.killclaude.combat.status.Statuses;
import com.killclaude.dev.MeleeBench;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
public final class PaperCutGameTests {
    private PaperCutGameTests() {}

    /** Holds LMB for four hits of the chain, then lets go. */
    private static void fourHits(GameTestHelper helper, MeleeBench bench) {
        helper.onEachTick(() -> {
            if (helper.getTick() > 2 && MeleeItem.swings(bench.player()) >= 4) bench.release(false);
            bench.tick();
        });
        helper.runAtTickTime(2, () -> bench.press(false));
    }

    /** The finishing cut opens one wound. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_paper_bleed", timeoutTicks = 100)
    public static void paperCutFinisherBleeds(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "paper_cut", 23);
        LivingEntity target = bench.enemy(0, 2.2);
        fourHits(helper, bench);
        helper.runAtTickTime(32, () -> {
            bench.check(Statuses.bleeds(target) == 1, "wounds: " + Statuses.bleeds(target));
            bench.done();
        });
    }

    /** The ring reaches behind, and stops with the weapon put away. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_paper_ring", timeoutTicks = 220)
    public static void paperCutRingGoesWithTheHand(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "paper_cut", 24);
        LivingEntity behind = bench.enemy(0, -3);
        double[] had = {0};
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(7, () -> bench.release(true));
        helper.runAtTickTime(40, () -> {
            bench.check(bench.lost(behind) >= 2 * PaperCut.RING_DAMAGE, "the ring did " + bench.lost(behind));
            bench.check(Statuses.bleeds(behind) > 0, "no wound from the ring");
            bench.putAway();
        });
        // The wounds run out.
        helper.runAtTickTime(130, () -> had[0] = bench.lost(behind));
        helper.runAtTickTime(180, () -> {
            bench.lost(behind, had[0], "after putting it away");
            bench.done();
        });
    }

    /** At the end the blades fly further than they circled. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_paper_apart", timeoutTicks = 220)
    public static void paperCutBladesFlyApart(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "paper_cut", 25);
        LivingEntity far = bench.enemy(0, 6);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(7, () -> bench.release(true));
        helper.runAtTickTime(110, () -> bench.lost(far, 0, "out of the ring's reach"));
        helper.runAtTickTime(140, () -> {
            bench.check(bench.lost(far) >= PaperCut.APART, "the blades did " + bench.lost(far));
            bench.done();
        });
    }
}
