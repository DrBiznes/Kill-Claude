package com.killclaude.dev;

import static com.killclaude.dev.TestKit.arena;
import static com.killclaude.dev.TestKit.check;
import static com.killclaude.dev.TestKit.fakePlayer;
import static com.killclaude.dev.TestKit.floor;
import static com.killclaude.dev.TestKit.leave;
import static com.killclaude.dev.TestKit.token;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.GunBuilds.GunBuild;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.gun.GunPower;
import com.killclaude.combat.gun.GunTuning;
import com.killclaude.combat.gun.OwnModifiers;
import com.killclaude.combat.gun.OwnTuning;
import com.killclaude.combat.loot.TierPower;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.combat.spell.SpellTuning;
import com.killclaude.combat.thrown.ThrownTuning;
import com.killclaude.items.ItemModule;
import com.killclaude.items.ItemServer;
import com.killclaude.items.Passive;
import com.killclaude.items.Tier;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Every gun fires, and our own modifiers do what they say (docs/m1b/arsenal.md §2). */
@GameTestHolder(KillClaude.MODID)
public final class WeaponGameTests {
    private WeaponGameTests() {}

    private static final String BATCH = "weapons";
    // These two fire every gun, and an Edge Case bullet that bounces turns to any enemy within 24 blocks: another test's
    // target too. One of the players carries 64 of every item, so its Stack Trace mark makes that target take 7.4 times
    // the damage. Each runs alone.
    private static final String ALL_GUNS = "weapons_all_guns", ALL_ITEMS = "weapons_all_items";

    /** Every build fires and hurts what it hits, through the pipeline. Logs one line of damage per build. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = ALL_GUNS, timeoutTicks = 1200)
    public static void everyBuildShoots(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(0, 70, -10), 5);
        List<GunBuild> builds = GunBuilds.all();
        int step = 22; // the slowest gun's fire delay is 20 ticks, and it follows the player to the next gun
        for (int i = 0; i < builds.size(); i++) {
            GunBuild build = builds.get(i);
            helper.runAtTickTime(25 + i * step, () -> {
                range.reset();
                range.player().setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create(build));
                check(helper, range.fire(), build.id() + " did not fire");
            });
            // 404 takes its time to turn up, and Uplink's pillar to come down.
            helper.runAtTickTime(25 + i * step + 13, () -> {
                KillClaude.LOGGER.info("[weapons] {} ({}): {} damage", build.id(), build.tier(), range.dealt());
                check(helper, range.dealt() > 0, build.id() + " did no damage");
            });
        }
        helper.runAtTickTime(30 + builds.size() * step, () -> range.done(helper));
    }

    /** First Token doubles the first shot, Stop Sequence triples the last, and shots between are plain. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void firstAndLastShots(GameTestHelper helper) {
        for (GunBuild build : GunBuilds.all()) {
            boolean magazineModifier = build.modifiers().contains(OwnModifiers.FIRST_TOKEN.getId())
                    || build.modifiers().contains(OwnModifiers.STOP_SEQUENCE.getId());
            check(helper, !magazineModifier || GunKit.magazineCapacity(GunBuilds.create(build)) > 2, build.id() + ": a magazine modifier on a tiny magazine");
        }
        GunRange range = GunRange.at(helper, new BlockPos(0, 78, -10), 4);
        ItemStack gun = GunKit.gun(GunTuning.ARQUEBUS); // 4 rounds: x2, x1, x1, x3
        check(helper, ArtificeBridge.bakeModifiers(gun, List.of(OwnModifiers.FIRST_TOKEN.getId(), OwnModifiers.STOP_SEQUENCE.getId())), "not baked");
        range.player().setItemInHand(InteractionHand.MAIN_HAND, gun);
        float[] dealt = new float[4];
        for (int i = 0; i < 4; i++) {
            int shot = i;
            helper.runAtTickTime(5 + i * 22, () -> {
                range.reset();
                check(helper, range.fire(), "shot " + shot + " did not fire");
            });
            helper.runAtTickTime(10 + i * 22, () -> dealt[shot] = range.dealt());
        }
        helper.runAtTickTime(80, () -> {
            KillClaude.LOGGER.info("[weapons] full_stop shots: {}", java.util.Arrays.toString(dealt));
            check(helper, dealt[1] > 0 && GunRange.near(dealt[1], dealt[2], 1), "plain shots differ: " + dealt[1] + ", " + dealt[2]);
            check(helper, GunRange.near(dealt[0], dealt[1], OwnTuning.FIRST_TOKEN_MULTIPLIER), "first shot " + dealt[0] + " vs " + dealt[1]);
            check(helper, GunRange.near(dealt[3], dealt[1], OwnTuning.STOP_SEQUENCE_MULTIPLIER), "last shot " + dealt[3] + " vs " + dealt[1]);
            check(helper, ArtificeBridge.magazineCount(gun) == 0, "magazine not empty");
            range.done(helper);
        });
    }

    /** Far Lookup adds nothing up close, grows with distance and stops at its cap; a real shot at 16 blocks shows it. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void farLookupGrows(GameTestHelper helper) {
        check(helper, OwnModifiers.farLookupBonus(5) == 0, "bonus up close");
        check(helper, Math.abs(OwnModifiers.farLookupBonus(32) - 0.5) < 1e-9, "bonus at 32 blocks: " + OwnModifiers.farLookupBonus(32));
        check(helper, OwnModifiers.farLookupBonus(500) == OwnTuning.FAR_LOOKUP_MAX, "no cap");
        GunRange range = GunRange.at(helper, new BlockPos(0, 86, -10), 17);
        float[] plain = {0};
        helper.runAtTickTime(5, () -> {
            range.player().setItemInHand(InteractionHand.MAIN_HAND, GunKit.gun(GunTuning.ARQUEBUS));
            check(helper, range.fire(), "arquebus did not fire");
        });
        helper.runAtTickTime(15, () -> {
            plain[0] = range.dealt();
            range.reset();
            range.player().setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create("edge_network"));
            ArtificeBridge.readyForTest(range.player()); // the Arquebus takes 20 ticks between two shots
            check(helper, range.fire(), "edge_network did not fire");
        });
        helper.runAtTickTime(25, () -> {
            double expected = (1 + OwnModifiers.farLookupBonus(17)) * GunPower.of(GunBuilds.create("edge_network")) / GunPower.of(GunKit.gun(GunTuning.ARQUEBUS));
            KillClaude.LOGGER.info("[weapons] arquebus {} vs edge_network {} at 17 blocks (expected x{})", plain[0], range.dealt(), expected);
            check(helper, plain[0] > 0 && GunRange.near(range.dealt(), plain[0], expected), "far lookup: " + plain[0] + " -> " + range.dealt());
            range.done(helper);
        });
    }

    /** A Cache Hit kill refunds rounds; a hit that doesn't kill refunds none. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void cacheHitRefunds(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(0, 94, -10), 4);
        ItemStack gun = GunBuilds.create("stream_of_consciousness");
        int full = GunKit.magazineCapacity(gun);
        range.player().setItemInHand(InteractionHand.MAIN_HAND, gun);
        for (int i = 0; i < 5; i++) {
            int shot = i;
            helper.runAtTickTime(5 + i * 3, () -> check(helper, range.fire(), "shot " + shot));
        }
        helper.runAtTickTime(24, () -> {
            check(helper, ArtificeBridge.magazineCount(gun) == full - 5, "after 5 hits: " + ArtificeBridge.magazineCount(gun));
            range.target().setHealth(1f);
            check(helper, range.fire(), "killing shot");
        });
        helper.runAtTickTime(30, () -> {
            check(helper, !range.target().isAlive(), "the target survived");
            check(helper, ArtificeBridge.magazineCount(gun) == full - 6 + OwnTuning.CACHE_HIT_ROUNDS, "after the kill: " + ArtificeBridge.magazineCount(gun));
            range.done(helper);
        });
    }

    /** An enemy 60 blocks away ignores a player until that player hurts it. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "weapons_range", timeoutTicks = 80) // alone, so no other test's player is nearer
    public static void shotEnemySeesFarther(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(16, 70, -10));
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 0f);
        player.hasChangedDimension();
        // Straight up, so it stays in a loaded chunk.
        com.killclaude.enemy.TokenEntity token = com.killclaude.enemy.EnemyEntities.TOKEN.get().create(level);
        token.setNoGravity(true);
        token.moveTo(base.getX() + 0.5, base.getY() + 61, base.getZ() + 0.5);
        level.addFreshEntity(token);
        helper.runAtTickTime(40, () -> {
            check(helper, token.huntedPlayer() != player, "it noticed a player at " + token.distanceTo(player) + " blocks");
            Combat.api().damage(com.killclaude.combat.DamageEvent.of(player, token, KcIds.id("test"), com.killclaude.combat.DamageEvent.Kind.RANGED, 1));
        });
        helper.runAtTickTime(65, () -> {
            check(helper, token.huntedPlayer() == player, "hurt from " + token.distanceTo(player) + " blocks, it hunts " + token.huntedPlayer());
            token.discard();
            leave(player);
            helper.succeed();
        });
    }

    /** Guns still work for someone carrying a full slot of every item. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = ALL_ITEMS, timeoutTicks = 1300)
    public static void gunsWorkWithEverything(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(16, 90, -10), 5);
        for (Passive passive : Passive.values()) range.player().getInventory().add(new ItemStack(ItemModule.item(passive), 64));
        GunRange[] fresh = {range};
        List<GunBuild> pool = GunBuilds.all();
        for (int i = 0; i < pool.size(); i++) {
            GunBuild build = pool.get(i);
            helper.runAtTickTime(25 + i * 22, () -> {
                ItemServer.tick(range.player());
                fresh[0] = fresh[0].withNewTarget(); // the last shot may have killed the old one
                range.player().setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                range.player().setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create(build));
                check(helper, fresh[0].fire(), build.id() + " did not fire");
            });
            // Uplink's pillar takes half a second to come down.
            helper.runAtTickTime(25 + i * 22 + 13, () -> check(helper, fresh[0].dealt() > 0, build.id() + " did no damage"));
        }
        // Lazy Loading at its fastest: a reload still ends, with rounds in the gun.
        int end = 25 + pool.size() * 22;
        helper.runAtTickTime(end, () -> {
            GunKit.bullets(64).forEach(range.player().getInventory()::add);
            range.player().setItemInHand(InteractionHand.MAIN_HAND, ArtificeBridge.loadedForTest(GunBuilds.create("hot_path"), 0));
            ArtificeBridge.reloadForTest(range.player());
        });
        for (int t = 1; t < 40; t++) helper.runAtTickTime(end + t, range.player()::doTick);
        helper.runAtTickTime(end + 40, () -> {
            check(helper, ArtificeBridge.magazineCount(range.player().getMainHandItem()) > 0, "the fastest reload loaded nothing");
            fresh[0].done(helper);
        });
    }

    /**
     * Every ranged weapon does what its tier should to one enemy in a second (docs/TIERS.md §2a), worked out from its numbers: a
     * magazine emptied and reloaded, a big spell cast as often as it comes back. Melee has its own in MeleeGameTests.
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void rangedKeepsToItsTier(GameTestHelper helper) {
        double common = TierPower.ranged(Tier.COMMON), uncommon = TierPower.ranged(Tier.UNCOMMON), rare = TierPower.ranged(Tier.RARE), legendary = TierPower.ranged(Tier.LEGENDARY);
        for (var frame : GunTuning.ARTIFICE_GUNS) tier(helper, frame.getPath(), ArtificeBridge.perSecond(GunKit.gun(frame)), common);

        // Token Stream: each hit in a row adds to the next, and the reload ends the row.
        double stream = 0;
        for (int i = 0; i < OwnTuning.TOKEN_STREAM_MAGAZINE; i++) stream += OwnTuning.TOKEN_STREAM_DAMAGE * (1 + OwnTuning.STREAM_PER_HIT * Math.min(i, OwnTuning.STREAM_MAX_HITS));
        tier(helper, "token_stream", magazine(stream, OwnTuning.TOKEN_STREAM_MAGAZINE, OwnTuning.TOKEN_STREAM_FIRE_DELAY, OwnTuning.TOKEN_STREAM_RELOAD_TICKS), common);
        tier(helper, "duck_launcher", magazine(OwnTuning.DUCK_MAGAZINE * OwnTuning.DUCK_DAMAGE, OwnTuning.DUCK_MAGAZINE, OwnTuning.DUCK_FIRE_DELAY, OwnTuning.DUCK_RELOAD_TICKS), common * TierPower.AREA);
        double windows = OwnTuning.WINDOW_MAGAZINE * OwnTuning.WINDOW_DAMAGE * (1 + OwnTuning.WINDOW_BANG / OwnTuning.WINDOWS);
        tier(helper, "popup_blocker", magazine(windows, OwnTuning.WINDOW_MAGAZINE, OwnTuning.WINDOW_FIRE_DELAY, OwnTuning.WINDOW_RELOAD_TICKS), uncommon);
        tier(helper, "not_found", magazine(OwnTuning.LOST_MAGAZINE * OwnTuning.LOST_DAMAGE, OwnTuning.LOST_MAGAZINE, OwnTuning.LOST_FIRE_DELAY, OwnTuning.LOST_RELOAD_TICKS), legendary);

        // The big ones. A blast counts for less on the one it was aimed at, as the duck's does.
        tier(helper, "kernel_panic", magazine(OwnTuning.PANIC_MAGAZINE * OwnTuning.PANIC_DAMAGE * (1 + OwnTuning.PANIC_AGAIN), OwnTuning.PANIC_MAGAZINE, OwnTuning.PANIC_FIRE_DELAY, OwnTuning.PANIC_RELOAD_TICKS), rare * TierPower.AREA);
        tier(helper, "beam_search", magazine(OwnTuning.BEAM_MAGAZINE * OwnTuning.BEAM_DAMAGE, OwnTuning.BEAM_MAGAZINE, OwnTuning.BEAM_FIRE_DELAY, OwnTuning.BEAM_RELOAD_TICKS), rare);
        double rocket = OwnTuning.SHIP_DAMAGE * (1 + OwnTuning.SHIP_HOTFIXES * OwnTuning.SHIP_HOTFIX);
        tier(helper, "ship_it", magazine(OwnTuning.SHIP_MAGAZINE * rocket, OwnTuning.SHIP_MAGAZINE, OwnTuning.SHIP_FIRE_DELAY, OwnTuning.SHIP_RELOAD_TICKS), legendary * TierPower.AREA);
        // The rounds that are fired before the pillar is down only point; its coming down is a pulse.
        int pulses = 1 + OwnTuning.UPLINK_MAGAZINE - (OwnTuning.UPLINK_LOCK + OwnTuning.UPLINK_FIRE_DELAY - 1) / OwnTuning.UPLINK_FIRE_DELAY;
        tier(helper, "uplink", magazine(pulses * OwnTuning.UPLINK_DAMAGE, OwnTuning.UPLINK_MAGAZINE, OwnTuning.UPLINK_FIRE_DELAY, OwnTuning.UPLINK_RELOAD_TICKS), legendary * TierPower.AREA);

        tier(helper, "spark_wand", wand(SpellTuning.SPARK_DAMAGE, SpellTuning.SPARK_COOLDOWN, SpellTuning.STRIKE_DAMAGE, SpellTuning.STRIKE_RECHARGE), common * TierPower.SEEKING);
        tier(helper, "ember_wand", wand(SpellTuning.EMBER_DAMAGE, SpellTuning.EMBER_COOLDOWN, SpellTuning.METEOR_DAMAGE, SpellTuning.METEOR_RECHARGE) + SpellTuning.EMBER_BURN_DAMAGE, uncommon * TierPower.AREA);
        tier(helper, "frost_wand", wand(SpellTuning.FROST_SHARDS * SpellTuning.FROST_DAMAGE, SpellTuning.FROST_COOLDOWN, SpellTuning.WAVE_DAMAGE, SpellTuning.WAVE_RECHARGE), uncommon);
        tier(helper, "heavy_load", wand(SpellTuning.ROCK_DAMAGE, SpellTuning.ROCK_COOLDOWN, SpellTuning.LOAD_DAMAGE, SpellTuning.LOAD_RECHARGE), uncommon);
        tier(helper, "dark_mode", wand(SpellTuning.NIGHT_SPLINTERS * SpellTuning.NIGHT_DAMAGE, SpellTuning.NIGHT_COOLDOWN, SpellTuning.MOON_BURST_DAMAGE, SpellTuning.MOON_RECHARGE), rare);
        tier(helper, "prompt_wand", wand(SpellTuning.PROMPT_DAMAGE, SpellTuning.PROMPT_COOLDOWN, SpellTuning.LANCE_DAMAGE, SpellTuning.LANCE_RECHARGE), common);
        tier(helper, "callback", wand(2 * SpellTuning.DISC_DAMAGE, SpellTuning.DISC_COOLDOWN, 2 * SpellTuning.PROMISE_DAMAGE, SpellTuning.PROMISE_RECHARGE), common);
        tier(helper, "bubble_sort", wand(SpellTuning.BUBBLE_DAMAGE, SpellTuning.BUBBLE_COOLDOWN, SpellTuning.BIGO_DAMAGE, SpellTuning.BIGO_RECHARGE), uncommon * TierPower.AREA);
        // Extended Thinking: one whole arrow after the other, and one of the three of its big spell.
        tier(helper, "extended_thinking", wand(SpellTuning.THINK_DAMAGE, SpellTuning.THINK_FULL + SpellTuning.THINK_COOLDOWN, SpellTuning.CONCLUSION_DAMAGE, SpellTuning.CONCLUSION_RECHARGE), uncommon);
        tier(helper, "spin_lock", wand(SpellTuning.GUST_DAMAGE, SpellTuning.GUST_COOLDOWN, SpellTuning.CYCLONE_DAMAGE * (SpellTuning.CYCLONE_TICKS / SpellTuning.CYCLONE_EVERY), SpellTuning.CYCLONE_RECHARGE), rare);
        tier(helper, "floating_point", wand(SpellTuning.FLOAT_DAMAGE, SpellTuning.FLOAT_COOLDOWN, SpellTuning.ROUND_DAMAGE, SpellTuning.ROUND_RECHARGE), rare);
        tier(helper, "overclock", wand(SpellTuning.BREATH_DAMAGE, SpellTuning.BREATH_COOLDOWN, SpellTuning.RUNAWAY_DAMAGE, SpellTuning.RUNAWAY_RECHARGE), rare * TierPower.AREA);
        tier(helper, "cutting_edge", wand(SpellTuning.CRESCENT_DAMAGE, SpellTuning.CRESCENT_COOLDOWN, SpellTuning.SWORD_DAMAGE, SpellTuning.SWORD_RECHARGE), legendary);
        tier(helper, "stack_overflow", wand(SpellTuning.STACK_MOST * SpellTuning.STACK_DAMAGE, SpellTuning.STACK_COOLDOWN, SpellTuning.OVERFLOW_DAMAGE, SpellTuning.OVERFLOW_RECHARGE), legendary * TierPower.SEEKING);

        tier(helper, "cherry_picks", ThrownTuning.PICK_DAMAGE * 20 / ThrownTuning.PICK_COOLDOWN, common);
        tier(helper, "throw_exception", ThrownTuning.JAVELIN_DAMAGE * 20 / ThrownTuning.JAVELIN_COOLDOWN, uncommon);
        tier(helper, "throw_exception, aimed", ThrownTuning.JAVELIN_FULL_DAMAGE * 20 / (ThrownTuning.JAVELIN_AIM + ThrownTuning.JAVELIN_COOLDOWN), uncommon);
        helper.succeed();
    }

    private static double magazine(double damage, int rounds, int delay, int reload) {
        return damage * 20 / (rounds * delay + reload);
    }

    private static double wand(double damage, int cooldown, double big, int recharge) {
        return damage * 20 / cooldown + big * 20 / recharge;
    }

    private static void tier(GameTestHelper helper, String weapon, double is, double should) {
        KillClaude.LOGGER.info("[weapons] {} does {} a second, its tier asks for {}", weapon, Math.round(is * 10) / 10.0, Math.round(should * 10) / 10.0);
        check(helper, TierPower.fits(is, should), weapon + " does " + is + " a second, not about " + should);
    }

    /** The plain Token Stream: magazine, tier, and the bullets it drops with. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void tokenStreamBasics(GameTestHelper helper) {
        ItemStack gun = GunBuilds.create("token_stream");
        check(helper, GunKit.magazineCapacity(gun) == OwnTuning.TOKEN_STREAM_MAGAZINE, "magazine " + GunKit.magazineCapacity(gun));
        check(helper, GunBuilds.get("token_stream").tier() == Tier.COMMON, "tier");
        check(helper, WeaponLoot.ammoFor(gun).stream().mapToInt(ItemStack::getCount).sum() == 90, "ammo " + WeaponLoot.ammoFor(gun));
        helper.succeed();
    }
}
