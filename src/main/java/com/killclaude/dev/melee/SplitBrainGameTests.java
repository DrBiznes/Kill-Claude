package com.killclaude.dev.melee;

import com.killclaude.KillClaude;
import com.killclaude.combat.melee.MeleeItem;
import com.killclaude.combat.melee.weapons.SplitBrain;
import com.killclaude.dev.MeleeBench;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
public final class SplitBrainGameTests {
    private SplitBrainGameTests() {}

    /** Holds LMB for four hits of the chain, then lets go. */
    private static void fourHits(GameTestHelper helper, MeleeBench bench) {
        helper.onEachTick(() -> {
            if (helper.getTick() > 2 && MeleeItem.swings(bench.player()) >= 4) bench.release(false);
            bench.tick();
        });
        helper.runAtTickTime(2, () -> bench.press(false));
    }

    /** The shadow makes the fourth cut again. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_split_echo", timeoutTicks = 100)
    public static void splitBrainShadowRepeats(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "split_brain", 26);
        LivingEntity target = bench.enemy(0, 2.2);
        fourHits(helper, bench);
        helper.runAtTickTime(60, () -> {
            bench.lost(target, 3 * SplitBrain.CUT + SplitBrain.LAST + SplitBrain.ECHO, "four cuts and the shadow's");
            bench.done();
        });
    }

    /** Far off and to the side, each gets their five blows and the crossing. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_split_arena", timeoutTicks = 200)
    public static void splitBrainReachesTheArena(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "split_brain", 27);
        LivingEntity far = bench.enemy(0, 16), side = bench.enemy(-6, 8);
        double each = SplitBrain.STRIKES_EACH * SplitBrain.STRIKE + SplitBrain.GIANTS;
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(7, () -> bench.release(true));
        helper.runAtTickTime(130, () -> {
            bench.lost(far, each, "the far one");
            bench.lost(side, each, "the one to the side");
            bench.done();
        });
    }

    /** Another thing in the hand, and the shadows stop. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_split_away", timeoutTicks = 200)
    public static void splitBrainShadowsGoWithTheHand(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "split_brain", 28);
        LivingEntity far = bench.enemy(0, 12);
        double[] had = {0};
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(7, () -> bench.release(true));
        helper.runAtTickTime(20, () -> {
            bench.putAway();
            had[0] = bench.lost(far);
            bench.check(had[0] > 0, "no shadow came");
        });
        helper.runAtTickTime(130, () -> {
            bench.lost(far, had[0], "after putting it away");
            bench.done();
        });
    }
}
