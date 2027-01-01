package com.killclaude.dev;

import static com.killclaude.combat.melee.ZeroLatencyTuning.*;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.arsenal.ActionServer;
import com.killclaude.combat.arsenal.ArsenalInputPayload;
import com.killclaude.combat.melee.MeleeModule;
import com.killclaude.combat.melee.Stasis;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.enemy.EnemyProjectileEntity;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Zero Latency: the glint, time that stands still, the cuts, and that nobody is left standing (docs/m1b/arsenal.md §4e). */
@GameTestHolder(KillClaude.MODID)
public final class ZeroLatencyGameTests {
    private ZeroLatencyGameTests() {}

    private static final BlockPos AT = new BlockPos(16, 102, -10);
    /** When RMB goes down, and when it is let go right at the glint, or well after it. */
    private static final int DOWN = 5, SHARP = DOWN + DRAW_READY + 3, LATE = DOWN + DRAW_READY + DRAW_SHARP + 5;

    /** Let go too soon nothing happens. After the glint nothing happens at once either: one is cut in passing, both are hurt when the sword is back in its sheath. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "zero_cuts", timeoutTicks = 160)
    public static void zeroLatencyCutsInPassing(GameTestHelper helper) {
        Stage s = stage(helper);
        LivingEntity ahead = target(s, 0, 3), behind = target(s, 0, -5), outside = target(s, 0, 14);
        double walk = s.player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        helper.onEachTick(s::tick);
        helper.runAtTickTime(DOWN, () -> input(s, true, true));
        helper.runAtTickTime(DOWN + 5, () -> {
            s.check(s.player.getAttributeValue(Attributes.MOVEMENT_SPEED) < walk * 0.7, "as fast as ever with the sword sheathed");
            input(s, true, false);
        });
        int again = DOWN + 5 + DRAW_CALLED_OFF + 8, open = again + DRAW_READY + DRAW_SHARP + 5;
        helper.runAtTickTime(again, () -> {
            s.check(!Stasis.held(ahead), "time stands still, though it was let go too soon");
            s.near(s.player.getAttributeValue(Attributes.MOVEMENT_SPEED), walk, "the speed after it");
            input(s, true, true);
        });
        helper.runAtTickTime(open, () -> input(s, true, false));
        helper.runAtTickTime(open + 3, () -> {
            s.check(Stasis.held(ahead) && Stasis.held(behind) && !Stasis.held(outside), "who stands still: " + Stasis.held(ahead) + Stasis.held(behind) + Stasis.held(outside));
            s.near(s.player.getAttributeValue(Attributes.MOVEMENT_SPEED), walk, "the speed while time stands still");
            tap(s, false);
        });
        // The real client is carried by the dash; the test's player is put where it would be.
        helper.runAtTickTime(open + 6, () -> move(s, 0, 3));
        helper.runAtTickTime(open + 8, () -> move(s, 0, 6));
        helper.runAtTickTime(open + 14, () -> {
            lost(s, ahead, 0, "cut, before the end");
            input(s, true, true);
        });
        helper.runAtTickTime(open + 14 + CLOSE_TICKS + 5, () -> {
            input(s, true, false);
            lost(s, ahead, FIELD_DAMAGE + PASS_DAMAGE, "the one it went through");
            lost(s, behind, FIELD_DAMAGE, "the one it didn't");
            lost(s, outside, 0, "the one outside");
            s.check(!Stasis.held(ahead) && !Stasis.held(behind), "somebody still stands");
            s.check(s.player.getCooldowns().isOnCooldown(MeleeModule.ZERO_LATENCY.get()), "it is ready again at once");
            done(s, ahead, behind, outside);
        });
    }

    /** Right at the glint it lasts longer, ends by itself, and one more slash reaches far beyond it. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "zero_sharp", timeoutTicks = 200)
    public static void zeroLatencySplitsTheArena(GameTestHelper helper) {
        Stage s = stage(helper);
        LivingEntity near = target(s, 0, -5), far = target(s, 0, 14);
        helper.onEachTick(s::tick);
        helper.runAtTickTime(DOWN, () -> input(s, true, true));
        helper.runAtTickTime(SHARP, () -> input(s, true, false));
        helper.runAtTickTime(SHARP + FIELD_TICKS + CLOSE_TICKS + 6, () -> {
            s.check(Stasis.held(near), "over as soon as after any other draw");
            lost(s, near, 0, "before the end");
        });
        int end = SHARP + FIELD_SHARP_TICKS + CLOSE_TICKS;
        helper.runAtTickTime(end + 6, () -> {
            lost(s, near, FIELD_DAMAGE, "the cuts go off");
            lost(s, far, 0, "far off, before the last slash");
        });
        helper.runAtTickTime(end + SPLIT_LATE + 6, () -> {
            lost(s, near, FIELD_DAMAGE + SPLIT_DAMAGE, "near, after the last slash");
            lost(s, far, SPLIT_DAMAGE, "far off, after the last slash");
            s.check(!Stasis.held(near), "it still stands");
            done(s, near, far);
        });
    }

    /** An enemy in the air and a shot hang there. With another weapon in the hand both go on, and nobody was hurt. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "zero_let_go", timeoutTicks = 120)
    public static void zeroLatencyLetsGo(GameTestHelper helper) {
        Stage s = stage(helper);
        LivingEntity falls = target(s, 3, 3);
        falls.setNoGravity(true);
        ((net.minecraft.world.entity.Mob) falls).setNoAi(false);
        ((net.minecraft.world.entity.Mob) falls).goalSelector.removeAllGoals(goal -> true);
        falls.moveTo(falls.position().add(0, 3, 0));
        EnemyProjectileEntity[] shot = new EnemyProjectileEntity[1];
        Vec3[] seen = new Vec3[2];
        double walk = s.player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        helper.onEachTick(s::tick);
        helper.runAtTickTime(DOWN, () -> input(s, true, true));
        helper.runAtTickTime(LATE, () -> input(s, true, false));
        helper.runAtTickTime(LATE + 2, () -> {
            shot[0] = DefenceGameTests.shot(s, new Vec3(-4, 5, 6));
            falls.invulnerableTime = 1000;
        });
        helper.runAtTickTime(LATE + 6, () -> {
            s.check(Stasis.held(shot[0]), "the shot isn't held");
            seen[0] = shot[0].position();
            seen[1] = falls.position();
        });
        helper.runAtTickTime(LATE + 25, () -> {
            s.near(shot[0].position().distanceTo(seen[0]), 0, "how far the shot came");
            s.near(falls.position().distanceTo(seen[1]), 0, "how far the enemy came");
            s.check(falls.invulnerableTime > 996, "its time went on: " + falls.invulnerableTime);
            s.player.getInventory().setItem(1, new ItemStack(MeleeModule.POINTER.get()));
            s.player.getInventory().selected = 1;
        });
        helper.runAtTickTime(LATE + 40, () -> {
            s.check(!Stasis.held(falls) && !Stasis.held(shot[0]), "still held with another weapon in the hand");
            s.check(falls.invulnerableTime < 995, "it stands still for good");
            s.check(shot[0].isRemoved() || shot[0].position().distanceTo(seen[0]) > 0.5, "the shot hangs there for good");
            lost(s, falls, 0, "called off");
            s.near(s.player.getAttributeValue(Attributes.MOVEMENT_SPEED), walk, "the speed after it");
            shot[0].discard();
            done(s, falls);
        });
    }

    /** Whoever loses the connection leaves nobody standing either. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "zero_gone", timeoutTicks = 100)
    public static void zeroLatencyEndsWithItsPlayer(GameTestHelper helper) {
        Stage s = stage(helper);
        LivingEntity one = target(s, 0, 4);
        helper.onEachTick(s::tick);
        helper.runAtTickTime(DOWN, () -> input(s, true, true));
        helper.runAtTickTime(LATE, () -> input(s, true, false));
        helper.runAtTickTime(LATE + 5, () -> {
            s.check(Stasis.held(one), "nobody stands still");
            NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(s.player));
            s.check(!Stasis.held(one), "held by somebody who is gone");
        });
        helper.runAtTickTime(LATE + 30, () -> {
            lost(s, one, 0, "after its player has gone");
            done(s, one);
        });
    }

    /** A boss loses every other tick and no more. The two who hold an enemy don't free it for each other, and a player is never held. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "zero_boss", timeoutTicks = 100)
    public static void stasisSlowsABossAndIsShared(GameTestHelper helper) {
        Stage s = stage(helper);
        LivingEntity boss = target(s, 3, 4), one = target(s, -3, 4);
        boss.addTag(Stasis.AS_BOSS);
        UUID a = UUID.randomUUID(), b = UUID.randomUUID();
        helper.onEachTick(() -> {
            s.tick();
            if (helper.getTick() < 5 || helper.getTick() >= 45) return;
            Stasis.hold(a, boss, 2);
            Stasis.hold(a, s.player, 2);
            if (helper.getTick() < 25) Stasis.hold(a, one, 2);
            Stasis.hold(b, one, 2);
        });
        helper.runAtTickTime(8, () -> boss.invulnerableTime = one.invulnerableTime = 1000);
        helper.runAtTickTime(25, () -> Stasis.release(a));
        helper.runAtTickTime(38, () -> {
            s.check(!Stasis.held(s.player), "a player is held");
            int ran = 1000 - boss.invulnerableTime;
            s.check(ran >= 13 && ran <= 18, "of 30 ticks the boss had " + ran);
            s.check(one.invulnerableTime >= 999, "free though the other still holds it: " + one.invulnerableTime);
        });
        helper.runAtTickTime(60, () -> {
            s.check(!Stasis.held(boss) && !Stasis.held(one), "held by nobody");
            s.check(one.invulnerableTime < 995, "it never moved again");
            done(s, boss, one);
        });
    }

    /** The blade does its part of a cut at once and the ghost the rest, and together it is what the item says. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "zero_ghost", timeoutTicks = 60)
    public static void zeroLatencyHasAGhost(GameTestHelper helper) {
        Stage s = stage(helper);
        LivingEntity one = target(s, 0, 2.5);
        helper.onEachTick(s::tick);
        helper.runAtTickTime(5, () -> tap(s, false));
        helper.runAtTickTime(8, () -> lost(s, one, KATANA_DAMAGE * (1 - GHOST_SHARE), "the blade"));
        helper.runAtTickTime(5 + GHOST_LATE + 6, () -> {
            lost(s, one, KATANA_DAMAGE, "the blade and its ghost");
            done(s, one);
        });
    }

    private static Stage stage(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        s.sheetNoCrit();
        s.cannotDie();
        s.player.getInventory().setItem(0, new ItemStack(MeleeModule.ZERO_LATENCY.get()));
        s.player.getInventory().selected = 0;
        return s;
    }

    private static LivingEntity target(Stage s, double x, double z) {
        LivingEntity e = s.enemy(KcIds.id("spinner"), new Vec3(x, 1, z));
        e.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        e.setHealth(1000);
        return e;
    }

    private static void move(Stage s, double x, double z) {
        s.player.setPos(AT.getX() + 0.5 + x, s.player.getY(), AT.getZ() + 0.5 + z);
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
