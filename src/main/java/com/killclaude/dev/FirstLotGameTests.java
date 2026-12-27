package com.killclaude.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.arsenal.ActionServer;
import com.killclaude.combat.arsenal.ArsenalInputPayload;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.shove.ShoveModule;
import com.killclaude.combat.shove.ShoveTuning;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.spell.SpellTuning;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.items.Ensemble;
import com.killclaude.items.ItemTuning;
import com.killclaude.items.Passive;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Force Push, Attention Head, Backprop and the Ensemble (docs/m2b/items.md, docs/m1b/arsenal.md), one after the other on one floor. */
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

    /** A thrown Token hurts itself on a wall, and one in between is hit by the one that flies. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "lot1_shove", timeoutTicks = 120)
    public static void forcePushThrows(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        s.sheetNoCrit();
        s.player.getInventory().setItem(0, new ItemStack(ShoveModule.FORCE_PUSH.get()));
        s.player.getInventory().selected = 0;
        for (int x = -7; x <= 7; x++) for (int y = 1; y <= 6; y++) s.level.setBlock(AT.offset(x, y, 6), Blocks.STONE.defaultBlockState(), 3);
        LivingEntity[] tokens = new LivingEntity[2];
        LivingEntity heavy = sturdy(s.enemy(KcIds.id("spinner"), new Vec3(3, 1, 1.5)), 500);
        helper.onEachTick(s::tick);
        helper.runAtTickTime(5, () -> {
            tokens[0] = sturdy(s.enemy(KcIds.TOKEN, new Vec3(0, 1, 2.5)), 200);
            ((Mob) tokens[0]).setNoAi(false);
            ActionServer.onInput(new ArsenalInputPayload(false, true), s.player);
            ActionServer.onInput(new ArsenalInputPayload(false, false), s.player);
        });
        helper.runAtTickTime(40, () -> {
            double wall = 200 - tokens[0].getHealth(), slab = 500 - heavy.getHealth();
            s.check(Math.abs(wall - ShoveTuning.DAMAGE - ShoveTuning.CRASH_WALL) < 0.1, "wall crash: " + wall);
            s.check(Math.abs(slab - ShoveTuning.DAMAGE - ShoveTuning.HEAVY_BONUS) < 0.1, "too heavy to throw: " + slab);
            tokens[0].discard();
            heavy.discard();
            tokens[0] = sturdy(s.enemy(KcIds.TOKEN, new Vec3(0, 1, 1.5)), 200);
            tokens[1] = sturdy(s.enemy(KcIds.TOKEN, new Vec3(0, 1, 5)), 200);
            for (LivingEntity t : tokens) ((Mob) t).setNoAi(false);
            ActionServer.onInput(new ArsenalInputPayload(false, true), s.player);
            ActionServer.onInput(new ArsenalInputPayload(false, false), s.player);
        });
        helper.runAtTickTime(75, () -> {
            double first = 200 - tokens[0].getHealth(), second = 200 - tokens[1].getHealth();
            s.check(first >= ShoveTuning.DAMAGE + ShoveTuning.CRASH_ENEMY - 0.1, "the one that flew: " + first);
            s.check(second >= ShoveTuning.CRASH_ENEMY - 0.1, "the one it hit: " + second);
            for (LivingEntity t : tokens) t.discard();
            s.done();
        });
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

    /** A swing at nothing sets off the gun and the wand on the hotbar, for a quarter, at their own pace and without ammo. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "lot1_ensemble", timeoutTicks = 120)
    public static void ensemblePlays(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        s.sheetNoCrit();
        var inv = s.player.getInventory();
        inv.setItem(0, new ItemStack(ShoveModule.FORCE_PUSH.get()));
        inv.setItem(1, new ItemStack(SpellModule.SPARK_WAND.get()));
        inv.setItem(20, new ItemStack(com.killclaude.items.ItemModule.item(Passive.ENSEMBLE)));
        inv.selected = 0;
        LivingEntity target = sturdy(s.enemy(KcIds.id("spinner"), new Vec3(0, 1, 9)), 1000);
        double[] wand = {0};
        helper.onEachTick(s::tick);
        helper.runAtTickTime(10, () -> {
            s.check(Ensemble.of(s.player).size() == 1, "floating: " + Ensemble.of(s.player));
            ActionServer.onInput(new ArsenalInputPayload(false, true), s.player);
            ActionServer.onInput(new ArsenalInputPayload(false, false), s.player);
        });
        helper.runAtTickTime(35, () -> {
            wand[0] = 1000 - target.getHealth();
            s.check(Math.abs(wand[0] - SpellTuning.SPARK_DAMAGE * ItemTuning.ENSEMBLE_SHARE) < 0.1, "the wand: " + wand[0]);
            inv.setItem(1, GunBuilds.create("token_stream"));
        });
        helper.runAtTickTime(45, () -> {
            ActionServer.onInput(new ArsenalInputPayload(false, true), s.player);
            ActionServer.onInput(new ArsenalInputPayload(false, false), s.player);
        });
        helper.runAtTickTime(70, () -> {
            double gun = 1000 - target.getHealth() - wand[0];
            s.check(gun > 0 && gun < 5, "the gun: " + gun);
            s.check(GunKit.isGun(inv.getItem(1)) && ItemStack.isSameItemSameComponents(inv.getItem(1), GunBuilds.create("token_stream")), "it used its own ammo");
            target.discard();
            s.done();
        });
    }
}
