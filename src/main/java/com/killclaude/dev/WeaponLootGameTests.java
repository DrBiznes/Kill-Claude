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
import com.killclaude.combat.loot.LootTuning;
import com.killclaude.combat.loot.WeaponShrine;
import com.killclaude.combat.loot.WeaponVersions;
import com.killclaude.run.kits.StartingSet;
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

/** What weapon chests, the weapon shrine and the Pacer hand out (docs/m1b/arsenal.md §12, docs/TIERS.md). */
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
        // As deep in a run as the odds get, whatever run another test has going.
        LootOdds.onLayer(LootOdds.LEGENDARY_BY_LAYER.length, () -> {
            carriedLootRollsAtDepth(helper);
            return null;
        });
    }

    private static void carriedLootRollsAtDepth(GameTestHelper helper) {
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

        // Weapons are in the weapon chest and nowhere else, two of them, and what is thrown or read out is in none (james, 2026-12-30).
        for (int i = 0; i < 1000; i++) {
            for (LootRolls.Source source : new LootRolls.Source[] {LootRolls.Source.SMALL_CHEST, LootRolls.Source.LARGE_CHEST, LootRolls.Source.GOLDEN_CHEST}) {
                for (ItemStack stack : LootRolls.roll(player, source, 1, i)) {
                    com.killclaude.items.ItemKind kind = com.killclaude.items.ItemKind.of(stack);
                    check(helper, !stack.is(ItemModule.PATCH.get()) && !WeaponLoot.isWeapon(stack) && kind != com.killclaude.items.ItemKind.AMMO && kind != com.killclaude.items.ItemKind.UTILITY
                            && !(stack.getItem() instanceof com.killclaude.combat.thrown.GrenadeItem) && !(stack.getItem() instanceof com.killclaude.combat.spell.SpellItems.ScrollItem), source + " gave " + stack);
                }
            }
            List<ItemStack> weapons = LootRolls.roll(player, LootRolls.Source.WEAPON_CHEST, 1, i).stream().filter(WeaponLoot::isWeapon).toList();
            check(helper, weapons.size() == 2 && !ItemStack.isSameItemSameComponents(weapons.get(0), weapons.get(1)), "a weapon chest gave " + weapons);
            for (ItemStack weapon : weapons) check(helper, com.killclaude.items.ItemKind.of(weapon) == com.killclaude.items.ItemKind.WEAPON, "a weapon chest gave the book " + weapon);
        }
        // On the first layer an ordinary weapon chest is hardly a way to a Rare: about 5 in 100 of its weapons, against 20 later on.
        int[] rare = new int[2];
        for (int layer : new int[] {1, 3}) {
            for (int i = 0; i < 1000; i++) {
                int seed = i;
                for (ItemStack stack : com.killclaude.director.LootOdds.onLayer(layer, () -> LootRolls.roll(player, LootRolls.Source.WEAPON_CHEST, 1, 5000 + seed))) {
                    if (WeaponLoot.isWeapon(stack) && ItemTiers.of(stack).ordinal() >= Tier.RARE.ordinal()) rare[layer == 1 ? 0 : 1]++;
                }
            }
        }
        check(helper, rare[0] < 300 && rare[1] > 2 * rare[0], "Rare weapons in 1000 weapon chests on layer 1: " + rare[0] + ", on layer 3: " + rare[1]);
        // What each rarity of the chest promises, on every layer, and how often each stands there.
        for (int layer = 1; layer <= 3; layer++) {
            for (int i = 0; i < 300; i++) {
                int seed = 9000 + i;
                for (LootRolls.Source source : new LootRolls.Source[] {LootRolls.Source.WEAPON_CHEST, LootRolls.Source.WEAPON_CHEST_RARE, LootRolls.Source.WEAPON_CHEST_RED}) {
                    List<Tier> tiers = com.killclaude.director.LootOdds.onLayer(layer, () -> LootRolls.roll(player, source, 1, seed)).stream().filter(WeaponLoot::isWeapon).map(ItemTiers::of).toList();
                    long red = tiers.stream().filter(t -> t == Tier.LEGENDARY).count();
                    boolean right = tiers.size() == 2 && !tiers.contains(Tier.COMMON) && red == (source == LootRolls.Source.WEAPON_CHEST_RED ? 1 : 0)
                            && (source != LootRolls.Source.WEAPON_CHEST_RARE || tiers.contains(Tier.RARE));
                    check(helper, right, source + " on layer " + layer + " gave " + tiers);
                }
            }
            Map<com.killclaude.rooms.chest.ChestKind, Integer> stands = new EnumMap<>(com.killclaude.rooms.chest.ChestKind.class);
            for (int i = 0; i < 1000; i++) stands.merge(com.killclaude.director.Economy.weaponChest((i + 0.5) / 1000, layer, 0), 1, Integer::sum);
            int[] want = {new int[] {5, 30, 90}[layer - 1], new int[] {75, 220, 310}[layer - 1]};
            check(helper, stands.get(com.killclaude.rooms.chest.ChestKind.WEAPON_RED) == want[0] && stands.get(com.killclaude.rooms.chest.ChestKind.WEAPON_RARE) == want[1], "weapon chests on layer " + layer + ": " + stands);
        }
        leave(player);
        helper.succeed();
    }

    /** Rarity follows the tier table, everything can drop, nothing you carry is offered, and chests give guns with bullets. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void weaponLootRolls(GameTestHelper helper) {
        // As deep in a run as the odds get, whatever run another test has going.
        LootOdds.onLayer(LootOdds.LEGENDARY_BY_LAYER.length, () -> {
            weaponLootRollsAtDepth(helper);
            return null;
        });
    }

    private static void weaponLootRollsAtDepth(GameTestHelper helper) {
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
            List<ItemStack> golden = LootRolls.roll(player, LootRolls.Source.WEAPON_CHEST, 1, i);
            if (GunKit.isGun(golden.get(0))) {
                check(helper, golden.get(1).is(GunKit.bullets(1).get(0).getItem()), "a gun without bullets: " + golden);
                gunsWithAmmo++;
            }
        }
        check(helper, gunsWithAmmo > 0, "no guns in 1500 weapon chests");
        leave(player);
        helper.succeed();
    }

    /** The gamble refuses a starter and an empty purse, otherwise swaps a weapon for another of its tier or one higher. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 140)
    public static void shrineGambles(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(0, 102, -10));
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 0f);
        player.hasChangedDimension();
        BlockPos shrine = base.offset(0, 1, 2), plate = shrine.east();
        level.setBlock(shrine, WeaponLootModule.SHRINE_BOX.get().defaultBlockState(), 3);
        level.setBlock(plate, WeaponLootModule.GAMBLE_PLATE.get().defaultBlockState(), 3);

        for (StartingSet set : StartingSet.values()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, set.startingItems().getFirst());
            check(helper, !WeaponShrine.gamble(player, shrine), "took the starting weapon of " + set);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.BREAD));
        check(helper, !WeaponShrine.gamble(player, shrine), "took bread");
        ItemStack offered = new ItemStack(com.killclaude.combat.weapon.KitRegistry.BLADE.get());
        Tier tier = ItemTiers.of(offered);
        player.setItemInHand(InteractionHand.MAIN_HAND, offered);
        int price = WeaponShrine.price(player);
        check(helper, !WeaponShrine.gamble(player, shrine) && !player.getMainHandItem().isEmpty(), "took a weapon for no Tokens");
        com.killclaude.items.Tokens.add(player, price + 3);
        WeaponLootModule.GAMBLE_PLATE.get().click(player, plate);
        check(helper, player.getMainHandItem().isEmpty(), "the plate did not take the Blade");
        check(helper, com.killclaude.items.Tokens.balance(player) == 3, "Tokens left " + com.killclaude.items.Tokens.balance(player));
        check(helper, WeaponShrine.price(player) > price, "the price did not rise");
        check(helper, level.getBlockState(shrine).getValue(WeaponShrine.BoxBlock.OPEN), "the box stayed shut");
        helper.runAtTickTime(20, () -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create("hot_path"));
            check(helper, !WeaponShrine.gamble(player, shrine), "took a second weapon while busy");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        });
        helper.runAtTickTime(LootTuning.GAMBLE_TICKS + 15, () -> {
            ItemStack got = player.getMainHandItem();
            check(helper, WeaponLoot.canReroll(got) && !WeaponLoot.idOf(got).equals("blade"), "it gave " + got);
            check(helper, ItemTiers.of(got).ordinal() >= tier.ordinal(), "a " + ItemTiers.of(got) + " for a " + tier);
            check(helper, GunKit.isGun(got) == (GunKit.rounds(player) > GunKit.magazineCapacity(got)), "a gun without bullets, or bullets without a gun: " + got);
            check(helper, !level.getBlockState(shrine).getValue(WeaponShrine.BoxBlock.OPEN), "the box stayed open");
            level.removeBlock(shrine, false);
            level.removeBlock(plate, false);
            leave(player);
            helper.succeed();
        });
    }

    /** What is found on the third layer is version 3 and says so. The shrine brings an old weapon, a starting one too, up to that, once. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void shrineUpdates(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(0, 118, -10));
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 0f);
        player.hasChangedDimension();
        BlockPos shrine = base.offset(0, 1, 2), plate = shrine.offset(-1, -1, 0);
        level.setBlock(shrine, WeaponLootModule.SHRINE_BOX.get().defaultBlockState(), 3);
        level.setBlock(plate, WeaponLootModule.UPDATE_PLATE.get().defaultBlockState(), 3);
        ItemStack mine = GunKit.starterGun(GunTuning.BLACKPOWDER_REVOLVER);
        String name = mine.getHoverName().getString();
        player.setItemInHand(InteractionHand.MAIN_HAND, mine);
        com.killclaude.items.Tokens.add(player, 500);
        check(helper, !WeaponShrine.update(player, shrine), "an update on the first layer");
        // The layer is the same for every test that runs beside this one, so it is put back before the tick is over.
        try {
            WeaponShrine.newLayer(3, null);
            ItemStack found = LootRolls.one(player, LootRolls.Kind.WEAPON, 1, 5);
            check(helper, WeaponVersions.of(found) == 3 && found.getHoverName().getString().endsWith("v3"), "found on layer 3: " + found.getHoverName().getString());
            check(helper, ItemTiers.of(found) != null && WeaponLoot.isWeapon(found), "it is no weapon any more");
            int price = WeaponShrine.updatePrice(3, 1);
            check(helper, price == 2 * WeaponShrine.updatePrice(3, 2) && price > 0, "two versions cost " + price);
            WeaponLootModule.UPDATE_PLATE.get().click(player, plate);
            check(helper, player.getMainHandItem().isEmpty() && com.killclaude.items.Tokens.balance(player) == 500 - price, "Tokens left " + com.killclaude.items.Tokens.balance(player));
        } finally {
            WeaponShrine.newLayer(1, null);
        }
        helper.runAtTickTime(LootTuning.UPDATE_TICKS + 15, () -> {
            ItemStack got = player.getMainHandItem();
            check(helper, WeaponVersions.of(got) == 3 && GunKit.isStarter(got) && got.getHoverName().getString().equals(name + " v3"), "it came back as " + got.getHoverName().getString());
            check(helper, WeaponVersions.set(got.copy(), 4).getHoverName().getString().equals(name + " v4"), "the versions pile up in its name");
            check(helper, WeaponVersions.set(got.copy(), 1).getHoverName().getString().equals(name), "its own name is lost");
            level.removeBlock(shrine, false);
            level.removeBlock(plate, false);
            leave(player);
            helper.succeed();
        });
    }

    /** A version hits as much harder as it says, whether the weapon is in the hand or was put away while its shot flew. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void versionsHitHarder(GameTestHelper helper) {
        ServerPlayer player = fakePlayer(helper.getLevel());
        ItemStack wand = new ItemStack(com.killclaude.combat.spell.SpellModule.EMBER_WAND.get()), blade = new ItemStack(com.killclaude.combat.weapon.KitRegistry.BLADE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, WeaponVersions.set(blade, 3));
        player.getInventory().setItem(9, WeaponVersions.set(wand, 2));
        var spell = com.killclaude.combat.spell.SpellModule.EMBER_WAND.getId();
        check(helper, near(power(player, com.killclaude.KcIds.ATK_BLADE_COMBO, null), 1 + 2 * LootTuning.VERSION_DAMAGE), "the Blade");
        check(helper, near(power(player, spell, null), 1 + LootTuning.VERSION_DAMAGE), "a wand in the pack");
        check(helper, near(power(player, com.killclaude.KcIds.id("autocomplete"), null), 1), "a passive");
        check(helper, near(power(player, com.killclaude.KcIds.id("anything"), WeaponVersions.set(GunBuilds.create("live_wire"), 4)), 1 + 3 * LootTuning.VERSION_DAMAGE), "a gun");
        leave(player);
        helper.succeed();
    }

    private static double power(ServerPlayer player, net.minecraft.resources.ResourceLocation source, ItemStack weapon) {
        return WeaponVersions.power(com.killclaude.combat.DamageEvent.of(player, player, source, com.killclaude.combat.DamageEvent.Kind.MELEE, 1).weapon(weapon));
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < 1e-6;
    }

    /** The shrine never comes back empty-handed: the only weapon of a tier goes one up, and books never appear. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void gambleStaysInPool(GameTestHelper helper) {
        RandomSource random = RandomSource.create(3);
        Set<WeaponLoot.Kind> kinds = new HashSet<>();
        for (GunBuild offered : GunBuilds.all()) {
            for (int i = 0; i < 20; i++) {
                WeaponLoot.Entry got = WeaponLoot.reroll(null, GunBuilds.create(offered), 1 + i % 4, random);
                check(helper, WeaponLoot.all().contains(got) && got.kind() != WeaponLoot.Kind.BOOK && !got.id().equals(offered.id()), offered.id() + " became " + got.id());
                check(helper, got.tier().ordinal() >= offered.tier().ordinal(), offered.id() + " went down to " + got.id());
                kinds.add(got.kind());
            }
        }
        check(helper, kinds.containsAll(Set.of(WeaponLoot.Kind.GUN, WeaponLoot.Kind.MELEE_THROWN, WeaponLoot.Kind.WAND)), "it only gives " + kinds);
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
        // Well stocked: the Revolver kit's one stack is less than that since 0.2.3, so its owner sees ammo drops from the start.
        GunKit.bullets(com.killclaude.director.Pacer.WELL_STOCKED).forEach(player.getInventory()::add);
        check(helper, GunKit.rounds(player) == com.killclaude.director.Pacer.WELL_STOCKED + 6, "rounds " + GunKit.rounds(player));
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
