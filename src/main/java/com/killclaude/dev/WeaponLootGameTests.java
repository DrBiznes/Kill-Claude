package com.killclaude.dev;

import static com.killclaude.dev.TestKit.arena;
import static com.killclaude.dev.TestKit.check;
import static com.killclaude.dev.TestKit.fakePlayer;
import static com.killclaude.dev.TestKit.floor;
import static com.killclaude.dev.TestKit.leave;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.GunBuilds.GunBuild;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.gun.GunTuning;
import com.killclaude.combat.loot.RerollShrine;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.combat.loot.WeaponLootModule;
import com.killclaude.director.LootOdds;
import com.killclaude.director.LootRolls;
import com.killclaude.items.ItemModule;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.Passive;
import com.killclaude.items.Tier;
import com.killclaude.items.Tokens;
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

/** What weapon chests, the Reroll Shrine and the Pacer hand out (docs/m1b/arsenal.md §12, docs/TIERS.md). */
@GameTestHolder(KillClaude.MODID)
public final class WeaponLootGameTests {
    private WeaponLootGameTests() {}

    private static final String BATCH = "weapons";

    private static void checkShares(GameTestHelper helper, String what, Map<Tier, Integer> counts, int rolls, double[] odds) {
        for (Tier tier : Tier.values()) {
            double share = 100.0 * counts.getOrDefault(tier, 0) / rolls;
            check(helper, Math.abs(share - odds[tier.ordinal()]) < 3, what + ": " + tier + " came up " + share + "%, not " + odds[tier.ordinal()]);
        }
    }

    /** Passives roll their tier first, everything that drops has the tier it should, and nobody is offered what they can't use. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void carriedLootRolls(GameTestHelper helper) {
        for (LootRolls.Kind kind : new LootRolls.Kind[] {LootRolls.Kind.ITEM}) {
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
            check(helper, chest.size() == 3 && chest.get(0).getItem() instanceof com.killclaude.items.PassiveItem move && (move.passive().move() != null || move.passive() == com.killclaude.items.Passive.TAIL_CALL), "nothing to choose from, or no move, in the big chest: " + chest);
            check(helper, ItemTiers.of(chest.get(1)).ordinal() >= Tier.RARE.ordinal() && ItemTiers.of(chest.get(2)).ordinal() >= Tier.RARE.ordinal(), "the big chest offers little: " + chest);
            List<ItemStack> golden = LootRolls.roll(player, LootRolls.Source.GOLDEN_CHEST, 1, i);
            Tier found = ItemTiers.of(LootRolls.roll(player, LootRolls.Source.FIRST_CHEST, 1, i).get(0));
            check(helper, found.ordinal() >= Tier.RARE.ordinal(), "the first chest gave a " + found);
            if (GunKit.isGun(golden.get(0))) {
                check(helper, golden.get(1).is(GunKit.bullets(1).get(0).getItem()), "a gun without bullets: " + golden);
                gunsWithAmmo++;
            }
        }
        check(helper, gunsWithAmmo > 0, "no guns in 1500 golden chests");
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
}
