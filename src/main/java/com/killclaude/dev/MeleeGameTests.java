package com.killclaude.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.arsenal.ActionServer;
import com.killclaude.combat.arsenal.ArsenalInputPayload;
import com.killclaude.combat.melee.MeleeItem;
import com.killclaude.combat.melee.MeleeModule;
import com.killclaude.combat.melee.MeleeTuning;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.items.ItemTiers;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The melee weapons with chains ({@code combat/melee}, docs/m1b/arsenal.md §4c). */
@GameTestHolder(KillClaude.MODID)
public final class MeleeGameTests {
    private MeleeGameTests() {}

    private static final BlockPos AT = new BlockPos(16, 102, -10);

    /** Two in a row are both hit, one beside them isn't. The whole chain, then the charge. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_pointer", timeoutTicks = 160)
    public static void pointerHitsALine(GameTestHelper helper) {
        Stage s = stage(helper, MeleeModule.POINTER.get());
        LivingEntity near = target(s, 0, 2.5), far = target(s, 0, 4.6), beside = target(s, 2.6, 2.5);
        helper.onEachTick(() -> {
            still(near, far, beside);
            s.tick();
        });
        double chain = 3 * MeleeTuning.THRUST_DAMAGE + MeleeTuning.LONG_THRUST_DAMAGE;
        int round = 3 * MeleeTuning.THRUST_TICKS + MeleeTuning.LONG_THRUST_TICKS;
        helper.runAtTickTime(5, () -> input(s, false, true));
        helper.runAtTickTime(5 + round - 4, () -> {
            input(s, false, false);
            lost(s, near, chain, "the first in line");
            lost(s, far, chain, "the second in line");
            lost(s, beside, 0, "the one beside");
        });
        helper.runAtTickTime(80, () -> tap(s, true));
        helper.runAtTickTime(100, () -> {
            lost(s, near, chain + MeleeTuning.SKEWER_DAMAGE, "the first after the charge");
            lost(s, beside, 0, "the one beside the charge");
            tap(s, true);
        });
        helper.runAtTickTime(115, () -> {
            lost(s, near, chain + MeleeTuning.SKEWER_DAMAGE, "a second charge too soon");
            done(s, near, far, beside);
        });
    }

    /** The cuts reach what is close in front. The dance reaches all round, is faster on its feet, and leaves nothing behind. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_swords", timeoutTicks = 200)
    public static void tabAndShiftDances(GameTestHelper helper) {
        Stage s = stage(helper, MeleeModule.TAB_AND_SHIFT.get());
        LivingEntity front = target(s, 0, 2.2), behind = target(s, 0, -2.2);
        double walk = s.player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        helper.onEachTick(() -> {
            still(front, behind);
            s.tick();
        });
        double chain = 3 * MeleeTuning.CUT_DAMAGE + MeleeTuning.CROSS_DAMAGE;
        int[] turns = {0};
        helper.runAtTickTime(5, () -> input(s, false, true));
        helper.runAtTickTime(26, () -> {
            input(s, false, false);
            lost(s, front, chain, "the one in front");
            lost(s, behind, 0, "the one behind");
        });
        helper.runAtTickTime(50, () -> input(s, true, true));
        helper.runAtTickTime(60, () -> s.check(s.player.getAttributeValue(Attributes.MOVEMENT_SPEED) > walk * 1.2, "no faster while dancing"));
        helper.runAtTickTime(50 + MeleeTuning.DANCE_TICKS + 5, () -> {
            turns[0] = (MeleeTuning.DANCE_TICKS + MeleeTuning.DANCE_EVERY - 1) / MeleeTuning.DANCE_EVERY;
            lost(s, behind, turns[0] * MeleeTuning.DANCE_DAMAGE, "the one behind after the dance");
            s.near(s.player.getAttributeValue(Attributes.MOVEMENT_SPEED), walk, "the speed after the dance");
            input(s, true, false);
            s.player.getCooldowns().removeCooldown(MeleeModule.TAB_AND_SHIFT.get());
            input(s, true, true);
        });
        // Another weapon in the middle of it.
        helper.runAtTickTime(50 + MeleeTuning.DANCE_TICKS + 12, () -> s.player.getInventory().selected = 1);
        helper.runAtTickTime(50 + MeleeTuning.DANCE_TICKS + 16, () -> {
            s.near(s.player.getAttributeValue(Attributes.MOVEMENT_SPEED), walk, "the speed with another weapon");
            done(s, front, behind);
        });
    }

    /** A blow lands after its wind-up. The third does more the longer it is held back, and the leap breaks the ground all round. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_slab", timeoutTicks = 260)
    public static void legacyCodeIsHeavy(GameTestHelper helper) {
        Stage s = stage(helper, MeleeModule.LEGACY_CODE.get());
        LivingEntity front = target(s, 0, 3), behind = target(s, 0, -3);
        helper.onEachTick(() -> {
            still(front, behind);
            s.tick();
        });
        int third = 5 + 2 * MeleeTuning.SLAB_TICKS;
        helper.runAtTickTime(5, () -> input(s, false, true));
        helper.runAtTickTime(5 + MeleeTuning.SLAB_LANDS - 3, () -> lost(s, front, 0, "before the first swing lands"));
        helper.runAtTickTime(5 + MeleeTuning.SLAB_LANDS + 3, () -> lost(s, front, MeleeTuning.SLAB_DAMAGE, "the first swing"));
        helper.runAtTickTime(third + MeleeTuning.SMASH_LANDS + MeleeTuning.SMASH_HOLD - 4, () -> lost(s, front, 2 * MeleeTuning.SLAB_DAMAGE, "while it is held back"));
        helper.runAtTickTime(third + MeleeTuning.SMASH_LANDS + MeleeTuning.SMASH_HOLD + 4, () -> {
            input(s, false, false);
            lost(s, front, 2 * MeleeTuning.SLAB_DAMAGE + MeleeTuning.SMASH_HELD_DAMAGE, "the smash");
            lost(s, behind, 0, "the one behind");
        });
        // Tapped along, the third comes down at once.
        for (int i = 0; i < 3; i++) helper.runAtTickTime(110 + i * MeleeTuning.SLAB_TICKS, () -> tap(s, false));
        double all = 4 * MeleeTuning.SLAB_DAMAGE + MeleeTuning.SMASH_HELD_DAMAGE + MeleeTuning.SMASH_DAMAGE;
        helper.runAtTickTime(110 + 2 * MeleeTuning.SLAB_TICKS + MeleeTuning.SMASH_LANDS + 4, () -> lost(s, front, all, "the smash of a tap"));
        helper.runAtTickTime(190, () -> tap(s, true));
        helper.runAtTickTime(215, () -> {
            lost(s, behind, MeleeTuning.PLUNGE_DAMAGE, "the one behind the plunge");
            lost(s, front, all + MeleeTuning.PLUNGE_DAMAGE, "the one in front of the plunge");
            done(s, front, behind);
        });
    }

    /** What a tier does a second on one enemy. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_numbers")
    public static void chainsKeepToTheirTier(GameTestHelper helper) {
        for (var item : MeleeModule.ALL) {
            MeleeItem weapon = item.get();
            double should = switch (ItemTiers.byRarity(new ItemStack(weapon).getRarity())) {
                case COMMON -> 40;
                case UNCOMMON -> 44;
                default -> 50;
            };
            double is = weapon.chain.perSecond();
            if (Math.abs(is - should) > should * 0.08) helper.fail(weapon + " does " + is + " a second, not about " + should);
        }
        helper.succeed();
    }

    private static Stage stage(GameTestHelper helper, MeleeItem weapon) {
        Stage s = new Stage(helper, AT);
        s.sheetNoCrit();
        s.cannotDie();
        s.player.getInventory().setItem(0, new ItemStack(weapon));
        s.player.getInventory().selected = 0;
        return s;
    }

    private static LivingEntity target(Stage s, double x, double z) {
        LivingEntity e = s.enemy(KcIds.id("spinner"), new Vec3(x, 1, z));
        e.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        e.setHealth(1000);
        return e;
    }

    /** Knocked back they would be out of reach of the next hit. */
    private static void still(LivingEntity... targets) {
        for (LivingEntity e : targets) if (e.isAlive()) e.setDeltaMovement(Vec3.ZERO);
    }

    private static void lost(Stage s, LivingEntity target, double damage, String who) {
        s.near(1000 - target.getHealth(), damage, who);
    }

    private static void done(Stage s, LivingEntity... targets) {
        for (LivingEntity e : targets) e.discard();
        s.done();
    }

    private static void input(Stage s, boolean secondary, boolean down) {
        ActionServer.onInput(new ArsenalInputPayload(secondary, down), s.player);
    }

    private static void tap(Stage s, boolean secondary) {
        input(s, secondary, true);
        input(s, secondary, false);
    }
}
