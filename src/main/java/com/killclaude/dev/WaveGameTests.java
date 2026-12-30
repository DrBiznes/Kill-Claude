package com.killclaude.dev;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerContext;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.HitTag;
import com.killclaude.combat.Stat;
import com.killclaude.combat.status.Status;
import com.killclaude.combat.status.Statuses;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.items.ItemTuning;
import com.killclaude.items.Passive;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The first wave of items 2.0 and the two statuses they put on (docs/COMBAT_AND_ITEMS.md §3f). One batch each: they share a floor. */
@GameTestHolder("killclaude")
public final class WaveGameTests {
    private WaveGameTests() {}

    private static final BlockPos AT = new BlockPos(40, 102, -50);
    private static final ResourceLocation HAND = KcIds.id("test/hand");

    private static DamageEvent hit(Stage s, LivingEntity target, double amount) {
        return DamageEvent.of(s.player, target, HAND, DamageEvent.Kind.RANGED, amount).noCrit();
    }

    /** A slow gun sets items off in full; a fast one less with every hit, and still more often in a second. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "wave_guns")
    public static void fastGunsSetOffLess(GameTestHelper helper) {
        var none = net.minecraft.world.item.ItemStack.EMPTY;
        double revolver = com.killclaude.combat.gun.GunTuning.procCoefficient(none, 10, 1, 6, 40);
        double musket = com.killclaude.combat.gun.GunTuning.procCoefficient(none, 1, 1, 1, 60);
        double sixShooter = com.killclaude.combat.gun.GunTuning.procCoefficient(none, 3, 1, 6, 20);
        double stream = com.killclaude.combat.gun.GunTuning.procCoefficient(none, 2, 1, 30, 30);
        double blunderbuss = com.killclaude.combat.gun.GunTuning.procCoefficient(none, 5, 8, 2, 30);
        if (revolver != 1 || musket != 1) helper.fail("a slow gun lost: revolver " + revolver + ", musket " + musket);
        if (!(stream < sixShooter && sixShooter < 1)) helper.fail("faster should lose more: six shooter " + sixShooter + ", stream " + stream);
        if (Math.abs(stream - 0.405) > 0.01) helper.fail("the Token Stream: " + stream);
        // Hits a second times the coefficient: the fast gun still sets off more, only no longer five times as much.
        double slow = 6 * 20.0 / 100 * revolver, fast = 30 * 20.0 / 90 * stream;
        if (!(fast > slow && fast < slow * 3)) helper.fail("procs a second: revolver " + slow + ", stream " + fast);
        if (blunderbuss < com.killclaude.combat.gun.GunTuning.PROC_LEAST) helper.fail("below the floor: " + blunderbuss);
        helper.succeed();
    }

    /** A shocked enemy passes a quarter on to one other, and with the Load Balancer to three, each harder than the last. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "wave_shock", timeoutTicks = 200)
    public static void shockPassesOn(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        helper.onEachTick(s::tick);
        LivingEntity first = s.enemy(KcIds.id("spinner"), new Vec3(0, 1, 5));
        LivingEntity[] others = {s.enemy(KcIds.id("spinner"), new Vec3(2, 1, 5)), s.enemy(KcIds.id("spinner"), new Vec3(4, 1, 5)), s.enemy(KcIds.id("spinner"), new Vec3(6, 1, 5))};
        float[] before = new float[3];
        helper.runAtTickTime(5, () -> {
            Statuses.hold(s.player, first, Status.SHOCK, 200, 1);
            for (int i = 0; i < 3; i++) before[i] = others[i].getHealth();
            Combat.api().damage(hit(s, first, 8));
        });
        helper.runAtTickTime(25, () -> {
            s.near(before[0] - others[0].getHealth(), 8 * ItemTuning.SHOCK_SHARE, "passed on to the nearest");
            s.near(before[1] - others[1].getHealth(), 0, "and to nobody else");
            s.near(Statuses.kinds(first), 1, "the shocked are counted");
            s.give(Passive.LOAD_BALANCER, 1);
        });
        helper.runAtTickTime(30, () -> {
            for (int i = 0; i < 3; i++) before[i] = others[i].getHealth();
            Combat.api().damage(hit(s, first, 8));
        });
        helper.runAtTickTime(60, () -> {
            double share = 8 * ItemTuning.SHOCK_SHARE, grow = 1 + ItemTuning.BALANCER_GROWTH;
            s.near(before[0] - others[0].getHealth(), share, "balanced, jump 1");
            s.near(before[1] - others[1].getHealth(), share * grow, "balanced, jump 2");
            s.near(before[2] - others[2].getHealth(), share * grow * grow, "balanced, jump 3");
            s.done();
        });
    }

    /** Four chills slow, the fifth freezes, and then nothing takes for a while. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "wave_frost", timeoutTicks = 300)
    public static void fiveChillsFreeze(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        helper.onEachTick(s::tick);
        Mob enemy = (Mob) s.enemy(KcIds.id("spinner"), new Vec3(0, 1, 5));
        helper.runAtTickTime(5, () -> {
            enemy.setNoAi(false);
            s.check(!Statuses.chill(s.player, enemy, 4) && !Statuses.frozen(enemy), "four don't freeze");
            s.near(Statuses.chills(enemy), 4, "four chills");
            s.check(Statuses.chill(s.player, enemy, 1) && Statuses.frozen(enemy) && enemy.isNoAi(), "the fifth does");
        });
        helper.runAtTickTime(5 + Statuses.FREEZE_TICKS + 3, () -> {
            s.check(!Statuses.frozen(enemy) && !enemy.isNoAi(), "it thaws");
            s.check(!Statuses.chill(s.player, enemy, 5) && Statuses.chills(enemy) == 0, "and can't be chilled at once");
            enemy.setNoAi(true);
            s.done();
        });
    }

    /** What makes a hit bigger: First Impression on the healthy, Payload on explosions only. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "wave_bigger", timeoutTicks = 200)
    public static void firstImpressionAndPayload(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        helper.onEachTick(s::tick);
        LivingEntity enemy = s.enemy(KcIds.id("spinner"), new Vec3(0, 1, 5));
        helper.runAtTickTime(5, () -> {
            s.give(Passive.FIRST_IMPRESSION, 1);
            s.give(Passive.PAYLOAD, 2);
        });
        helper.runAtTickTime(10, () -> {
            float full = enemy.getHealth();
            Combat.api().damage(hit(s, enemy, 2));
            s.near(full - enemy.getHealth(), 2 * (1 + ItemTuning.IMPRESSION_DAMAGE), "the first hit");
            enemy.setHealth(enemy.getMaxHealth() * 0.5f);
            float half = enemy.getHealth();
            Combat.api().damage(hit(s, enemy, 2));
            s.near(half - enemy.getHealth(), 2, "a later one");
            half = enemy.getHealth();
            Combat.api().damage(hit(s, enemy, 2).tag(HitTag.EXPLOSION));
            s.near(half - enemy.getHealth(), 2 * (1 + 2 * ItemTuning.PAYLOAD_DAMAGE), "an explosion");
            s.done();
        });
    }

    /** What gives health back: a room cleared, a crit once a second, a bleeding enemy that falls, and golden hearts for kills. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "wave_healing", timeoutTicks = 400)
    public static void healingItemsHeal(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        helper.onEachTick(s::tick);
        LivingEntity dummy = s.enemy(KcIds.id("spinner"), new Vec3(0, 1, 5));
        helper.runAtTickTime(5, () -> {
            s.give(Passive.CHECKPOINT, 1);
            s.give(Passive.UNIT_TEST, 1);
            s.give(Passive.MARK_SWEEP, 1);
            s.give(Passive.HEAP_SPACE, 1);
            s.give(Passive.HEADROOM, 5);
        });
        helper.runAtTickTime(12, () -> {
            s.player.setHealth(4);
            Combat.api().fireTrigger(new TriggerContext(TriggerType.ON_ROOM_CLEAR, s.player, null, null, 1, 0));
            s.near(s.player.getHealth(), 4 + ItemTuning.CHECKPOINT_HP, "a room cleared");
            DamageEvent crit = hit(s, dummy, 1);
            crit.canCrit = true;
            crit.crit = true;
            Combat.api().damage(crit);
            s.near(s.player.getHealth(), 4 + ItemTuning.CHECKPOINT_HP + ItemTuning.UNIT_TEST_HP, "a crit");
            DamageEvent again = hit(s, dummy, 1);
            again.canCrit = true;
            again.crit = true;
            Combat.api().damage(again);
            s.near(s.player.getHealth(), 4 + ItemTuning.CHECKPOINT_HP + ItemTuning.UNIT_TEST_HP, "not twice a second");

            float had = s.player.getHealth();
            LivingEntity bleeding = s.enemy(KcIds.id("spinner"), new Vec3(2, 1, 5));
            Statuses.bleed(s.player, bleeding, HAND, 0.1, 4, 1);
            Combat.api().damage(hit(s, bleeding, 500));
            s.near(s.player.getHealth(), had + ItemTuning.COLLECTOR_HP, "fell bleeding");
            s.near(s.player.getAbsorptionAmount(), ItemTuning.CACHE_HP, "a golden piece for the kill");
            for (int i = 0; i < 6; i++) Combat.api().damage(hit(s, s.enemy(KcIds.id("spinner"), new Vec3(3, 1, 5)), 500));
            s.near(s.player.getAbsorptionAmount(), ItemTuning.CACHE_MOST, "and never more than the limit");
        });
        helper.runAtTickTime(12 + ItemTuning.CACHE_TICKS + 5, () -> {
            s.near(s.player.getAbsorptionAmount(), 0, "they fade");
            s.done();
        });
    }

    /** Exception Handler comes on when they are low and goes when they are not. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "wave_low", timeoutTicks = 200)
    public static void lowHealthMakesStronger(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        helper.onEachTick(s::tick);
        double[] plain = new double[1];
        helper.runAtTickTime(5, () -> {
            plain[0] = Combat.api().stats(s.player).get(Stat.DAMAGE);
            s.give(Passive.EXCEPTION_HANDLER, 2);
        });
        helper.runAtTickTime(10, () -> {
            s.near(Combat.api().stats(s.player).get(Stat.DAMAGE), plain[0], "nothing while healthy");
            s.player.setHealth(s.player.getMaxHealth() * 0.25f);
        });
        helper.runAtTickTime(14, () -> {
            s.near(Combat.api().stats(s.player).get(Stat.DAMAGE), plain[0] + ItemTuning.HANDLER_BOOST + ItemTuning.HANDLER_BOOST_PER_COPY, "low");
            s.player.setHealth(s.player.getMaxHealth());
        });
        helper.runAtTickTime(18, () -> {
            s.near(Combat.api().stats(s.player).get(Stat.DAMAGE), plain[0], "healed again");
            s.done();
        });
    }

    /** The last shot, a boss's bane and a chilled enemy: three things that make a hit bigger, and one that makes theirs smaller. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "wave2_bigger", timeoutTicks = 200)
    public static void lastTokenAndThrottle(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        helper.onEachTick(s::tick);
        LivingEntity enemy = s.enemy(KcIds.id("spinner"), new Vec3(0, 1, 5));
        helper.runAtTickTime(5, () -> {
            s.give(Passive.LAST_TOKEN, 1);
            s.give(Passive.THERMAL_THROTTLE, 1);
        });
        helper.runAtTickTime(10, () -> {
            enemy.setHealth(enemy.getMaxHealth());
            float had = enemy.getHealth();
            Combat.api().damage(hit(s, enemy, 2));
            s.near(had - enemy.getHealth(), 2, "a plain shot");
            Combat.api().fireTrigger(new TriggerContext(TriggerType.ON_EMPTY, s.player, null, null, 1, 0));
            had = enemy.getHealth();
            Combat.api().damage(hit(s, enemy, 2));
            Combat.api().damage(hit(s, enemy, 2));
            s.near(had - enemy.getHealth(), 2 * 2 * (1 + ItemTuning.TOKEN_DAMAGE), "the last shot, both pellets");
        });
        helper.runAtTickTime(12, () -> {
            float had = enemy.getHealth();
            Combat.api().damage(hit(s, enemy, 2));
            s.near(had - enemy.getHealth(), 2, "and not the one after");
            Statuses.chill(s.player, enemy, 1);
            had = enemy.getHealth();
            Combat.api().damage(hit(s, enemy, 2));
            s.near(had - enemy.getHealth(), 2 * (1 + ItemTuning.THROTTLE_DAMAGE), "a chilled enemy takes more");
            // By what the hit has become: on a test server, which is peaceful, a mob's blow does a player no harm at all.
            DamageEvent blow = DamageEvent.of(enemy, s.player, HAND, DamageEvent.Kind.MELEE, 4).noCrit();
            Combat.api().damage(blow);
            s.near(blow.amount, 4 * (1 - ItemTuning.THROTTLE_SOFTER), "and hits softer");
            s.done();
        });
    }

    /** A big hit breaks a frozen enemy open, once, and the cold goes on to whoever stands near. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "wave2_shatter", timeoutTicks = 200)
    public static void deepFreezeShatters(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        helper.onEachTick(s::tick);
        LivingEntity frozen = s.enemy(KcIds.id("spinner"), new Vec3(0, 1, 5)), beside = s.enemy(KcIds.id("spinner"), new Vec3(2, 1, 5));
        helper.runAtTickTime(5, () -> s.give(Passive.DEEP_FREEZE, 1));
        helper.runAtTickTime(10, () -> {
            frozen.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
            frozen.setHealth(200);
            Statuses.chill(s.player, frozen, 5);
            float had = frozen.getHealth(), other = beside.getHealth();
            Combat.api().damage(hit(s, frozen, 30));
            double shatter = Math.min(ItemTuning.SHATTER_MOST, 200 * ItemTuning.SHATTER_SHARE);
            s.near(had - frozen.getHealth(), 30 + shatter, "the hit and the shatter");
            s.near(other - beside.getHealth(), shatter * ItemTuning.SHATTER_AROUND, "half of it beside");
            s.check(!Statuses.frozen(frozen) && Statuses.chills(beside) == 2, "the ice is gone, and the cold went on");
            had = frozen.getHealth();
            Combat.api().damage(hit(s, frozen, 30));
            s.near(had - frozen.getHealth(), 30, "nothing to shatter a second time");
            s.done();
        });
    }

    /** One hit in ten lands twice: here all of them, with luck out of it. And a storm where a shocked enemy fell. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "wave2_twice", timeoutTicks = 300)
    public static void twiceAndTheStorm(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        helper.onEachTick(s::tick);
        LivingEntity enemy = s.enemy(KcIds.id("spinner"), new Vec3(0, 1, 5)), shocked = s.enemy(KcIds.id("spinner"), new Vec3(3, 1, 5));
        float[] had = new float[1];
        helper.runAtTickTime(5, () -> {
            s.give(Passive.POWER_SURGE, 1);
            enemy.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(400);
            enemy.setHealth(400);
        });
        helper.runAtTickTime(10, () -> {
            Statuses.hold(s.player, shocked, Status.SHOCK, 200, 1);
            had[0] = enemy.getHealth();
            Combat.api().damage(hit(s, shocked, 500));
        });
        helper.runAtTickTime(10 + ItemTuning.SURGE_TICKS + 15, () -> {
            // The killing blow's own share, passed on by the shock, and then the storm's strokes.
            double strokes = ItemTuning.SURGE_DAMAGE * ItemTuning.SURGE_TICKS / ItemTuning.SURGE_EVERY;
            s.near(had[0] - enemy.getHealth(), 500 * ItemTuning.SHOCK_SHARE + strokes, "the storm struck every beat");
            s.done();
        });
    }

    /** Jump Table hits whoever stands near when they jump in the air, and Payload makes that reach further. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "wave_jump", timeoutTicks = 200)
    public static void jumpTableHitsAround(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        helper.onEachTick(s::tick);
        LivingEntity near = s.enemy(KcIds.id("spinner"), new Vec3(0, 1, 2)), far = s.enemy(KcIds.id("spinner"), new Vec3(0, 1, 4));
        float[] before = new float[2];
        helper.runAtTickTime(5, () -> s.give(Passive.JUMP_TABLE, 1));
        helper.runAtTickTime(10, () -> {
            before[0] = near.getHealth();
            before[1] = far.getHealth();
            Combat.api().fireTrigger(new TriggerContext(TriggerType.ON_JUMP, s.player, null, null, 1, 0));
            s.near(before[0] - near.getHealth(), ItemTuning.JUMP_TABLE_DAMAGE, "whoever is near");
            s.near(before[1] - far.getHealth(), 0, "nobody further off");
            s.give(Passive.PAYLOAD, 1);
        });
        helper.runAtTickTime(15, () -> {
            before[1] = far.getHealth();
            Combat.api().fireTrigger(new TriggerContext(TriggerType.ON_JUMP, s.player, null, null, 1, 0));
            s.near(before[1] - far.getHealth(), ItemTuning.JUMP_TABLE_DAMAGE * (1 + ItemTuning.PAYLOAD_DAMAGE), "with Payload it reaches");
            s.done();
        });
    }
}
