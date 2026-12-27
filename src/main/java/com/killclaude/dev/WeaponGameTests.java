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
import com.killclaude.combat.gun.GunBuilds.Tier;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.gun.GunTuning;
import com.killclaude.combat.gun.OwnModifiers;
import com.killclaude.combat.gun.OwnTuning;
import com.killclaude.combat.loot.RerollShrine;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.combat.loot.WeaponLootModule;
import com.killclaude.director.LootRolls;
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
            IronGolem golem = EntityType.IRON_GOLEM.create(level);
            golem.setNoAi(true);
            golem.moveTo(spot.x, spot.y, spot.z, 180f, 0f);
            level.addFreshEntity(golem);
            return new Range(level, base, player, golem, spot);
        }

        void reset() {
            // A failed run never reaches done(), and its target is saved with the test world, on this very spot.
            level.getEntitiesOfClass(IronGolem.class, target.getBoundingBox().inflate(3), other -> other != target).forEach(IronGolem::discard);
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
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 1000)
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
        ItemStack gun = GunBuilds.create("full_stop"); // 4 rounds: x2, x1, x1, x3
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
                seen.add(WeaponLoot.pick(null, tier, random, WeaponLoot.SUPPLIES).id());
            }
            KillClaude.LOGGER.info("[weapons] loot tier {}: {} {}", tier, counts, kinds);
            if (tier == 3) check(helper, !counts.containsKey(Tier.COMMON), "a Common weapon at loot tier 3");
        }
        for (WeaponLoot.Entry entry : WeaponLoot.all()) {
            check(helper, !entry.stack().get().isEmpty(), entry.id() + " makes no stack");
            check(helper, seen.contains(entry.id()), entry.id() + " never drops");
        }

        ServerPlayer player = fakePlayer(helper.getLevel());
        player.getInventory().add(GunBuilds.create("hello_world"));
        player.getInventory().add(new ItemStack(com.killclaude.combat.spell.SpellModule.EMBER_WAND.get()));
        int gunsWithAmmo = 0;
        for (int i = 0; i < 1500; i++) {
            String id = WeaponLoot.pick(player, 1, random, WeaponLoot.WEAPONS).id();
            check(helper, !id.equals("hello_world") && !id.equals("ember_wand"), "offered " + id + " twice");
            List<ItemStack> shrine = LootRolls.roll(player, LootRolls.Source.SHRINE, 1, i);
            check(helper, shrine.size() == 1 && GunBuilds.isBuild(shrine.get(0)), "shrine source gave " + shrine);
            List<ItemStack> chest = LootRolls.roll(player, LootRolls.Source.BIG_CHEST, 1, i);
            check(helper, !chest.isEmpty(), "empty big chest");
            Tier found = WeaponLoot.tierOf(LootRolls.roll(player, LootRolls.Source.FIRST_CHEST, 1, i).get(0));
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
        player.getInventory().add(ArtificeBridge.emptyForTest(GunKit.starterGun(GunTuning.BLACKPOWDER_REVOLVER)));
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
