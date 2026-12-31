package com.killclaude.dev.melee;

import com.killclaude.KillClaude;
import com.killclaude.combat.melee.weapons.Observer;
import com.killclaude.combat.status.Status;
import com.killclaude.combat.status.Statuses;
import com.killclaude.dev.MeleeBench;
import com.killclaude.items.ItemTuning;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
public final class ObserverGameTests {
    private ObserverGameTests() {}

    /** The eye marks and strikes; a swing on one of the watched reaches the others at half. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_observer_share", timeoutTicks = 100)
    public static void observerSharesHits(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "observer", 4);
        LivingEntity hit = bench.enemy(0, 3), other = bench.enemy(0, 12);
        double marked = 1 + ItemTuning.STACK_TRACE_BONUS;
        double[] before = new double[2];
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(7, () -> bench.release(true));
        helper.runAtTickTime(30, () -> {
            bench.lost(hit, Observer.GAZE * marked, "the gaze on one, marked as it lands");
            bench.lost(other, Observer.GAZE * marked, "the gaze on the other");
            bench.check(Statuses.has(other, Status.MARK), "not marked");
            before[0] = bench.lost(hit);
            before[1] = bench.lost(other);
            bench.press(false);
        });
        helper.runAtTickTime(31, () -> bench.release(false));
        helper.runAtTickTime(40, () -> {
            bench.lost(hit, before[0] + Observer.SWEEP * marked, "the swing");
            bench.lost(other, before[1] + Observer.SWEEP * Observer.SHARE * marked, "the share of it");
            bench.done();
        });
    }

    /** Another weapon in hand shuts the eye: its marks run out and it never strikes again. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_observer_shut", timeoutTicks = 260)
    public static void observerShutsWhenPutAway(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "observer", 5);
        LivingEntity one = bench.enemy(0, 9);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(7, () -> bench.release(true));
        helper.runAtTickTime(40, bench::putAway);
        helper.runAtTickTime(75, () -> bench.check(!Statuses.has(one, Status.MARK), "still marked"));
        helper.runAtTickTime(220, () -> {
            bench.lost(one, Observer.GAZE * (1 + ItemTuning.STACK_TRACE_BONUS), "only the first gaze");
            bench.done();
        });
    }
}
