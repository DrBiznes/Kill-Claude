package com.killclaude.dev.melee;

import com.killclaude.KillClaude;
import com.killclaude.combat.melee.Stasis;
import com.killclaude.combat.melee.weapons.Lgtm;
import com.killclaude.dev.MeleeBench;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
public final class LgtmGameTests {
    private LgtmGameTests() {}

    /** The stamp falls ahead of the player: it hurts and pins what is under it, and not what is behind. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_lgtm", timeoutTicks = 100)
    public static void lgtmStampsAhead(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "lgtm", 0);
        LivingEntity under = bench.enemy(0, 2.5), behind = bench.enemy(0, -3);
        int[] ticks = {0, 0};
        helper.onEachTick(() -> {
            bench.tick();
            ticks[0]++;
            // It lands when the player does.
            if (ticks[1] == 0 && bench.lost(under) > 0) {
                ticks[1] = ticks[0];
                bench.lost(under, Lgtm.JUMP_DAMAGE, "the stamp");
                bench.lost(behind, 0, "what stands behind");
                bench.check(Stasis.held(under), "not pinned");
            }
            if (ticks[1] > 0 && ticks[0] == ticks[1] + Lgtm.PIN + 8) {
                bench.check(!Stasis.held(under), "still pinned");
                bench.done();
            }
        });
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(7, () -> bench.release(true));
    }
}
