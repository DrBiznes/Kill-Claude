package com.killclaude.dev.melee;

import com.killclaude.KillClaude;
import com.killclaude.combat.melee.weapons.MergeConflict;
import com.killclaude.dev.MeleeBench;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
public final class MergeConflictGameTests {
    private MergeConflictGameTests() {}

    /** The lunge cuts at once, and the X goes off later for everyone on it, not for one far off. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_merge_conflict", timeoutTicks = 80)
    public static void mergeConflictGoesOffLater(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "merge_conflict", 0);
        LivingEntity first = bench.enemy(0, 5);
        LivingEntity beside = bench.enemy(2.5, 5);
        LivingEntity far = bench.enemy(0, 14);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(7, () -> bench.release(true));
        helper.runAtTickTime(12, () -> {
            bench.lost(first, MergeConflict.DASH_CUT, "the cut of the lunge");
            bench.lost(beside, 0, "the X has not gone off yet");
        });
        helper.runAtTickTime(40, () -> {
            bench.lost(first, MergeConflict.DASH_CUT + MergeConflict.BLOW, "cut and X");
            bench.lost(beside, MergeConflict.BLOW, "the X beside them");
            bench.lost(far, 0, "far off");
            bench.done();
        });
    }

    /** Put away before it goes off, it does not. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_merge_conflict_away", timeoutTicks = 80)
    public static void mergeConflictEndsWithTheWeapon(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "merge_conflict", 1);
        LivingEntity first = bench.enemy(0, 5);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(12, bench::putAway);
        helper.runAtTickTime(40, () -> {
            bench.lost(first, MergeConflict.DASH_CUT, "only the cut");
            bench.done();
        });
    }
}
