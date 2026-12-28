package com.killclaude.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.items.ItemTuning;
import com.killclaude.items.Passive;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Attention Head and Backprop (docs/m2b/items.md, docs/m1b/arsenal.md), one after the other on one floor. */
@GameTestHolder(KillClaude.MODID)
public final class FirstLotGameTests {
    private FirstLotGameTests() {}

    private static final BlockPos AT = new BlockPos(16, 102, -10);

    private static LivingEntity sturdy(LivingEntity e, double health) {
        // 1024 is the most the attribute takes.
        e.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        e.setHealth((float) health);
        return e;
    }

    /** It shoots what you look at, harder with time, and leaves alone what you don't. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "lot1_attention", timeoutTicks = 200)
    public static void attentionHeadLooks(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        s.sheetNoCrit();
        s.give(Passive.ATTENTION_HEAD, 1);
        LivingEntity seen = sturdy(s.enemy(KcIds.id("spinner"), new Vec3(0, 1, 8)), 500), aside = sturdy(s.enemy(KcIds.id("spinner"), new Vec3(6, 1, 5)), 500);
        int[] ticks = {0, -1};
        helper.onEachTick(() -> {
            s.tick();
            ticks[0]++;
            // Counted from the first shot: fresh chunks take a moment to wake.
            if (ticks[1] < 0 && seen.getHealth() < 500) ticks[1] = ticks[0];
            if (ticks[1] < 0 || seen.isRemoved()) return;
            double all = 500 - seen.getHealth();
            if (ticks[0] == ticks[1] + 5) {
                s.check(Math.abs(all - ItemTuning.ATTENTION_DAMAGE) < 0.1, "first shot: " + all);
            }
            if (ticks[0] != ticks[1] + 75) return;
            // Six shots on the way up, two at full strength.
            s.check(all > 40 && all < 60, "eight shots: " + all);
            s.check(aside.getHealth() == 500, "shot one nobody looked at");
            seen.discard();
            aside.discard();
            s.done();
        });
    }

    /** What you take comes back with your next hit, once, to everyone near it. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "lot1_backprop", timeoutTicks = 120)
    public static void backpropGivesBack(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        s.sheetNoCrit();
        s.give(Passive.BACKPROP, 1);
        LivingEntity hit = sturdy(s.enemy(KcIds.TOKEN, new Vec3(0, 1, 4)), 500), near = sturdy(s.enemy(KcIds.TOKEN, new Vec3(2, 1, 4)), 500);
        helper.onEachTick(s::tick);
        // A new player can't be hurt for its first 60 ticks.
        helper.runAtTickTime(70, () -> {
            double took = s.hurt(3);
            s.check(took > 0, "nothing taken");
            s.hit(hit, 1);
            s.hit(hit, 1);
        });
        helper.runAtTickTime(80, () -> {
            double main = 500 - hit.getHealth(), side = 500 - near.getHealth();
            s.check(Math.abs(side - 3 * ItemTuning.BACKPROP_FACTOR) < 0.1, "the one beside it: " + side);
            s.check(Math.abs(main - 2 - 3 * ItemTuning.BACKPROP_FACTOR) < 0.1, "the one that was hit: " + main);
            hit.discard();
            near.discard();
            s.done();
        });
    }
}
