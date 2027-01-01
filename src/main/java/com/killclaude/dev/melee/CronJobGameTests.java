package com.killclaude.dev.melee;

import com.killclaude.KillClaude;
import com.killclaude.combat.melee.weapons.CronJob;
import com.killclaude.combat.status.Statuses;
import com.killclaude.dev.MeleeBench;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
public final class CronJobGameTests {
    private CronJobGameTests() {}

    private static void still(MeleeBench bench, LivingEntity enemy, Vec3 at) {
        enemy.teleportTo(at.x, at.y, at.z);
        enemy.setDeltaMovement(Vec3.ZERO);
    }

    /** The job runs on time, the last run is the hardest, every run wounds, and whoever is out of reach is left alone. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_cron", timeoutTicks = 260)
    public static void cronJobRunsOnTime(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "cron_job", 0);
        LivingEntity near = bench.enemy(3, 3), far = bench.enemy(0, 9);
        Vec3 nearAt = near.position(), farAt = far.position();
        double wound = CronJob.BLEED * CronJob.BLEED_SECONDS;
        helper.onEachTick(() -> {
            still(bench, near, nearAt);
            still(bench, far, farAt);
            bench.tick();
        });
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(7, () -> bench.release(true));
        helper.runAtTickTime(12, () -> {
            bench.check(Statuses.bleeds(near) == 1, "wounds: " + Statuses.bleeds(near));
            bench.check(bench.lost(near) >= CronJob.RUN - 0.01 && bench.lost(near) < CronJob.RUN + wound + 0.01, "the first run did " + bench.lost(near));
        });
        helper.runAtTickTime(220, () -> {
            bench.lost(near, CronJob.RUN * CronJob.RUNS + CronJob.LAST_RUN + (CronJob.RUNS + 1) * wound, "all of them, wounds too");
            bench.lost(far, 0, "the one out of reach");
            bench.done();
        });
    }

    /** Put away, the job is called off. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_cron_away", timeoutTicks = 200)
    public static void cronJobIsCalledOffWithTheWeapon(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "cron_job", 1);
        LivingEntity near = bench.enemy(0, 3);
        Vec3 at = near.position();
        helper.onEachTick(() -> {
            still(bench, near, at);
            bench.tick();
        });
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(7, () -> bench.release(true));
        helper.runAtTickTime(12, bench::putAway);
        helper.runAtTickTime(160, () -> {
            bench.lost(near, CronJob.RUN + CronJob.BLEED * CronJob.BLEED_SECONDS, "only the first run");
            bench.done();
        });
    }
}
