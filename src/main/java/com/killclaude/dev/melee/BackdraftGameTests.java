package com.killclaude.dev.melee;

import com.killclaude.KillClaude;
import com.killclaude.combat.melee.weapons.Backdraft;
import com.killclaude.dev.MeleeBench;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
public final class BackdraftGameTests {
    private BackdraftGameTests() {}

    /** The wall goes far, hits each once, sideways too, sets them alight, and leaves those behind alone. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_backdraft", timeoutTicks = 200)
    public static void backdraftWallTravels(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "backdraft", 0);
        LivingEntity near = bench.enemy(0, 4);
        LivingEntity off = bench.enemy(3.5, 9);
        LivingEntity far = bench.enemy(-1, 15);
        LivingEntity behind = bench.enemy(0, -3);
        double whole = Backdraft.WALL_DAMAGE + Backdraft.WALL_BURN * Backdraft.WALL_BURN_SECONDS;
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(7, () -> bench.release(true));
        helper.runAtTickTime(12, () -> bench.lost(far, 0, "the wall is not there yet"));
        helper.runAtTickTime(150, () -> {
            bench.lost(near, whole, "near");
            bench.lost(off, whole, "off to the side");
            bench.lost(far, whole, "far ahead");
            bench.lost(behind, 0, "behind");
            bench.done();
        });
    }

    /** Put away, the wall is gone. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_backdraft_away", timeoutTicks = 80)
    public static void backdraftWallEndsWithTheWeapon(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "backdraft", 1);
        LivingEntity far = bench.enemy(0, 14);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(10, bench::putAway);
        helper.runAtTickTime(60, () -> {
            bench.lost(far, 0, "the wall went on");
            bench.done();
        });
    }
}
