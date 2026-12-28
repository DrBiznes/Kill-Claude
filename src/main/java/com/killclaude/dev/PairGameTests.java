package com.killclaude.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.Luck;
import com.killclaude.combat.Stat;
import com.killclaude.combat.StatSheet;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.items.ItemTuning;
import com.killclaude.items.Passive;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The two bands, and the Legendaries that make a smaller item more (docs/COMBAT_AND_ITEMS.md §3c). */
@GameTestHolder(KillClaude.MODID)
public final class PairGameTests {
    private PairGameTests() {}

    private static final BlockPos AT = new BlockPos(-20, 102, -50);

    private static LivingEntity sturdy(Stage s, double x, double z) {
        LivingEntity e = s.enemy(KcIds.id("spinner"), new Vec3(x, 1, z));
        e.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        e.setHealth(1000);
        return e;
    }

    /** Nobody stays behind for the next test's lightning. */
    private static void clean(Stage s) {
        s.level.getEntitiesOfClass(LivingEntity.class, s.player.getBoundingBox().inflate(30), e -> e != s.player).forEach(LivingEntity::discard);
    }

    private static double lost(LivingEntity e) {
        return e.getMaxHealth() - e.getHealth();
    }

    /** The storm's own strikes on each enemy. Its Chain of Thought sets off more damage by chance, so the health lost says little. */
    private static final Map<LivingEntity, Integer> STRIKES = new IdentityHashMap<>();
    private static boolean counting;

    private static void countStrikes() {
        STRIKES.clear();
        if (counting) return;
        counting = true;
        Combat.api().registerTrigger(CombatApi.TriggerType.ON_HIT, ctx -> {
            if (ctx.damage() != null && ctx.damage().sourceId.equals(Passive.BROADCAST_STORM.source)) STRIKES.merge(ctx.other(), 1, Integer::sum);
        });
    }

    private static int strikes(LivingEntity enemy) {
        return STRIKES.getOrDefault(enemy, 0);
    }

    /** A small hit does nothing, a big one sets off both, and the next one finds them resting. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "pairs_bands", timeoutTicks = 200)
    public static void bandsAnswerBigHits(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        clean(s);
        helper.onEachTick(s::tick);
        LivingEntity[] e = new LivingEntity[2];
        double big = ItemTuning.BAND_HIT;
        helper.runAtTickTime(5, () -> {
            s.give(Passive.WARM_BOOT_BAND, 1);
            s.give(Passive.COLD_BOOT_BAND, 1);
            s.tick();
            s.sheetNoCrit();
            e[0] = sturdy(s, 0, 5);
            e[1] = sturdy(s, 2, 5);
            s.hit(e[0], big - 1);
        });
        helper.runAtTickTime(15, () -> {
            s.near(lost(e[0]), big - 1, "a small hit alone");
            s.hit(e[0], big);
            s.hit(e[0], big);
        });
        helper.runAtTickTime(20, () -> s.check(e[0].hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && !e[1].hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the ice is for the one that was hit"));
        helper.runAtTickTime(15 + ItemTuning.WARM_SECONDS * 20 + 20, () -> {
            s.near(lost(e[1]), big * ItemTuning.WARM_SHARE, "burned beside it");
            s.near(lost(e[0]), big * (3 + ItemTuning.WARM_SHARE + ItemTuning.COLD_SHARE) - 1, "hit three times, burned and frozen once");
            clean(s);
            s.done();
        });
    }

    /** Three bolts for one, each as strong as the one was. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "pairs_fan", timeoutTicks = 260)
    public static void fanOutSendsThree(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        clean(s);
        helper.onEachTick(s::tick);
        LivingEntity[] e = new LivingEntity[1];
        helper.runAtTickTime(5, () -> {
            s.give(Passive.WEBHOOK, 1);
            s.give(Passive.FAN_OUT, 1);
            s.tick();
            s.sheetNoCrit();
            Combat.api().stats(s.player).setModifier(KcIds.id("test_luck"), Stat.LUCK, StatSheet.Op.ADD, 1000);
            e[0] = sturdy(s, 0, 6);
            s.hit(e[0], 4);
        });
        helper.runAtTickTime(110, () -> {
            s.near(lost(e[0]), 4 + 4 * ItemTuning.WEBHOOK_SHARE * ItemTuning.FAN_BOLTS, "the hit and three bolts");
            s.player.getInventory().clearContent();
            s.give(Passive.ORPHAN_PROCESS, 1);
            s.give(Passive.FAN_OUT, 2);
            s.tick();
            e[0].setHealth(1000);
            s.hit(s.enemy(KcIds.TOKEN, new Vec3(0, 1, 5)), 500);
        });
        helper.runAtTickTime(240, () -> {
            s.near(lost(e[0]), ItemTuning.ORPHANS * ItemTuning.FAN_BOLTS * ItemTuning.ORPHAN_DAMAGE * (1 + ItemTuning.FAN_PER_COPY), "nine orphans, half as strong again");
            clean(s);
            s.done();
        });
    }

    /** It waits for somebody, strikes as many as it should, and rests. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "pairs_storm", timeoutTicks = 420)
    public static void stormComesAndGoes(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        clean(s);
        helper.onEachTick(s::tick);
        LivingEntity[] e = new LivingEntity[5];
        int[] then = new int[1];
        helper.runAtTickTime(5, () -> {
            s.give(Passive.BROADCAST_STORM, 1);
            s.give(Passive.CHAIN_OF_THOUGHT, 1);
            s.tick();
            s.sheetNoCrit();
            countStrikes();
        });
        helper.runAtTickTime(40, () -> {
            for (int i = 0; i < 5; i++) e[i] = sturdy(s, -3 + 1.5 * i, i == 4 ? 6 : 4);
        });
        helper.runAtTickTime(40 + ItemTuning.STORM_TICKS + 30, () -> {
            int beats = strikes(e[1]);
            s.check(Math.abs(beats - ItemTuning.STORM_TICKS / ItemTuning.STORM_EVERY) <= 1, "strikes: " + beats);
            for (int i = 0; i < 4; i++) s.near(strikes(e[i]), beats, "enemy " + i);
            s.near(strikes(e[4]), 0, "one more than three with a Chain of Thought, not two");
            then[0] = beats;
        });
        helper.runAtTickTime(40 + ItemTuning.STORM_TICKS + 120, () -> {
            s.near(strikes(e[1]), then[0], "it rests");
            clean(s);
            s.done();
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "pairs_blast", timeoutTicks = 100)
    public static void everyHitExplodes(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        clean(s);
        helper.onEachTick(s::tick);
        LivingEntity[] e = new LivingEntity[3];
        helper.runAtTickTime(5, () -> {
            s.give(Passive.BLAST_RADIUS, 1);
            s.tick();
            s.sheetNoCrit();
            e[0] = sturdy(s, 0, 5);
            e[1] = sturdy(s, 2, 5);
            e[2] = sturdy(s, 0, 12);
            // Twice the damage, on the hit and not a second time on the blast.
            Combat.api().stats(s.player).setModifier(KcIds.id("test_damage"), Stat.DAMAGE, StatSheet.Op.ADD, 1);
            s.hit(e[0], 5);
        });
        helper.runAtTickTime(40, () -> {
            s.near(lost(e[0]), 10 + 10 * ItemTuning.BLAST_SHARE, "the hit and one blast, which sets off no other");
            s.near(lost(e[1]), 10 * ItemTuning.BLAST_SHARE, "beside it");
            s.near(lost(e[2]), 0, "far off");
            clean(s);
            s.done();
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "pairs_stats", timeoutTicks = 60)
    public static void critsAndLuck(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        clean(s);
        s.give(Passive.CRITICAL_PATH, 1);
        s.give(Passive.CHERRY_PICK, 1);
        s.give(Passive.RETRY, 1);
        s.tick();
        s.near(s.stat(Stat.CRIT_MULTIPLIER), Stat.CRIT_MULTIPLIER.base + ItemTuning.CRITICAL_DAMAGE, "crit damage");
        s.near(Luck.of(s.player), ItemTuning.CHERRY_LUCK, "luck");
        s.near(s.gun("ammo_consume_chance"), -Luck.chance(ItemTuning.RETRY_CHANCE, ItemTuning.CHERRY_LUCK), "Retry with that luck");
        LivingEntity target = sturdy(s, 0, 5);
        DamageEvent event = DamageEvent.of(s.player, target, KcIds.id("test"), DamageEvent.Kind.MELEE, 10).hitStop(0);
        event.crit = true;
        Combat.api().damage(event);
        s.near(lost(target), 10 * (Stat.CRIT_MULTIPLIER.base + ItemTuning.CRITICAL_DAMAGE), "a crit");
        clean(s);
        s.done();
    }
}
