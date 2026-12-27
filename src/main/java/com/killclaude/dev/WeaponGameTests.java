package com.killclaude.dev;

import static com.killclaude.dev.ArsenalGameTests.arena;
import static com.killclaude.dev.ArsenalGameTests.check;
import static com.killclaude.dev.ArsenalGameTests.fakePlayer;
import static com.killclaude.dev.ArsenalGameTests.floor;
import static com.killclaude.dev.ArsenalGameTests.leave;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.Stat;
import com.killclaude.combat.StatSheet;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.GunBuilds.GunBuild;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.gun.GunTuning;
import com.killclaude.combat.gun.OwnModifiers;
import com.killclaude.combat.gun.OwnTuning;
import com.killclaude.combat.gun.Signatures;
import com.killclaude.combat.loot.RerollShrine;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.combat.loot.WeaponLootModule;
import com.killclaude.director.LootOdds;
import com.killclaude.director.LootRolls;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.ItemModule;
import com.killclaude.items.ItemServer;
import com.killclaude.items.Passive;
import com.killclaude.items.Tier;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Checks for our own gun and modifiers, weapon loot and the Reroll Shrine (docs/m1b/arsenal.md §2a, §2b, §12). */
@GameTestHolder(KillClaude.MODID)
public final class WeaponGameTests {
    private WeaponGameTests() {}

    private static final String BATCH = "weapons";
    // These two fire every gun, and an Edge Case bullet that bounces turns to any enemy within 24 blocks: another test's
    // target too. One of the players carries 64 of every item, so its Stack Trace mark makes that target take 7.4 times
    // the damage. Each runs alone.
    private static final String ALL_GUNS = "weapons_all_guns", ALL_ITEMS = "weapons_all_items";

    /** A player on a test floor facing +Z, who never crits, and a 100 HP target {@code distance} blocks ahead. */
    private record Range(ServerLevel level, BlockPos base, ServerPlayer player, LivingEntity target, Vec3 spot) {
        static Range at(GameTestHelper helper, BlockPos where, int distance) {
            ServerLevel level = arena(helper);
            BlockPos base = floor(helper, where);
            ServerPlayer player = fakePlayer(helper.getLevel());
            player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 0f);
            player.hasChangedDimension();
            Combat.api().stats(player).setModifier(KcIds.id("test"), Stat.CRIT_CHANCE, StatSheet.Op.ADD, -1);
            Vec3 spot = Vec3.atBottomCenterOf(base.offset(0, 1, distance));
            return new Range(level, base, player, golem(level, spot), spot);
        }

        private static IronGolem golem(ServerLevel level, Vec3 spot) {
            IronGolem golem = EntityType.IRON_GOLEM.create(level);
            golem.setNoAi(true);
            golem.moveTo(spot.x, spot.y, spot.z, 180f, 0f);
            level.addFreshEntity(golem);
            return golem;
        }

        Range withNewTarget() {
            target.discard();
            return new Range(level, base, player, golem(level, spot), spot);
        }

        void reset() {
            // A failed run never reaches done(), and its target is saved with the test world, on this very spot.
            level.getEntitiesOfClass(IronGolem.class, target.getBoundingBox().inflate(3), other -> other != target && !BYSTANDERS.contains(other)).forEach(IronGolem::discard);
            target.setHealth(target.getMaxHealth());
            target.setDeltaMovement(Vec3.ZERO);
            target.moveTo(spot.x, spot.y, spot.z, 180f, 0f);
        }

        boolean fire() {
            return ArtificeBridge.fireForTest(player, target.getBoundingBox().getCenter().subtract(player.getEyePosition()).normalize());
        }

        float dealt() {
            return target.getMaxHealth() - target.getHealth();
        }

        void done(GameTestHelper helper) {
            target.discard();
            leave(player);
            helper.succeed();
        }
    }

    /** Every build fires and hurts what it hits, through the pipeline. Logs one line of damage per build. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = ALL_GUNS, timeoutTicks = 1000)
    public static void everyBuildShoots(GameTestHelper helper) {
        Range range = Range.at(helper, new BlockPos(0, 70, -10), 5);
        List<GunBuild> builds = GunBuilds.all();
        int step = 22; // the slowest gun's fire delay is 20 ticks, and it follows the player to the next gun
        for (int i = 0; i < builds.size(); i++) {
            GunBuild build = builds.get(i);
            helper.runAtTickTime(25 + i * step, () -> {
                range.reset();
                range.player().setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create(build));
                check(helper, range.fire(), build.id() + " did not fire");
            });
            helper.runAtTickTime(25 + i * step + 6, () -> {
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
        Range range = Range.at(helper, new BlockPos(0, 78, -10), 4);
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
            check(helper, dealt[1] > 0 && near(dealt[1], dealt[2], 1), "plain shots differ: " + dealt[1] + ", " + dealt[2]);
            check(helper, near(dealt[0], dealt[1], OwnTuning.FIRST_TOKEN_MULTIPLIER), "first shot " + dealt[0] + " vs " + dealt[1]);
            check(helper, near(dealt[3], dealt[1], OwnTuning.STOP_SEQUENCE_MULTIPLIER), "last shot " + dealt[3] + " vs " + dealt[1]);
            check(helper, ArtificeBridge.magazineCount(gun) == 0, "magazine not empty");
            range.done(helper);
        });
    }

    private static boolean near(float actual, float base, double multiplier) {
        return Math.abs(actual - base * multiplier) < 0.05 * base;
    }

    /** Far Lookup adds nothing up close, grows with distance and stops at its cap; a real shot at 16 blocks shows it. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void farLookupGrows(GameTestHelper helper) {
        check(helper, OwnModifiers.farLookupBonus(5) == 0, "bonus up close");
        check(helper, Math.abs(OwnModifiers.farLookupBonus(32) - 0.5) < 1e-9, "bonus at 32 blocks: " + OwnModifiers.farLookupBonus(32));
        check(helper, OwnModifiers.farLookupBonus(500) == OwnTuning.FAR_LOOKUP_MAX, "no cap");
        Range range = Range.at(helper, new BlockPos(0, 86, -10), 17);
        float[] plain = {0};
        helper.runAtTickTime(5, () -> {
            range.player().setItemInHand(InteractionHand.MAIN_HAND, GunKit.gun(GunTuning.MUSKET));
            check(helper, range.fire(), "musket did not fire");
        });
        helper.runAtTickTime(15, () -> {
            plain[0] = range.dealt();
            range.reset();
            range.player().setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create("remote_call"));
            check(helper, range.fire(), "remote_call did not fire");
        });
        helper.runAtTickTime(25, () -> {
            double expected = 1 + OwnModifiers.farLookupBonus(17);
            KillClaude.LOGGER.info("[weapons] musket {} vs remote_call {} at 17 blocks (expected x{})", plain[0], range.dealt(), expected);
            check(helper, plain[0] > 0 && near(range.dealt(), plain[0], expected), "far lookup: " + plain[0] + " -> " + range.dealt());
            range.done(helper);
        });
    }

    /** A Cache Hit kill refunds rounds; a hit that doesn't kill refunds none. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void cacheHitRefunds(GameTestHelper helper) {
        Range range = Range.at(helper, new BlockPos(0, 94, -10), 4);
        ItemStack gun = GunBuilds.create("keep_alive");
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
    @GameTest(template = "empty", batch = ALL_ITEMS, timeoutTicks = 300)
    public static void gunsWorkWithEverything(GameTestHelper helper) {
        Range range = Range.at(helper, new BlockPos(16, 90, -10), 5);
        for (Passive passive : Passive.values()) range.player().getInventory().add(new ItemStack(ItemModule.item(passive), 64));
        Range[] fresh = {range};
        List<GunBuild> pool = GunBuilds.pool();
        for (int i = 0; i < pool.size(); i++) {
            GunBuild build = pool.get(i);
            helper.runAtTickTime(25 + i * 22, () -> {
                ItemServer.tick(range.player());
                fresh[0] = fresh[0].withNewTarget(); // the last shot may have killed the old one
                range.player().setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                range.player().setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create(build));
                check(helper, fresh[0].fire(), build.id() + " did not fire");
            });
            helper.runAtTickTime(25 + i * 22 + 6, () -> check(helper, fresh[0].dealt() > 0, build.id() + " did no damage"));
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

    private static void checkShares(GameTestHelper helper, String what, Map<Tier, Integer> counts, int rolls, double[] odds) {
        for (Tier tier : Tier.values()) {
            double share = 100.0 * counts.getOrDefault(tier, 0) / rolls;
            check(helper, Math.abs(share - odds[tier.ordinal()]) < 3, what + ": " + tier + " came up " + share + "%, not " + odds[tier.ordinal()]);
        }
    }

    /** Passives and accessories roll their tier first, everything that drops has the tier it should, and nobody is offered what they can't use. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void carriedLootRolls(GameTestHelper helper) {
        for (LootRolls.Kind kind : new LootRolls.Kind[] {LootRolls.Kind.ITEM, LootRolls.Kind.ACCESSORY}) {
            for (int grade = 1; grade <= 3; grade++) {
                Map<Tier, Integer> counts = new EnumMap<>(Tier.class);
                for (int i = 0; i < 4000; i++) {
                    ItemStack stack = LootRolls.one(null, kind, grade, i);
                    Tier tier = ItemTiers.of(stack);
                    check(helper, tier != null, stack + " has no tier");
                    counts.merge(tier, 1, Integer::sum);
                }
                KillClaude.LOGGER.info("[loot] {} grade {}: {}", kind, grade, counts);
                checkShares(helper, kind + ", grade " + grade, counts, 4000, LootOdds.CARRIED.odds(grade, LootRolls.held(kind)));
            }
        }
        // More Commons must not make a Rare rarer.
        check(helper, LootOdds.CARRIED.odds(1, new int[] {6, 4, 1, 0})[2] == LootOdds.CARRIED.odds(1, new int[] {60, 4, 1, 0})[2], "a longer list of Commons changed the Rares");

        ServerPlayer player = fakePlayer(helper.getLevel());
        for (int i = 0; i < 1000; i++) {
            for (ItemStack stack : LootRolls.roll(player, LootRolls.Source.GOLDEN_CHEST, 1, i)) {
                check(helper, ItemTiers.of(stack) != Tier.COMMON, "a golden chest gave " + stack);
            }
            ItemStack passive = LootRolls.one(player, LootRolls.Kind.ITEM, 1, i);
            check(helper, !passive.is(ItemModule.item(Passive.RETRY)) && !passive.is(ItemModule.item(Passive.WARM_CACHE)), "offered " + passive + " to someone with no gun or wand");
            for (LootRolls.Kind kind : new LootRolls.Kind[] {LootRolls.Kind.CONSUMABLE, LootRolls.Kind.HEALING, LootRolls.Kind.HEART, LootRolls.Kind.FOOD, LootRolls.Kind.AMMO}) {
                ItemStack stack = LootRolls.one(player, kind, 1 + i % 3, i);
                check(helper, ItemTiers.of(stack) == null, stack + " should have no tier");
            }
        }

        int before = weaponChests(player);
        for (String gun : new String[] {"token_stream", "hot_path", "full_stop", "edge_case"}) player.getInventory().add(GunBuilds.create(gun));
        int after = weaponChests(player);
        check(helper, before > 380 && before < 520 && after > 90 && after < 210, "weapons in 1000 small chests: " + before + ", with four carried " + after);
        leave(player);
        helper.succeed();
    }

    private static int weaponChests(ServerPlayer player) {
        int weapons = 0;
        for (int i = 0; i < 1000; i++) if (WeaponLoot.isWeapon(LootRolls.roll(player, LootRolls.Source.SMALL_CHEST, 1, i).get(0))) weapons++;
        return weapons;
    }

    /** Rarity follows the tier table, everything can drop, nothing you carry is offered, and chests give guns with bullets. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void weaponLootRolls(GameTestHelper helper) {
        RandomSource random = RandomSource.create(42);
        Set<String> seen = new HashSet<>();
        for (int tier = 1; tier <= 3; tier++) {
            Map<Tier, Integer> counts = new EnumMap<>(Tier.class);
            Map<WeaponLoot.Kind, Integer> kinds = new EnumMap<>(WeaponLoot.Kind.class);
            for (int i = 0; i < 4000; i++) {
                WeaponLoot.Entry entry = WeaponLoot.pick(null, tier, random, WeaponLoot.WEAPONS);
                counts.merge(entry.tier(), 1, Integer::sum);
                kinds.merge(entry.kind(), 1, Integer::sum);
                seen.add(entry.id());
            }
            KillClaude.LOGGER.info("[weapons] loot tier {}: {} {}", tier, counts, kinds);
            checkShares(helper, "weapons, grade " + tier, counts, 4000, LootOdds.WEAPON.odds(tier, new int[] {3, 3, 3, 3}));
            if (tier == 3) check(helper, counts.keySet().stream().allMatch(t -> t.ordinal() >= Tier.RARE.ordinal()), "golden odds gave " + counts);
        }
        for (WeaponLoot.Entry entry : WeaponLoot.all()) {
            check(helper, !entry.stack().get().isEmpty(), entry.id() + " makes no stack");
            check(helper, seen.contains(entry.id()), entry.id() + " never drops");
            var tags = com.killclaude.items.BuildTag.of(entry.stack().get());
            check(helper, tags.size() > 1 && tags.equals(entry.tags()), entry.id() + " has the tags " + tags);
        }

        ServerPlayer player = fakePlayer(helper.getLevel());
        player.getInventory().add(GunBuilds.create("hot_path"));
        player.getInventory().add(new ItemStack(com.killclaude.combat.spell.SpellModule.EMBER_WAND.get()));
        int gunsWithAmmo = 0;
        for (int i = 0; i < 1500; i++) {
            String id = WeaponLoot.pick(player, 1, random, WeaponLoot.WEAPONS).id();
            check(helper, !id.equals("hot_path") && !id.equals("ember_wand"), "offered " + id + " twice");
            List<ItemStack> shrine = LootRolls.roll(player, LootRolls.Source.SHRINE, 1, i);
            check(helper, shrine.size() == 1 && GunBuilds.isBuild(shrine.get(0)), "shrine source gave " + shrine);
            List<ItemStack> chest = LootRolls.roll(player, LootRolls.Source.BIG_CHEST, 1, i);
            check(helper, !chest.isEmpty(), "empty big chest");
            Tier found = ItemTiers.of(LootRolls.roll(player, LootRolls.Source.FIRST_CHEST, 1, i).get(0));
            check(helper, found.ordinal() >= Tier.RARE.ordinal(), "the first chest gave a " + found);
            if (GunKit.isGun(chest.get(0))) {
                check(helper, chest.get(1).is(GunKit.bullets(1).get(0).getItem()), "a gun without bullets: " + chest);
                gunsWithAmmo++;
            }
        }
        check(helper, gunsWithAmmo > 0, "no guns in 1500 big chests");
        leave(player);
        helper.succeed();
    }

    /** The shrine refuses a starter and an empty purse, otherwise swaps a gun for another of its tier or one higher. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void rerollShrine(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(0, 102, -10));
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 0f);
        player.hasChangedDimension();
        BlockPos shrine = base.offset(0, 1, 2);
        level.setBlock(shrine, WeaponLootModule.REROLL_SHRINE.get().defaultBlockState(), 3);

        player.setItemInHand(InteractionHand.MAIN_HAND, GunKit.starterGun(GunTuning.BLACKPOWDER_REVOLVER));
        check(helper, !RerollShrine.offer(player, shrine), "took a starting weapon");
        player.setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create("live_wire"));
        int price = RerollShrine.price(player);
        check(helper, !RerollShrine.offer(player, shrine) && !player.getMainHandItem().isEmpty(), "took a gun for no Tokens");
        com.killclaude.items.Tokens.add(player, price + 3);
        check(helper, RerollShrine.offer(player, shrine), "refused a gun");
        check(helper, player.getMainHandItem().isEmpty(), "the gun was not taken");
        check(helper, com.killclaude.items.Tokens.balance(player) == 3, "Tokens left " + com.killclaude.items.Tokens.balance(player));
        check(helper, RerollShrine.price(player) > price, "the price did not rise");
        helper.runAtTickTime(20, () -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create("hot_path"));
            check(helper, !RerollShrine.offer(player, shrine), "took a second gun while busy");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        });
        helper.runAtTickTime(75, () -> {
            ItemStack got = player.getMainHandItem();
            GunBuild build = GunBuilds.get(String.valueOf(GunBuilds.buildId(got)));
            check(helper, build != null, "no gun came back: " + got);
            check(helper, !build.id().equals("live_wire"), "the same gun came back");
            check(helper, build.tier() == Tier.UNCOMMON || build.tier() == Tier.RARE, "tier " + build.tier());
            level.removeBlock(shrine, false);
            leave(player);
            helper.succeed();
        });
    }

    // --- Signatures: what each gun of the pool does that no other does (arsenal §2). Floors in the x+32 column.

    /** Token Stream: hits in a row climb. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void streamingClimbs(GameTestHelper helper) {
        Range range = Range.at(helper, new BlockPos(32, 70, -10), 3);
        range.player().setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create("token_stream"));
        float[] dealt = new float[2];
        for (int i = 0; i < 12; i++) {
            int shot = i;
            helper.runAtTickTime(5 + i * 3, () -> {
                range.reset();
                check(helper, range.fire(), "shot " + shot);
            });
            if (i == 0 || i == 11) helper.runAtTickTime(7 + i * 3, () -> dealt[shot == 0 ? 0 : 1] = range.dealt());
        }
        helper.runAtTickTime(45, () -> {
            KillClaude.LOGGER.info("[weapons] token_stream: first hit {}, twelfth {}", dealt[0], dealt[1]);
            check(helper, dealt[0] > 0 && dealt[1] > dealt[0] * (1 + OwnTuning.STREAM_PER_HIT * 8), "hits " + dealt[0] + " then " + dealt[1]);
            range.done(helper);
        });
    }

    /** Hot Path: a kill flares, which hurts and lights the one beside it; that one keeps burning. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void wildfireSpreads(GameTestHelper helper) {
        Range range = Range.at(helper, new BlockPos(32, 78, -10), 5);
        IronGolem beside = golem(range, 2, 5);
        range.player().setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create("hot_path"));
        float[] afterFlare = {0};
        helper.runAtTickTime(5, () -> {
            range.reset();
            range.target().setHealth(3);
            check(helper, range.fire(), "did not fire");
        });
        helper.runAtTickTime(9, () -> {
            check(helper, !range.target().isAlive(), "the target survived");
            afterFlare[0] = beside.getMaxHealth() - beside.getHealth();
            check(helper, near(afterFlare[0], (float) OwnTuning.FLARE_DAMAGE, 1), "flare dealt " + afterFlare[0]);
            check(helper, Signatures.isBurning(beside), "the neighbour isn't burning");
        });
        helper.runAtTickTime(40, () -> {
            float burned = beside.getMaxHealth() - beside.getHealth() - afterFlare[0];
            check(helper, burned >= 2 * OwnTuning.BURN_DAMAGE, "burned for " + burned);
            beside.discard();
            range.done(helper);
        });
    }

    /** Breaking Change: down in the air lifts, speed is kept, and a shot along the ground only nudges. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void kickbackThrows(GameTestHelper helper) {
        Vec3 falling = Signatures.kick(new Vec3(0.4, -1.5, 0), new Vec3(0, -1, 0), false);
        check(helper, Math.abs(falling.y - OwnTuning.KICK_AIR) < 1e-6 && Math.abs(falling.x - 0.4) < 1e-6, "falling: " + falling);
        Vec3 fast = Signatures.kick(new Vec3(0, 0, 2), new Vec3(0, 0, -1), false);
        check(helper, Math.abs(fast.z - 2) < 1e-6, "speed above the cap was changed: " + fast);
        Vec3 ground = Signatures.kick(Vec3.ZERO, new Vec3(0, 0, -1), true);
        check(helper, Math.abs(ground.z - OwnTuning.KICK_GROUND) < 1e-6 && ground.y == 0, "on the ground: " + ground);
        helper.succeed();
    }

    /** Full Stop: three even shots, a triple one that also hurts the bystander, and a full gun after a kill with it. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void punctuationEndsIt(GameTestHelper helper) {
        Range range = Range.at(helper, new BlockPos(32, 86, -10), 5);
        IronGolem beside = golem(range, 2, 5);
        ItemStack gun = GunBuilds.create("full_stop");
        range.player().setItemInHand(InteractionHand.MAIN_HAND, gun);
        float[] dealt = new float[4];
        for (int i = 0; i < 4; i++) {
            int shot = i;
            helper.runAtTickTime(5 + i * 20, () -> {
                range.reset();
                check(helper, range.fire(), "shot " + shot + " did not fire");
            });
            helper.runAtTickTime(10 + i * 20, () -> dealt[shot] = range.dealt());
        }
        helper.runAtTickTime(75, () -> {
            KillClaude.LOGGER.info("[weapons] full_stop shots: {}", java.util.Arrays.toString(dealt));
            check(helper, near(dealt[0], dealt[1], 1) && near(dealt[2], dealt[1], 1), "plain shots differ");
            check(helper, near(dealt[3], dealt[1], OwnTuning.PUNCTUATION_LAST), "last shot " + dealt[3]);
            check(helper, near(beside.getMaxHealth() - beside.getHealth(), (float) OwnTuning.PUNCTUATION_WAVE, 1), "wave dealt " + (beside.getMaxHealth() - beside.getHealth()));
            range.reset();
            range.target().setHealth(5);
            range.player().setItemInHand(InteractionHand.MAIN_HAND, ArtificeBridge.loadedForTest(gun, 1));
        });
        helper.runAtTickTime(90, () -> check(helper, range.fire(), "killing shot did not fire"));
        helper.runAtTickTime(95, () -> {
            int rounds = ArtificeBridge.magazineCount(range.player().getMainHandItem());
            check(helper, !range.target().isAlive() && rounds == 4, "rounds after the kill: " + rounds);
            beside.discard();
            range.done(helper);
        });
    }

    /** Edge Case: a shot at a wall comes back for the enemy behind the shooter, stronger. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void bankShotFindsEnemy(GameTestHelper helper) {
        Range range = Range.at(helper, new BlockPos(32, 94, -10), -4);
        BlockPos wall = range.base().offset(0, 1, 4);
        BlockPos.betweenClosed(wall.offset(-2, 0, 0), wall.offset(2, 3, 0)).forEach(p -> range.level().setBlock(p, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3));
        range.player().setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create("edge_case"));
        helper.runAtTickTime(5, () -> {
            range.reset();
            check(helper, ArtificeBridge.fireForTest(range.player(), new Vec3(0.2, 0, 1).normalize()), "did not fire");
        });
        helper.runAtTickTime(15, () -> {
            KillClaude.LOGGER.info("[weapons] edge_case off a wall: {}", range.dealt());
            check(helper, range.dealt() >= 14, "dealt " + range.dealt());
            BlockPos.betweenClosed(wall.offset(-2, 0, 0), wall.offset(2, 3, 0)).forEach(p -> range.level().removeBlock(p, false));
            range.done(helper);
        });
    }

    /** Long Context: one shot through three, each hit harder than the one before. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void longContextReadsTheLine(GameTestHelper helper) {
        Range range = Range.at(helper, new BlockPos(32, 102, -10), 4);
        IronGolem second = golem(range, 0, 7), third = golem(range, 0, 10);
        range.player().setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create("long_context"));
        helper.runAtTickTime(5, () -> {
            check(helper, ArtificeBridge.fireForTest(range.player(), new Vec3(0, 0, 1)), "did not fire");
        });
        helper.runAtTickTime(12, () -> {
            float a = range.dealt(), b = second.getMaxHealth() - second.getHealth(), c = third.getMaxHealth() - third.getHealth();
            KillClaude.LOGGER.info("[weapons] long_context line: {} {} {}", a, b, c);
            check(helper, a > 0 && near(b, a, 1 + OwnTuning.LINE_PER_ENEMY) && near(c, a, 1 + 2 * OwnTuning.LINE_PER_ENEMY), "line " + a + " " + b + " " + c);
            second.discard();
            third.discard();
            range.done(helper);
        });
    }

    /** Golems this run put beside a target, so clearing strays leaves them. */
    private static final Set<IronGolem> BYSTANDERS = new java.util.HashSet<>();

    /** Another still target, {@code dx} and {@code dz} blocks from the shooter. */
    private static IronGolem golem(Range range, int dx, int dz) {
        IronGolem golem = EntityType.IRON_GOLEM.create(range.level());
        golem.setNoAi(true);
        Vec3 at = Vec3.atBottomCenterOf(range.base().offset(dx, 1, dz));
        range.level().getEntitiesOfClass(IronGolem.class, net.minecraft.world.phys.AABB.ofSize(at, 2, 3, 2), g -> g != range.target()).forEach(IronGolem::discard);
        golem.moveTo(at.x, at.y, at.z, 180f, 0f);
        range.level().addFreshEntity(golem);
        BYSTANDERS.add(golem);
        return golem;
    }

    /** The shrine never comes back empty-handed: the only gun of a rarity goes one up, and benched guns never appear. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void rerollStaysInPool(GameTestHelper helper) {
        RandomSource random = RandomSource.create(3);
        for (GunBuild offered : GunBuilds.all()) {
            for (int i = 0; i < 20; i++) {
                GunBuild got = WeaponLoot.reroll(GunBuilds.create(offered), 1 + i % 4, random);
                check(helper, GunBuilds.pool().contains(got) && !got.id().equals(offered.id()), offered.id() + " became " + got.id());
                check(helper, got.tier().ordinal() >= offered.tier().ordinal(), offered.id() + " went down to " + got.id());
            }
        }
        helper.succeed();
    }

    /** The Pacer feeds gun users who are short, leaves everyone else alone, and rescues one who is nearly out without a kill. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void pacerSuppliesAmmo(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(0, 110, -10));
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 0f);
        player.hasChangedDimension();
        IronGolem enemy = EntityType.IRON_GOLEM.create(level); // only its position is used
        enemy.moveTo(Vec3.atBottomCenterOf(base.offset(0, 1, 3)));

        check(helper, killsForBullets(player, enemy, 40) == 0, "bullets for a player with no gun");
        ItemStack gun = GunKit.starterGun(GunTuning.BLACKPOWDER_REVOLVER);
        player.getInventory().add(gun);
        GunKit.bullets(GunTuning.STARTING_BULLETS).forEach(player.getInventory()::add);
        check(helper, GunKit.rounds(player) == GunTuning.STARTING_BULLETS + 6, "rounds " + GunKit.rounds(player));
        check(helper, killsForBullets(player, enemy, 40) == 0, "bullets for a full bag");
        player.getInventory().clearOrCountMatchingItems(GunKit::isBullet, -1, player.inventoryMenu.getCraftSlots());
        int dropped = killsForBullets(player, enemy, 40);
        KillClaude.LOGGER.info("[weapons] pacer: {} bullets from 40 kills with 6 rounds left", dropped);
        check(helper, dropped >= 40 * 4, "only " + dropped + " bullets from 40 kills"); // a Token takes about four with misses

        com.killclaude.director.Pacer pacer = new com.killclaude.director.Pacer(1);
        for (int i = 0; i < 100; i++) pacer.tick(List.of(player));
        check(helper, takeBullets(level, base) == 0, "a rescue with six rounds loaded");
        player.getInventory().clearContent();
        player.getInventory().add(ArtificeBridge.loadedForTest(GunKit.starterGun(GunTuning.BLACKPOWDER_REVOLVER), 0));
        for (int i = 0; i < 200; i++) pacer.tick(List.of(player));
        int rescue = takeBullets(level, base);
        check(helper, rescue == 24, "rescue gave " + rescue);
        leave(player);
        helper.succeed();
    }

    private static int killsForBullets(ServerPlayer player, LivingEntity enemy, int kills) {
        com.killclaude.director.Pacer pacer = new com.killclaude.director.Pacer(7);
        for (int i = 0; i < kills; i++) pacer.killed(player, enemy);
        return takeBullets(player.serverLevel(), player.blockPosition());
    }

    /** Counts and removes the bullets lying around here. */
    private static int takeBullets(ServerLevel level, BlockPos at) {
        int count = 0;
        for (var item : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(at).inflate(5))) {
            if (GunKit.isBullet(item.getItem())) count += item.getItem().getCount();
            item.discard();
        }
        return count;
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
