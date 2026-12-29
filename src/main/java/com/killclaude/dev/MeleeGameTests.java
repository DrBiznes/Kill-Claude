package com.killclaude.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.arsenal.ActionServer;
import com.killclaude.combat.arsenal.ArsenalInputPayload;
import com.killclaude.combat.melee.MeleeItem;
import com.killclaude.combat.melee.MeleeModule;
import com.killclaude.combat.melee.MeleeTuning;
import com.killclaude.combat.thrown.PickShot;
import com.killclaude.combat.thrown.ThrownModule;
import com.killclaude.combat.thrown.ThrownTuning;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.items.ItemTiers;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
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

    /** The sweep reaches wide, the hook brings a light one near, and the player to a heavy one. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_hook", timeoutTicks = 160)
    public static void gitPullPulls(GameTestHelper helper) {
        Stage s = stage(helper, MeleeModule.GIT_PULL.get());
        LivingEntity light = light(s, 0, 11);
        s.check(((com.killclaude.enemy.KcEnemy) light).isLaunchable(), "the light one can't be lifted");
        helper.onEachTick(s::tick);
        helper.runAtTickTime(5, () -> tap(s, true));
        helper.runAtTickTime(5 + MeleeTuning.HOOK_TICKS + 3, () -> {
            lost(s, light, MeleeTuning.HOOK_DAMAGE, "the hooked one");
            double gap = light.distanceTo(s.player);
            s.check(gap < 3, "it hangs " + gap + " away");
            light.discard();
        });
        LivingEntity[] side = new LivingEntity[2];
        helper.runAtTickTime(40, () -> {
            side[0] = target(s, 3, 1.2);
            side[1] = target(s, 0, -3);
        });
        helper.runAtTickTime(45, () -> input(s, false, true));
        helper.onEachTick(() -> {
            if (side[0] != null) still(side);
        });
        helper.runAtTickTime(45 + 2 * MeleeTuning.POLE_TICKS - 3, () -> {
            lost(s, side[0], 2 * MeleeTuning.POLE_DAMAGE, "the one at the side");
            lost(s, side[1], 0, "the one behind before the round");
        });
        helper.runAtTickTime(45 + 2 * MeleeTuning.POLE_TICKS + 4, () -> {
            input(s, false, false);
            lost(s, side[1], MeleeTuning.ROUND_DAMAGE, "the one behind after the round");
            done(s, side);
        });
    }

    /** Two blows after their wind-up. The swing from below sends a light one off, and a wall hurts it once more; one with room behind it is hurt once. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_ban", timeoutTicks = 200)
    public static void banHammerThrowsThemOut(GameTestHelper helper) {
        Stage s = stage(helper, MeleeModule.BAN_HAMMER.get());
        for (int x = -3; x <= 3; x++) for (int y = 1; y <= 5; y++) s.level.setBlock(AT.offset(x, y, 8), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
        LivingEntity[] one = {light(s, 0, 2.5)};
        helper.onEachTick(s::tick);
        helper.runAtTickTime(5, () -> tap(s, true));
        helper.runAtTickTime(5 + MeleeTuning.BAN_LANDS - 3, () -> lost(s, one[0], 0, "before it lands"));
        helper.runAtTickTime(5 + MeleeTuning.BAN_LANDS + MeleeTuning.BAN_FLIES + 2, () -> {
            lost(s, one[0], MeleeTuning.BAN_DAMAGE + MeleeTuning.BAN_WALL_DAMAGE, "the one that met the wall");
            one[0].discard();
            one[0] = target(s, 0, 2.8);
        });
        helper.onEachTick(() -> {
            if (one[0].getMaxHealth() == 1000 && helper.getTick() > 45) still(one);
        });
        helper.runAtTickTime(60, () -> input(s, false, true));
        helper.runAtTickTime(60 + MeleeTuning.HAMMER_TICKS + MeleeTuning.POUND_LANDS + 4, () -> {
            input(s, false, false);
            lost(s, one[0], MeleeTuning.HAMMER_DAMAGE + MeleeTuning.POUND_DAMAGE, "the two blows");
            done(s, one);
        });
    }

    /** Let go too soon nothing happens, right at the glint it does the most, and later the usual. All of it a moment late. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_sheath", timeoutTicks = 200)
    public static void zeroLatencyWaits(GameTestHelper helper) {
        Stage s = stage(helper, MeleeModule.ZERO_LATENCY.get());
        LivingEntity near = target(s, 0, 3), behind = target(s, 0, -6);
        double walk = s.player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        helper.onEachTick(() -> {
            still(near, behind);
            s.tick();
        });
        helper.runAtTickTime(5, () -> input(s, true, true));
        helper.runAtTickTime(10, () -> {
            s.check(s.player.getAttributeValue(Attributes.MOVEMENT_SPEED) < walk * 0.7, "as fast as ever with the sword sheathed");
            input(s, true, false);
        });
        helper.runAtTickTime(28, () -> {
            lost(s, behind, 0, "let go too soon");
            s.near(s.player.getAttributeValue(Attributes.MOVEMENT_SPEED), walk, "the speed after it");
            input(s, true, true);
        });
        int glint = 28 + MeleeTuning.DRAW_READY + 3;
        helper.runAtTickTime(glint, () -> input(s, true, false));
        helper.runAtTickTime(glint + 3, () -> lost(s, behind, 0, "before the cuts show"));
        helper.runAtTickTime(glint + MeleeTuning.DRAW_LATE + 4, () -> {
            lost(s, behind, MeleeTuning.DRAW_SHARP_DAMAGE, "right at the glint, behind");
            lost(s, near, MeleeTuning.DRAW_SHARP_DAMAGE, "right at the glint, in front");
            s.player.getCooldowns().removeCooldown(MeleeModule.ZERO_LATENCY.get());
            input(s, true, true);
        });
        int late = glint + MeleeTuning.DRAW_LATE + 4 + MeleeTuning.DRAW_READY + MeleeTuning.DRAW_SHARP + 6;
        helper.runAtTickTime(late, () -> input(s, true, false));
        helper.runAtTickTime(late + MeleeTuning.DRAW_LATE + 4, () -> {
            lost(s, behind, MeleeTuning.DRAW_SHARP_DAMAGE + MeleeTuning.DRAW_DAMAGE, "later");
            done(s, near, behind);
        });
    }

    /** Right at the glint the blade stays live: the next cut reaches someone far ahead with a wave, and the one it cut itself only once. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_wave", timeoutTicks = 120)
    public static void zeroLatencyStaysLive(GameTestHelper helper) {
        Stage s = stage(helper, MeleeModule.ZERO_LATENCY.get());
        LivingEntity near = target(s, 0, 3), far = target(s, 0, 12.5);
        helper.onEachTick(() -> {
            still(near, far);
            s.tick();
        });
        helper.runAtTickTime(5, () -> input(s, false, true));
        helper.runAtTickTime(8, () -> input(s, false, false));
        helper.runAtTickTime(22, () -> {
            lost(s, far, 0, "a cut before the draw, far ahead");
            lost(s, near, MeleeTuning.KATANA_DAMAGE, "a cut before the draw");
            input(s, true, true);
        });
        int glint = 22 + MeleeTuning.DRAW_READY + 3, cut = glint + MeleeTuning.DRAW_LATE + 6;
        helper.runAtTickTime(glint, () -> input(s, true, false));
        helper.runAtTickTime(cut, () -> {
            lost(s, far, 0, "the draw, out of its reach");
            input(s, false, true);
        });
        helper.runAtTickTime(cut + 3, () -> input(s, false, false));
        helper.runAtTickTime(cut + 16, () -> {
            lost(s, far, MeleeTuning.WAVE_DAMAGE, "the wave, far ahead");
            lost(s, near, 2 * MeleeTuning.KATANA_DAMAGE + MeleeTuning.DRAW_SHARP_DAMAGE, "the one the cut reached");
            done(s, near, far);
        });
    }

    /** Someone light far off is dragged to the blade and crushed there. Someone out of reach is left alone, and the walk is as fast as before. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_singularity", timeoutTicks = 120)
    public static void singularityDragsThemIn(GameTestHelper helper) {
        Stage s = stage(helper, MeleeModule.SINGULARITY.get());
        LivingEntity dragged = light(s, 2, 9), away = target(s, 0, -17);
        double walk = s.player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        helper.onEachTick(s::tick);
        helper.runAtTickTime(5, () -> tap(s, true));
        helper.runAtTickTime(12, () -> {
            s.check(s.player.getAttributeValue(Attributes.MOVEMENT_SPEED) < walk * 0.6, "as fast as ever with the blade up");
            lost(s, dragged, 0, "before the blade is down");
        });
        helper.runAtTickTime(5 + MeleeTuning.COLLAPSE_TICKS - 2, () -> s.check(dragged.distanceTo(s.player) < 4, "the light one is still " + dragged.distanceTo(s.player) + " blocks off"));
        helper.runAtTickTime(5 + MeleeTuning.COLLAPSE_TICKS + 4, () -> {
            lost(s, dragged, MeleeTuning.COLLAPSE_DAMAGE, "the one it dragged in");
            lost(s, away, 0, "the one out of reach");
            s.near(s.player.getAttributeValue(Attributes.MOVEMENT_SPEED), walk, "the speed after it");
            s.check(s.player.getCooldowns().isOnCooldown(MeleeModule.SINGULARITY.get()), "it is ready again at once");
            done(s, dragged, away);
        });
    }

    /** It lands where one looks. Whoever stands there gets the blow and a crack, whoever stands where a crack runs gets that, and nobody behind gets anything. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_fork", timeoutTicks = 120)
    public static void hardForkSplitsTheGround(GameTestHelper helper) {
        Stage s = stage(helper, MeleeModule.HARD_FORK.get());
        // Eyes 1.62 up, looking 20 degrees down: the floor 4.45 blocks ahead.
        s.player.setXRot(20);
        double at = 1.62 / Math.tan(Math.toRadians(20)), side = Math.sin(Math.toRadians(MeleeTuning.CRACK_ANGLE)), along = Math.cos(Math.toRadians(MeleeTuning.CRACK_ANGLE));
        LivingEntity under = target(s, 0, at), left = target(s, 8 * side, at + 8 * along), right = target(s, -8 * side, at + 8 * along), behind = target(s, 0, -4);
        helper.onEachTick(() -> {
            still(under, left, right, behind);
            s.tick();
        });
        helper.runAtTickTime(5, () -> tap(s, true));
        helper.runAtTickTime(20, () -> lost(s, under, 0, "while it is still in the sky"));
        helper.runAtTickTime(50, () -> {
            lost(s, under, MeleeTuning.FORK_DAMAGE + MeleeTuning.CRACK_DAMAGE, "the one it landed on");
            lost(s, left, MeleeTuning.CRACK_DAMAGE, "on one crack");
            lost(s, right, MeleeTuning.CRACK_DAMAGE, "on the other crack");
            lost(s, behind, 0, "the one behind");
            done(s, under, left, right, behind);
        });
    }

    /** The six of 2026-12-29, each one's RMB once: who it reaches, for how much, and who it leaves alone. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_backslash", timeoutTicks = 60)
    public static void backslashCutsWide(GameTestHelper helper) {
        Stage s = stage(helper, MeleeModule.BACKSLASH.get());
        LivingEntity front = target(s, 0, 2.5), side = target(s, 2.6, 0.6), behind = target(s, 0, -2.5);
        helper.onEachTick(s::tick);
        helper.runAtTickTime(5, () -> tap(s, true));
        helper.runAtTickTime(10, () -> {
            lost(s, front, MeleeTuning.BACK_DAMAGE, "the one in front");
            lost(s, side, MeleeTuning.BACK_DAMAGE, "the one at the side");
            lost(s, behind, 0, "the one behind");
            done(s, front, side, behind);
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_brute", timeoutTicks = 100)
    public static void bruteForceWindsUp(GameTestHelper helper) {
        Stage s = stage(helper, MeleeModule.BRUTE_FORCE.get());
        LivingEntity front = target(s, 0, 2.5);
        double walk = s.player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        helper.onEachTick(() -> {
            still(front);
            s.tick();
        });
        helper.runAtTickTime(5, () -> tap(s, true));
        helper.runAtTickTime(10, () -> {
            s.check(1000 - front.getHealth() < MeleeTuning.BRUTE_LEAST + 5, "a tap did " + (1000 - front.getHealth()));
            front.setHealth(1000);
            s.player.getCooldowns().removeCooldown(MeleeModule.BRUTE_FORCE.get());
            input(s, true, true);
        });
        helper.runAtTickTime(10 + MeleeTuning.BRUTE_FULL + 3, () -> input(s, true, false));
        helper.runAtTickTime(10 + MeleeTuning.BRUTE_FULL + 7, () -> {
            lost(s, front, MeleeTuning.BRUTE_MOST, "wound all the way up");
            s.near(s.player.getAttributeValue(Attributes.MOVEMENT_SPEED), walk, "the speed after it");
            done(s, front);
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_cron", timeoutTicks = 200)
    public static void cronJobRunsOnTime(GameTestHelper helper) {
        Stage s = stage(helper, MeleeModule.CRON_JOB.get());
        LivingEntity near = target(s, 3, 3), far = target(s, 0, 8);
        helper.onEachTick(() -> {
            still(near, far);
            s.tick();
        });
        helper.runAtTickTime(5, () -> tap(s, true));
        helper.runAtTickTime(10, () -> lost(s, near, MeleeTuning.CRON_DAMAGE, "the first sweep"));
        helper.runAtTickTime(5 + MeleeTuning.CRON_EVERY + 5, () -> lost(s, near, 2 * MeleeTuning.CRON_DAMAGE, "the second, on time"));
        helper.runAtTickTime(5 + MeleeTuning.CRON_EVERY * MeleeTuning.CRON_RUNS + 20, () -> {
            lost(s, near, (1 + MeleeTuning.CRON_RUNS) * MeleeTuning.CRON_DAMAGE, "all of them");
            lost(s, far, 0, "the one out of reach");
            done(s, near, far);
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_ping", timeoutTicks = 80)
    public static void pingReachesFar(GameTestHelper helper) {
        Stage s = stage(helper, MeleeModule.PING.get());
        LivingEntity far = target(s, 0, 10), beside = target(s, 4, 10);
        helper.onEachTick(() -> {
            still(far, beside);
            s.tick();
        });
        helper.runAtTickTime(5, () -> tap(s, true));
        helper.runAtTickTime(5 + MeleeTuning.PING_TICKS + 5, () -> {
            lost(s, far, MeleeTuning.PING_DAMAGE, "the one it went to");
            lost(s, beside, 0, "the one beside");
            done(s, far, beside);
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_quit", timeoutTicks = 80)
    public static void forceQuitEndsTheWeak(GameTestHelper helper) {
        Stage s = stage(helper, MeleeModule.FORCE_QUIT.get());
        LivingEntity well = target(s, -0.8, 3), weak = target(s, 0.8, 3);
        weak.setHealth(300);
        helper.onEachTick(() -> {
            still(well, weak);
            s.tick();
        });
        helper.runAtTickTime(5, () -> tap(s, true));
        helper.runAtTickTime(5 + MeleeTuning.QUIT_LANDS + 4, () -> {
            lost(s, well, MeleeTuning.QUIT_DAMAGE, "the one in good health");
            lost(s, weak, 700 + MeleeTuning.QUIT_DAMAGE * MeleeTuning.QUIT_TIMES, "the one at less than a third");
            done(s, well, weak);
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_lash", timeoutTicks = 80)
    public static void daisyChainJumpsOn(GameTestHelper helper) {
        Stage s = stage(helper, MeleeModule.DAISY_CHAIN.get());
        LivingEntity first = target(s, 0, 8), second = target(s, 3, 10), third = target(s, 6, 11), away = target(s, -10, 0);
        helper.onEachTick(() -> {
            still(first, second, third, away);
            s.tick();
        });
        helper.runAtTickTime(5, () -> tap(s, true));
        helper.runAtTickTime(25, () -> {
            lost(s, first, MeleeTuning.LASH_DAMAGE, "the one it was aimed at");
            lost(s, second, MeleeTuning.LASH_DAMAGE, "the next");
            lost(s, third, MeleeTuning.LASH_DAMAGE, "the one after");
            lost(s, away, 0, "the one too far for a link");
            done(s, first, second, third, away);
        });
    }

    /** What a tier does a second on one enemy. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_numbers")
    public static void chainsKeepToTheirTier(GameTestHelper helper) {
        for (var item : MeleeModule.ALL) {
            MeleeItem weapon = item.get();
            double should = com.killclaude.combat.loot.TierPower.melee(ItemTiers.byRarity(new ItemStack(weapon).getRarity()));
            double is = weapon.chain.perSecond();
            if (!com.killclaude.combat.loot.TierPower.fits(is, should)) helper.fail(weapon + " does " + is + " a second, not about " + should);
        }
        helper.succeed();
    }

    /** Picks stay in whom they hit, and tear through whoever stands in the way back. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "thrown_picks", timeoutTicks = 120)
    public static void cherryPicksComeBack(GameTestHelper helper) {
        Stage s = stage(helper, ThrownModule.CHERRY_PICKS.get());
        LivingEntity far = target(s, 0, 7), beside = target(s, 3, 7);
        LivingEntity[] near = {null};
        helper.onEachTick(() -> {
            still(far, beside);
            if (near[0] != null) still(near[0]);
            s.tick();
        });
        helper.runAtTickTime(5, () -> input(s, false, true));
        helper.runAtTickTime(5 + 3 * ThrownTuning.PICK_COOLDOWN - 2, () -> input(s, false, false));
        helper.runAtTickTime(40, () -> {
            lost(s, far, 3 * ThrownTuning.PICK_DAMAGE, "the one that was hit");
            near[0] = target(s, 0, 3);
        });
        helper.runAtTickTime(45, () -> tap(s, true));
        helper.runAtTickTime(65, () -> {
            lost(s, far, 3 * (ThrownTuning.PICK_DAMAGE + ThrownTuning.PICK_BACK_DAMAGE), "the one they were stuck in");
            lost(s, near[0], 3 * ThrownTuning.PICK_BACK_DAMAGE, "the one on the way back");
            lost(s, beside, 0, "the one beside");
            s.check(s.level.getEntitiesOfClass(PickShot.class, s.player.getBoundingBox().inflate(40)).isEmpty(), "picks are left over");
            done(s, far, beside, near[0]);
        });
    }

    /** A quick throw stops at the first, one that was aimed goes through both, and the leap goes back and throws again. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "thrown_javelin", timeoutTicks = 160)
    public static void throwExceptionThrows(GameTestHelper helper) {
        Stage s = stage(helper, ThrownModule.THROW_EXCEPTION.get());
        LivingEntity first = target(s, 0, 4), second = target(s, 0, 7);
        helper.onEachTick(() -> {
            still(first, second);
            s.tick();
        });
        helper.runAtTickTime(5, () -> tap(s, false));
        helper.runAtTickTime(18, () -> {
            lost(s, first, ThrownTuning.JAVELIN_DAMAGE, "the first after a quick throw");
            lost(s, second, 0, "the second after a quick throw");
        });
        helper.runAtTickTime(30, () -> input(s, false, true));
        helper.runAtTickTime(30 + ThrownTuning.JAVELIN_AIM + 4, () -> input(s, false, false));
        helper.runAtTickTime(75, () -> {
            lost(s, first, ThrownTuning.JAVELIN_DAMAGE + ThrownTuning.JAVELIN_FULL_DAMAGE, "the first after a long one");
            lost(s, second, ThrownTuning.JAVELIN_FULL_DAMAGE, "the second after a long one");
            tap(s, true);
        });
        helper.runAtTickTime(100, () -> {
            double after = 1000 - first.getHealth();
            s.check(after > ThrownTuning.JAVELIN_DAMAGE + ThrownTuning.JAVELIN_FULL_DAMAGE, "nothing from the leap: " + after);
            done(s, first, second);
        });
    }

    /** The light ones end up in the middle, and it bursts among them. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "thrown_zip", timeoutTicks = 120)
    public static void zipBombPacks(GameTestHelper helper) {
        Stage s = stage(helper, ThrownModule.ZIP_BOMB.get());
        LivingEntity left = light(s, 4.5, 5), right = light(s, -4.5, 5);
        double[] closest = {99};
        helper.onEachTick(() -> {
            closest[0] = Math.min(closest[0], left.distanceTo(right));
            s.tick();
        });
        helper.runAtTickTime(5, () -> {
            s.player.setXRot(18);
            tap(s, false);
        });
        helper.runAtTickTime(70, () -> {
            s.check(closest[0] < 3, "they only got as near as " + closest[0]);
            lost(s, left, ThrownTuning.ZIP_DAMAGE, "the left one");
            lost(s, right, ThrownTuning.ZIP_DAMAGE, "the right one");
            done(s, left, right);
        });
    }

    private static Stage stage(GameTestHelper helper, Item weapon) {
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

    private static LivingEntity light(Stage s, double x, double z) {
        LivingEntity e = s.enemy(KcIds.id("token"), new Vec3(x, 1, z));
        e.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        e.setHealth(1000);
        // One without AI doesn't move at all, whatever pushes it.
        ((net.minecraft.world.entity.Mob) e).setNoAi(false);
        ((net.minecraft.world.entity.Mob) e).goalSelector.removeAllGoals(goal -> true);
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
