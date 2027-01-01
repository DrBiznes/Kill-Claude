package com.killclaude.dev.melee;

import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.Stat;
import com.killclaude.combat.melee.MeleeItem;
import com.killclaude.combat.melee.weapons.FiveNines;
import com.killclaude.combat.status.Status;
import com.killclaude.combat.status.Statuses;
import com.killclaude.dev.MeleeBench;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
public final class FiveNinesGameTests {
    private FiveNinesGameTests() {}

    private static double stat(MeleeBench bench, Stat stat) {
        return Combat.api().stats(bench.player()).get(stat);
    }

    /** The turning cut, the third, brings the bolt and leaves them shocked; the cuts before it don't. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_nines_turn", timeoutTicks = 100)
    public static void fiveNinesTurnShocks(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "five_nines", 43);
        LivingEntity target = bench.enemy(0, 2.5);
        helper.onEachTick(() -> {
            int swings = MeleeItem.swings(bench.player());
            if (helper.getTick() > 2 && swings >= 3) bench.release(false);
            if (swings == 2) bench.check(!Statuses.has(target, Status.SHOCK), "shocked by a plain cut");
            bench.tick();
        });
        helper.runAtTickTime(2, () -> bench.press(false));
        helper.runAtTickTime(50, () -> {
            bench.check(Statuses.has(target, Status.SHOCK), "not shocked");
            bench.lost(target, 2 * FiveNines.CUT + FiveNines.TURN + FiveNines.BOLT, "three blows and the bolt");
            bench.done();
        });
    }

    /** The banner strikes inside its field only, bolsters whoever stands by it, and takes all of that with it when the weapon is put away. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_nines_banner", timeoutTicks = 200)
    public static void fiveNinesBannerStrikesAndBolsters(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "five_nines", 44);
        LivingEntity in = bench.enemy(-3, 6), out = bench.enemy(6, 16);
        double[] had = {0};
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(7, () -> bench.release(true));
        helper.runAtTickTime(50, () -> {
            bench.check(bench.lost(in) >= FiveNines.PLANT + 3 * FiveNines.STRIKE, "the field did " + bench.lost(in));
            bench.check(Statuses.has(in, Status.SHOCK), "not shocked");
            bench.lost(out, 0, "out of the field");
            bench.check(stat(bench, Stat.DAMAGE_REDUCTION) >= FiveNines.STOPPED - 1e-6, "not bolstered");
            bench.check(stat(bench, Stat.ATTACK_SPEED) >= 1 + FiveNines.FASTER - 1e-6, "no quicker");
            bench.putAway();
        });
        helper.runAtTickTime(55, () -> {
            had[0] = bench.lost(in);
            bench.check(Math.abs(stat(bench, Stat.DAMAGE_REDUCTION)) < 1e-6, "the shield stayed");
            bench.check(Math.abs(stat(bench, Stat.ATTACK_SPEED) - 1) < 1e-6, "the haste stayed");
        });
        helper.runAtTickTime(110, () -> {
            bench.lost(in, had[0], "after putting it away");
            bench.done();
        });
    }
}
