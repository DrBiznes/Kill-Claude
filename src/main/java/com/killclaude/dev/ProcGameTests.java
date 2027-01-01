package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.Luck;
import com.killclaude.combat.Stat;
import com.killclaude.combat.StatSheet;
import com.killclaude.combat.status.Status;
import com.killclaude.combat.status.Statuses;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.director.LootOdds;
import com.killclaude.items.ItemTuning;
import com.killclaude.items.Passive;
import com.killclaude.items.ProcFeed;
import com.killclaude.items.Tier;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Luck, bleeding and the items that set things off ({@code items/Procs}). */
@GameTestHolder(KillClaude.MODID)
public final class ProcGameTests {
    private ProcGameTests() {}

    private static final BlockPos AT = new BlockPos(16, 102, -50);

    /** So lucky that every chance happens. */
    private static void sure(Stage s) {
        Combat.api().stats(s.player).setModifier(KcIds.id("test_luck"), Stat.LUCK, StatSheet.Op.ADD, 1000);
    }

    private static double lost(LivingEntity e) {
        return e.getMaxHealth() - e.getHealth();
    }

    private static void crit(Stage s, LivingEntity target, double amount) {
        DamageEvent event = DamageEvent.of(s.player, target, KcIds.id("test"), DamageEvent.Kind.MELEE, amount).hitStop(0);
        event.crit = true;
        Combat.api().damage(event);
    }

    /** What a point is worth, that a seeded roll never gets worse with luck, and that the seed gives it. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "procs_luck", timeoutTicks = 100)
    public static void luckHelps(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        s.near(Luck.chance(0.1, 0), 0.1, "no luck");
        s.near(Luck.chance(0.1, 2), 0.19, "two points are a second try");
        s.check(Luck.chance(0, 50) == 0 && Luck.chance(1, -1) == 1, "never and always stay so");
        int[] held = {9, 9, 9, 9};
        int better = 0, rolls = 4000;
        for (int seed = 0; seed < rolls; seed++) {
            Tier plain = LootOdds.CARRIED.roll(1, held, 0, RandomSource.create(seed * 7919L)), lucky = LootOdds.CARRIED.roll(1, held, 2, RandomSource.create(seed * 7919L));
            s.check(lucky.compareTo(plain) >= 0, "seed " + seed + " got worse with luck: " + plain + " to " + lucky);
            if (lucky != Tier.COMMON) better++;
        }
        // One in five without luck, 36% with two tries.
        s.check(Math.abs(better / (double) rolls - 0.36) < 0.03, "better than Common with luck: " + better + " of " + rolls);
        s.near(Luck.of(s.player), 0, "luck to begin with");
        s.give(Passive.LUCKY_SEED, 1);
        s.give(Passive.RETRY, 1);
        s.tick();
        s.near(Luck.of(s.player), 1, "one seed");
        s.near(Luck.party(List.of(s.player)), 1, "a party of one");
        s.near(s.gun("ammo_consume_chance"), -Luck.chance(ItemTuning.RETRY_CHANCE, 1), "Retry with luck");
        s.player.getInventory().clearContent();
        s.tick();
        s.near(Luck.of(s.player), 0, "luck without the seed");
        // The three that pull a sort of weapon (docs/TIERS.md §3): alone, with the starting set, and at the weapon shrine, where the set doesn't count.
        var loot = com.killclaude.combat.loot.WeaponLoot.Kind.values();
        int melee = com.killclaude.combat.loot.WeaponLoot.Kind.MELEE_THROWN.ordinal(), wand = com.killclaude.combat.loot.WeaponLoot.Kind.MAGIC.ordinal();
        s.near(com.killclaude.combat.loot.WeaponLoot.pulls(s.player, true)[melee], 0.75, "the Blade's own pull");
        s.give(Passive.CLOSE_READING, 2);
        s.give(Passive.SPELL_CHECK, 1);
        s.tick();
        double two = 0.25 * Passive.CLOSE_READING.strength(2);
        s.near(com.killclaude.combat.loot.WeaponLoot.pulls(s.player, true)[melee], two + (1 - two - 0.25) * 0.75, "the Blade with two Close Readings");
        s.near(com.killclaude.combat.loot.WeaponLoot.pulls(s.player, false)[melee], two, "two Close Readings at the shrine");
        s.near(com.killclaude.combat.loot.WeaponLoot.pulls(s.player, true)[wand], 0.25, "a Spell Check");
        int[] found = new int[loot.length], gambled = new int[loot.length];
        RandomSource dice = RandomSource.create(5);
        net.minecraft.world.item.ItemStack gun = com.killclaude.combat.gun.GunBuilds.create(com.killclaude.combat.gun.GunBuilds.all().stream().filter(b -> b.tier() == Tier.UNCOMMON).findFirst().orElseThrow());
        for (int i = 0; i < 4000; i++) {
            found[com.killclaude.combat.loot.WeaponLoot.pick(s.player, 2, dice, com.killclaude.combat.loot.WeaponLoot.WEAPONS).kind().ordinal()]++;
            gambled[com.killclaude.combat.loot.WeaponLoot.reroll(s.player, gun, 1, dice).kind().ordinal()]++;
        }
        com.killclaude.KillClaude.LOGGER.info("[chests] the Blade, two Close Readings and a Spell Check: of 4000 weapons {} by sort, at the shrine {}", java.util.Arrays.toString(found), java.util.Arrays.toString(gambled));
        s.check(found[melee] > 4000 * 0.62 && found[wand] > 4000 * 0.15 && gambled[melee] > 4000 * 0.4 && gambled[wand] > 4000 * 0.25, "the pulls don't show: " + java.util.Arrays.toString(found) + " and " + java.util.Arrays.toString(gambled));
        s.player.getInventory().clearContent();
        s.tick();
        s.done();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "procs_bleed", timeoutTicks = 200)
    public static void bleedsAddUp(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        helper.onEachTick(s::tick);
        LivingEntity[] e = new LivingEntity[1];
        helper.runAtTickTime(5, () -> {
            s.give(Passive.MEMORY_LEAK, 1);
            s.tick();
            s.sheetNoCrit();
            sure(s);
            e[0] = s.enemy(KcIds.id("spinner"), new Vec3(0, 1, 4));
            s.hit(e[0], 1);
            s.hit(e[0], 1);
            s.near(Statuses.bleeds(e[0]), 2, "two hits, two bleeds");
            s.near(lost(e[0]), 2, "nothing yet but the hits");
        });
        helper.runAtTickTime(5 + ItemTuning.BLEED_SECONDS * 20 + 15, () -> {
            s.near(lost(e[0]), 2 + 2 * ItemTuning.BLEED_PER_SECOND * ItemTuning.BLEED_SECONDS, "both bled out");
            s.near(Statuses.bleeds(e[0]), 0, "no bleed left");
            s.done();
        });
    }

    /** Crits: the chance, faster and faster and back again, and bleeding that is passed on. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "procs_crit", timeoutTicks = 200)
    public static void critsPay(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        helper.onEachTick(s::tick);
        LivingEntity[] e = new LivingEntity[3];
        helper.runAtTickTime(5, () -> {
            s.give(Passive.HIGH_CONFIDENCE, 1);
            s.give(Passive.POSITIVE_FEEDBACK, 1);
            s.give(Passive.SEGFAULT, 1);
            s.tick();
            s.near(s.stat(Stat.CRIT_CHANCE), Stat.CRIT_CHANCE.base + ItemTuning.CONFIDENCE_CRIT, "crit chance");
            e[0] = s.enemy(KcIds.id("spinner"), new Vec3(0, 1, 4));
            e[1] = s.enemy(KcIds.id("spinner"), new Vec3(2, 1, 4));
            e[2] = s.enemy(KcIds.id("spinner"), new Vec3(0, 1, 14));
            for (int i = 1; i <= 5; i++) {
                crit(s, e[0], 1);
                s.near(s.stat(Stat.ATTACK_SPEED), 1 + Math.min(i, ItemTuning.FEEDBACK_MOST) * ItemTuning.FEEDBACK_SPEED, "attack speed after crit " + i);
            }
            s.near(Statuses.bleeds(e[0]), 5, "every crit a bleed");
            s.near(Statuses.bleeds(e[1]), 0, "nobody else");
            s.sheetNoCrit();
            s.hit(e[0], 500);
            s.near(Statuses.bleeds(e[1]), 5, "passed on");
            s.near(Statuses.bleeds(e[2]), 0, "but not that far");
        });
        helper.runAtTickTime(5 + ItemTuning.FEEDBACK_TICKS + 5, () -> {
            s.near(s.stat(Stat.ATTACK_SPEED), 1, "attack speed after a rest");
            s.done();
        });
    }

    /** One hit, with everything certain: it jumps on, a bolt comes, and it ends. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "procs_hit", timeoutTicks = 260)
    public static void hitsGoOn(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        helper.onEachTick(s::tick);
        LivingEntity[] e = new LivingEntity[5];
        helper.runAtTickTime(5, () -> {
            s.give(Passive.CHAIN_OF_THOUGHT, 1);
            s.tick();
            s.sheetNoCrit();
            sure(s);
            for (int i = 0; i < 5; i++) e[i] = s.enemy(KcIds.id("spinner"), new Vec3(-5 + 2.5 * i, 1, 6));
            s.hit(e[0], 5);
        });
        helper.runAtTickTime(25, () -> {
            for (int i = 1; i <= 3; i++) s.near(lost(e[i]), 5 * ItemTuning.THOUGHT_SHARE, "jump " + i);
            s.near(lost(e[4]), 0, "past the last jump");
            s.near(lost(e[0]), 5, "the first one only once");
            for (LivingEntity one : e) one.setHealth(one.getMaxHealth());
            s.player.getInventory().clearContent();
            s.give(Passive.WEBHOOK, 1);
            s.tick();
            Combat.api().stats(s.player).setModifier(KcIds.id("test_damage"), Stat.DAMAGE, StatSheet.Op.ADD, 1);
            s.hit(e[2], 4);
        });
        helper.runAtTickTime(100, () -> {
            // Twice the damage, on the hit and not a second time on the bolt.
            s.near(lost(e[2]), 8 + 8 * ItemTuning.WEBHOOK_SHARE, "the hit and its bolt");
            for (LivingEntity one : e) one.setHealth(one.getMaxHealth());
            s.give(Passive.CHAIN_OF_THOUGHT, 1);
            s.tick();
            s.hit(e[2], 1);
        });
        helper.runAtTickTime(250, () -> {
            double all = 0;
            for (LivingEntity one : e) all += lost(one);
            // They start each other, and still come to an end.
            s.check(all > 2 + 6 + 3 * 1.2 && all < 200, "both together did " + all);
            s.done();
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "procs_kill", timeoutTicks = 260)
    public static void killsGoOn(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        helper.onEachTick(s::tick);
        LivingEntity[] e = new LivingEntity[2];
        helper.runAtTickTime(5, () -> {
            s.give(Passive.BURN_RATE, 1);
            s.tick();
            s.sheetNoCrit();
            LivingEntity token = s.enemy(KcIds.TOKEN, new Vec3(0, 1, 5));
            e[0] = s.enemy(KcIds.id("spinner"), new Vec3(2, 1, 5));
            e[1] = s.enemy(KcIds.id("spinner"), new Vec3(0, 1, 15));
            s.hit(token, 500);
            s.check(Statuses.burns(e[0]) && !Statuses.burns(e[1]), "who burns: near " + Statuses.burns(e[0]) + ", far " + Statuses.burns(e[1]));
        });
        helper.runAtTickTime(100, () -> {
            s.near(lost(e[0]), ItemTuning.BURN_RATE_PER_SECOND * ItemTuning.BURN_RATE_SECONDS, "burned");
            e[0].setHealth(e[0].getMaxHealth());
            s.player.getInventory().clearContent();
            s.give(Passive.ORPHAN_PROCESS, 1);
            s.tick();
            s.hit(s.enemy(KcIds.TOKEN, new Vec3(0, 1, 5)), 500);
        });
        helper.runAtTickTime(200, () -> {
            s.near(lost(e[0]) + lost(e[1]), ItemTuning.ORPHANS * ItemTuning.ORPHAN_DAMAGE, "three bolts");
            s.done();
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "procs_report", timeoutTicks = 60)
    public static void bugReportNeedsTwo(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        s.give(Passive.BUG_REPORT, 1);
        s.tick();
        s.sheetNoCrit();
        LivingEntity e = s.enemy(KcIds.id("spinner"), new Vec3(0, 1, 4));
        s.near(s.hit(e, 4).amount(), 4, "a clean enemy");
        Statuses.bleed(null, e, KcIds.id("test"), 1, 5, 3);
        s.near(s.hit(e, 4).amount(), 4, "one kind of effect, three times");
        Statuses.slow(e, 0.3, 100);
        s.near(s.hit(e, 4).amount(), 4 * (1 + ItemTuning.REPORT_BONUS), "bleeding and slowed");
        check(helper, Statuses.bleeds(e) == 3, "bleeds " + Statuses.bleeds(e));
        s.done();
    }

    /** What the HUD hears of: whatever had a part in a hit, and of a lucky roll only the item that made the difference. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "procs_shown", timeoutTicks = 60)
    public static void hudHearsOfThem(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        for (Passive passive : List.of(Passive.BLAST_RADIUS, Passive.CRITICAL_PATH, Passive.WEBHOOK, Passive.FAN_OUT, Passive.HEADROOM)) s.give(passive, 1);
        s.tick();
        sure(s);
        crit(s, s.enemy(KcIds.id("spinner"), new Vec3(0, 1, 4)), 2);
        for (Passive passive : List.of(Passive.BLAST_RADIUS, Passive.CRITICAL_PATH, Passive.WEBHOOK, Passive.FAN_OUT)) s.check(ProcFeed.shownForTest(s.player, passive), passive + " is silent");
        s.check(!ProcFeed.shownForTest(s.player, Passive.HEADROOM), "Headroom has nothing to say");

        s.player.getInventory().clearContent();
        for (Passive passive : List.of(Passive.LUCKY_SEED, Passive.CHERRY_PICK, Passive.HIGH_CONFIDENCE)) s.give(passive, 1);
        s.tick();
        ProcFeed.lucky(s.player, 0.09, 0.1);
        ProcFeed.crit(s.player, 0.04, 0.15);
        for (Passive passive : List.of(Passive.LUCKY_SEED, Passive.CHERRY_PICK, Passive.HIGH_CONFIDENCE)) s.check(!ProcFeed.shownForTest(s.player, passive), passive + " takes credit for a plain roll");
        ProcFeed.crit(s.player, 0.1, 0.15);
        s.check(ProcFeed.shownForTest(s.player, Passive.HIGH_CONFIDENCE) && !ProcFeed.shownForTest(s.player, Passive.LUCKY_SEED), "a crit from High Confidence");
        // One seed makes 10% into 14.6%.
        ProcFeed.lucky(s.player, 0.12, 0.1);
        s.check(ProcFeed.shownForTest(s.player, Passive.LUCKY_SEED) && !ProcFeed.shownForTest(s.player, Passive.CHERRY_PICK), "a roll the seed saved");
        ProcFeed.lucky(s.player, 0.18, 0.1);
        s.check(ProcFeed.shownForTest(s.player, Passive.CHERRY_PICK), "a roll only the Cherry Pick saved");
        s.done();
    }

    // ---- The pipeline itself (docs/COMBAT_AND_ITEMS.md §3e) ----------------------------------------

    /** Hits of one test's making, as they landed: the longest chain behind one, and whether anything was set off twice in one. */
    private static int longest;
    private static boolean twice;
    /** Whom nothing can hit, for a test. */
    private static final java.util.Set<LivingEntity> SHIELDED = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    private static final List<String> APPLIED = new java.util.ArrayList<>();
    private static boolean watching;

    private static void watch() {
        longest = 0;
        twice = false;
        APPLIED.clear();
        if (watching) return;
        watching = true;
        Combat.api().registerTrigger(com.killclaude.combat.CombatApi.TriggerType.ON_HIT, ctx -> {
            List<net.minecraft.resources.ResourceLocation> chain = ctx.damage() == null ? List.of() : ctx.damage().chain;
            longest = Math.max(longest, chain.size());
            if (new java.util.HashSet<>(chain).size() < chain.size()) twice = true;
        });
        Combat.api().registerTrigger(com.killclaude.combat.CombatApi.TriggerType.ON_DAMAGE_TAKEN, ctx -> {
            if (ctx.damage() != null && SHIELDED.contains(ctx.owner())) ctx.damage().cancelled = true;
        });
        Statuses.listen((by, target, status) -> APPLIED.add(status.name()));
    }

    /** Two items that start each other: each has its turn once in a chain, and no more. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "procs_chain_list", timeoutTicks = 200)
    public static void nothingIsHandedBack(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        helper.onEachTick(s::tick);
        helper.runAtTickTime(5, () -> {
            watch();
            s.give(Passive.CHAIN_OF_THOUGHT, 1);
            s.give(Passive.WEBHOOK, 1);
            s.tick();
            s.sheetNoCrit();
            sure(s);
            for (int i = 0; i < 4; i++) s.enemy(KcIds.id("spinner"), new Vec3(-4 + 2.5 * i, 1, 6));
            s.hit(s.enemy(KcIds.id("spinner"), new Vec3(6, 1, 6)), 1);
        });
        helper.runAtTickTime(190, () -> {
            s.check(longest == 2, "the longest chain was " + longest + " steps, and should be both items once");
            s.check(!twice, "an item was set off twice in one chain");
            s.done();
        });
    }

    /** What makes a hit bigger is in it before anything takes a share of it. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "procs_phases", timeoutTicks = 200)
    public static void bonusesComeBeforeShares(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        helper.onEachTick(s::tick);
        LivingEntity[] e = new LivingEntity[1];
        helper.runAtTickTime(5, () -> {
            s.give(Passive.QUICK_DRAW, 1);
            s.give(Passive.WEBHOOK, 1);
            s.tick();
            s.sheetNoCrit();
            sure(s);
            e[0] = s.enemy(KcIds.id("spinner"), new Vec3(0, 1, 5));
            DamageEvent hit = DamageEvent.of(s.player, e[0], KcIds.id("test"), DamageEvent.Kind.MELEE, 4).hitStop(0);
            Combat.api().damage(hit);
            s.near(hit.struck, 4 * (1 + ItemTuning.QUICK_DRAW_DAMAGE), "what struck");
        });
        helper.runAtTickTime(100, () -> {
            s.near(lost(e[0]), 4 * (1 + ItemTuning.QUICK_DRAW_DAMAGE) * (1 + ItemTuning.WEBHOOK_SHARE), "the quick hit and a bolt for its share");
            s.done();
        });
    }

    /** A hit that never lands sets nothing off. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "procs_stopped", timeoutTicks = 60)
    public static void stoppedHitStartsNothing(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        watch();
        s.give(Passive.MEMORY_LEAK, 1);
        s.tick();
        s.sheetNoCrit();
        sure(s);
        LivingEntity e = s.enemy(KcIds.id("spinner"), new Vec3(0, 1, 4));
        SHIELDED.add(e);
        s.check(!s.hit(e, 3).applied(), "the hit landed");
        s.near(Statuses.bleeds(e), 0, "bleeds from a hit that was stopped");
        SHIELDED.remove(e);
        s.hit(e, 3);
        s.near(Statuses.bleeds(e), 1, "bleeds from one that landed");
        s.done();
    }

    /** Every status is known in one place: what is on whom, how many kinds, and whoever listens hears of each. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "procs_statuses", timeoutTicks = 100)
    public static void statusesAreCounted(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        watch();
        LivingEntity e = s.enemy(KcIds.id("spinner"), new Vec3(0, 1, 4));
        s.near(Statuses.kinds(e), 0, "kinds on a clean enemy");
        Statuses.bleed(s.player, e, KcIds.id("test"), 1, 5, 2);
        Statuses.slow(s.player, e, 0.3, 100);
        s.check(Statuses.hold(s.player, e, Status.MARK, 40, 1), "a first mark is new");
        s.check(!Statuses.hold(s.player, e, Status.MARK, 40, 3), "a second mark is not");
        s.near(Statuses.strength(e, Status.MARK), 3, "the stronger mark");
        s.near(Statuses.stacks(e, Status.BLEED), 2, "wounds");
        s.near(Statuses.kinds(e), 3, "kinds");
        s.check(APPLIED.equals(List.of("BLEED", "COLD", "MARK", "MARK")), "heard of " + APPLIED);
        // A weaker fire on a stronger one: it burns as the stronger.
        Statuses.burn(s.player, e, KcIds.id("test"), 3, 2);
        Statuses.burn(s.player, e, KcIds.id("test"), 1, 2);
        s.check(Statuses.has(e, Status.BURN), "no fire");
        double before = lost(e);
        helper.runAtTickTime(45, () -> {
            // Two beats of fire at 3, and four of the two wounds at half a point each: all of it more, as they were marked.
            s.near(lost(e) - before, (2 * 3 + 4 * 2 * 0.5) * (1 + Passive.STACK_TRACE.strength(3) * ItemTuning.STACK_TRACE_BONUS), "fire and wounds after two seconds");
            s.near(Statuses.strength(e, Status.MARK), 0, "a mark that ran out");
            s.done();
        });
    }
}
