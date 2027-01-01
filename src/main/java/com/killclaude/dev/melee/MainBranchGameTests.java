package com.killclaude.dev.melee;

import com.killclaude.KillClaude;
import com.killclaude.combat.melee.weapons.MainBranch;
import com.killclaude.dev.MeleeBench;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
public final class MainBranchGameTests {
    private MainBranchGameTests() {}

    /** The tree reaches all round the arena: three waves of roots and the falling crown, and nothing past its radius. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_main_branch", timeoutTicks = 200)
    public static void mainBranchTreeReachesTheArena(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "main_branch", 0);
        LivingEntity ahead = bench.enemy(0, 18), behind = bench.enemy(0, -15), beyond = bench.enemy(0, MainBranch.RADIUS + 4);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(3, () -> bench.press(true));
        helper.runAtTickTime(5, () -> bench.release(true));
        double all = MainBranch.WAVES * MainBranch.ROOTS + MainBranch.FALL;
        helper.runAtTickTime(MainBranch.DURATION + 20, () -> {
            bench.lost(ahead, all, "the tree ahead");
            bench.lost(behind, all, "the tree behind");
            bench.lost(beyond, 0, "past the radius");
            bench.done();
        });
    }

    /** A sweep's roots break out under whoever stands close to the one struck, out of the staff's own reach. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_main_branch", timeoutTicks = 80)
    public static void mainBranchRootsSpread(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "main_branch", 1);
        LivingEntity struck = bench.enemy(0, 3.9), by = bench.enemy(0, 5.7);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(false));
        helper.runAtTickTime(6, () -> bench.release(false));
        helper.runAtTickTime(30, () -> {
            bench.lost(struck, MainBranch.SWEEP, "the one struck");
            bench.lost(by, MainBranch.SWEEP * (1 - MainBranch.BLADE), "the one beside");
            bench.done();
        });
    }
}
