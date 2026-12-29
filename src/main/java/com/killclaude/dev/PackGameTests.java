package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.Stat;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.gun.GunTuning;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.weapon.KitRegistry;
import com.killclaude.director.LootRolls;
import com.killclaude.items.ItemKind;
import com.killclaude.items.ItemModule;
import com.killclaude.items.ItemServer;
import com.killclaude.items.ItemTuning;
import com.killclaude.items.PackRules;
import com.killclaude.items.Passive;
import com.killclaude.run.RunPack;
import com.killclaude.run.kits.StartingSet;
import com.killclaude.world.ArenaSession;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.jetbrains.annotations.Nullable;

/** Item kinds and where they may go ({@link PackRules}): every way in, with an empty and a full inventory, and nothing lost. */
@GameTestHolder(KillClaude.MODID)
public final class PackGameTests {
    private PackGameTests() {}

    private static final int OFFHAND = Inventory.SLOT_OFFHAND;
    /** A menu slot of the player's own inventory screen: the pack counts the same, the hotbar comes after it. */
    private static final int MENU_HOTBAR = 36, MENU_OFFHAND = 45;
    /** Ours that have no rule on purpose. The golden things go back to their plinth, never into a pack. */
    private static final Set<String> NO_KIND = Set.of("token_coin", "letter", "golden_spoon", "golden_duck", "golden_crown", "golden_trophy", "golden_teapot");

    /** An item without a kind can lie anywhere, which is rarely what its maker meant. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "pack")
    public static void everyItemHasAKind(GameTestHelper helper) {
        List<String> without = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            var id = BuiltInRegistries.ITEM.getKey(item);
            if (!id.getNamespace().equals(KillClaude.MODID) || item instanceof BlockItem || NO_KIND.contains(id.getPath())) continue;
            if (ItemKind.of(new ItemStack(item)) == ItemKind.OTHER) without.add(id.getPath());
        }
        TestKit.check(helper, without.isEmpty(), "no ItemKind: " + without + ". Implement ItemKind.Kinded");
        kind(helper, GunKit.gun(GunTuning.BLACKPOWDER_REVOLVER), ItemKind.WEAPON);
        kind(helper, new ItemStack(KitRegistry.BLADE.get()), ItemKind.WEAPON);
        kind(helper, bullets(1), ItemKind.AMMO);
        kind(helper, new ItemStack(Items.BREAD), ItemKind.CONSUMABLE);
        kind(helper, new ItemStack(Items.RED_WOOL), ItemKind.OTHER);
        helper.succeed();
    }

    private static void kind(GameTestHelper helper, ItemStack stack, ItemKind kind) {
        TestKit.check(helper, ItemKind.of(stack) == kind, stack + " is " + ItemKind.of(stack) + ", expected " + kind);
    }

    /** What comes in lands by kind, and what has no slot left stays outside, whole. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "pack")
    public static void comesInByKind(GameTestHelper helper) {
        with(helper, player -> {
            Inventory inv = player.getInventory();
            for (ItemStack stack : List.of(passive(Passive.HEADROOM, 3), bullets(20), new ItemStack(ItemModule.HEART_PIECE.get()))) {
                inv.clearContent();
                inv.add(stack.copy());
                inv.placeItemBackInInventory(stack.copy());
                check(helper, hands(inv) == 0 && count(inv, stack) == 2 * stack.getCount(), stack + " did not go to the pack");

                // Nine free slots on the hotbar and none in the pack.
                inv.clearContent();
                for (int i = 9; i < 36; i++) inv.setItem(i, new ItemStack(Items.STICK, 64));
                ItemStack left = stack.copy();
                check(helper, !inv.add(left) && left.getCount() == stack.getCount(), stack + " went into a full pack");
                ItemEntity lying = new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), stack.copy());
                lying.setNoPickUpDelay();
                lying.playerTouch(player);
                check(helper, lying.isAlive() && lying.getItem().getCount() == stack.getCount() && hands(inv) == 0, stack + " was picked up into a full pack");
            }
            inv.clearContent();
            inv.add(new ItemStack(SpellModule.SPARK_WAND.get()));
            inv.add(new ItemStack(Items.BREAD));
            inv.add(new ItemStack(ItemModule.HOOKSHOT.get()));
            check(helper, hands(inv) == 3, "a weapon, food and a tool belong on the hotbar");

            // Nine things on the hotbar and nothing in the pack: what is used from the hand waits outside.
            for (ItemStack stack : List.of(new ItemStack(SpellModule.SPARK_WAND.get()), GunKit.gun(GunTuning.MUSKET), new ItemStack(Items.BREAD, 3), new ItemStack(ItemModule.HOOKSHOT.get()))) {
                inv.clearContent();
                for (int i = 0; i < 9; i++) inv.setItem(i, new ItemStack(KitRegistry.BLADE.get()));
                ItemStack left = stack.copy();
                check(helper, !inv.add(left) && left.getCount() == stack.getCount() && !PackRules.hasRoom(inv, stack), stack + " went into the pack");
                check(helper, inv.add(passive(Passive.HEADROOM, 1)) && inv.add(bullets(5)), "a full hotbar keeps items or ammo out of the pack");
            }
        });
    }

    /** Every click there is, from the pack to each hand slot and back. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "pack")
    public static void clicksKeepToTheRule(GameTestHelper helper) {
        with(helper, player -> {
            for (boolean full : new boolean[] {false, true}) {
                for (ItemStack stack : List.of(passive(Passive.RETRY, 5), bullets(40))) {
                    clicks(helper, player, player.inventoryMenu, null, 9, MENU_HOTBAR, MENU_OFFHAND, stack, full);
                }
            }
            // A weapon only goes to the hands. One that lies in the pack from before can be fetched.
            Inventory inv = player.getInventory();
            inv.clearContent();
            ItemStack wand = new ItemStack(SpellModule.SPARK_WAND.get());
            inv.setItem(9, wand.copy());
            player.inventoryMenu.clicked(9, 4, ClickType.SWAP, player);
            check(helper, inv.getItem(4).is(wand.getItem()), "the number key did not bring a wand to the hotbar");
            player.inventoryMenu.clicked(MENU_HOTBAR + 4, 0, ClickType.QUICK_MOVE, player);
            check(helper, inv.getItem(4).is(wand.getItem()) || hands(inv) == 1, "shift-click brought a wand to the pack");
            inv.clearContent();
            inv.setItem(4, wand.copy());
            player.inventoryMenu.clicked(9, 4, ClickType.SWAP, player);
            check(helper, inv.getItem(9).isEmpty(), "the number key brought a wand to the pack");
            player.inventoryMenu.clicked(MENU_HOTBAR + 4, 0, ClickType.PICKUP, player);
            player.inventoryMenu.clicked(9, 0, ClickType.PICKUP, player);
            check(helper, inv.getItem(9).isEmpty() && player.inventoryMenu.getCarried().is(wand.getItem()), "a click put a wand in the pack");
            player.inventoryMenu.setCarried(ItemStack.EMPTY);
        });
    }

    /** A wool is carried in the off hand and nowhere else, and nothing else goes there. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "pack")
    public static void woolKeepsTheOffHand(GameTestHelper helper) {
        with(helper, player -> {
            Inventory inv = player.getInventory();
            inv.clearContent();
            inv.add(new ItemStack(Items.RED_WOOL));
            check(helper, inv.getItem(OFFHAND).is(Items.RED_WOOL) && inv.countItem(Items.RED_WOOL) == 1, "a wool did not go to the off hand");
            ItemStack second = new ItemStack(Items.BLUE_WOOL);
            check(helper, !inv.add(second) && second.getCount() == 1 && !PackRules.hasRoom(inv, second), "a second wool found room beside the first");
            player.inventoryMenu.clicked(MENU_OFFHAND, 0, ClickType.PICKUP, player);
            player.inventoryMenu.clicked(9, 0, ClickType.PICKUP, player);
            player.inventoryMenu.clicked(MENU_HOTBAR + 2, 0, ClickType.PICKUP, player);
            check(helper, inv.getItem(9).isEmpty() && inv.getItem(2).isEmpty(), "a click put a wool in the pack or on the hotbar");
            player.inventoryMenu.clicked(MENU_OFFHAND, 0, ClickType.PICKUP, player);
            check(helper, inv.getItem(OFFHAND).is(Items.RED_WOOL), "the wool did not go back to the off hand");
            ItemStack wand = new ItemStack(SpellModule.SPARK_WAND.get());
            inv.setItem(4, wand.copy());
            player.inventoryMenu.clicked(MENU_HOTBAR + 4, OFFHAND, ClickType.SWAP, player);
            player.inventoryMenu.clicked(10, OFFHAND, ClickType.SWAP, player);
            check(helper, inv.getItem(4).is(wand.getItem()) && inv.getItem(10).isEmpty() && inv.getItem(OFFHAND).is(Items.RED_WOOL), "F over a slot took the wool out of the off hand");
            inv.setItem(OFFHAND, ItemStack.EMPTY);
            player.inventoryMenu.clicked(MENU_HOTBAR + 4, OFFHAND, ClickType.SWAP, player);
            player.inventoryMenu.clicked(MENU_HOTBAR + 4, 0, ClickType.PICKUP, player);
            player.inventoryMenu.clicked(MENU_OFFHAND, 0, ClickType.PICKUP, player);
            check(helper, inv.getItem(OFFHAND).isEmpty(), "a wand went to the off hand");
            player.inventoryMenu.setCarried(ItemStack.EMPTY);
            // From before the rule: bread in the off hand, the wool in the pack.
            inv.clearContent();
            inv.setItem(OFFHAND, new ItemStack(Items.BREAD));
            inv.setItem(9, new ItemStack(Items.RED_WOOL));
            PackRules.tidy(player);
            check(helper, inv.getItem(OFFHAND).is(Items.RED_WOOL) && inv.getItem(9).isEmpty() && inv.countItem(Items.BREAD) == 1 && hands(inv) == 2, "an old pack was not put right");
        });
    }

    /** The same out of a chest screen, whose slots count differently. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "pack")
    public static void chestScreenKeepsToTheRule(GameTestHelper helper) {
        with(helper, player -> {
            Inventory inv = player.getInventory();
            SimpleContainer chest = new SimpleContainer(27);
            ChestMenu menu = ChestMenu.threeRows(1, inv, chest);
            ItemStack stack = passive(Passive.RETRY, 5);
            for (boolean full : new boolean[] {false, true}) {
                clicks(helper, player, menu, chest, 27, 54, -1, stack, full);
                inv.clearContent();
                if (full) for (int i = 9; i < 36; i++) inv.setItem(i, new ItemStack(Items.STICK, 64));
                chest.clearContent();
                chest.setItem(0, stack.copy());
                menu.clicked(0, 0, ClickType.QUICK_MOVE, player);
                menu.clicked(0, 2, ClickType.SWAP, player);
                check(helper, hands(inv) == 0 && count(inv, stack) + chest.getItem(0).getCount() == 5, "a chest gave a passive to the hotbar, or lost it");
                check(helper, chest.getItem(0).isEmpty() != full, "shift-click out of a chest, pack full: " + full);
            }
        });
    }

    private static void clicks(GameTestHelper helper, ServerPlayer player, AbstractContainerMenu menu, @Nullable SimpleContainer chest, int from, int hotbar, int offhand, ItemStack stack, boolean full) {
        Inventory inv = player.getInventory();
        List<Runnable> ways = new ArrayList<>();
        ways.add(() -> menu.clicked(from, 0, ClickType.QUICK_MOVE, player));
        ways.add(() -> menu.clicked(from, 3, ClickType.SWAP, player));
        ways.add(() -> menu.clicked(from, OFFHAND, ClickType.SWAP, player));
        ways.add(() -> { // onto one slot
            menu.clicked(from, 0, ClickType.PICKUP, player);
            menu.clicked(hotbar + 3, 0, ClickType.PICKUP, player);
        });
        ways.add(() -> { // dragged over three
            menu.clicked(from, 0, ClickType.PICKUP, player);
            menu.clicked(-999, AbstractContainerMenu.getQuickcraftMask(0, 0), ClickType.QUICK_CRAFT, player);
            for (int i = 0; i < 3; i++) menu.clicked(hotbar + i, AbstractContainerMenu.getQuickcraftMask(1, 0), ClickType.QUICK_CRAFT, player);
            menu.clicked(-999, AbstractContainerMenu.getQuickcraftMask(2, 0), ClickType.QUICK_CRAFT, player);
        });
        ways.add(() -> menu.clicked(hotbar + 3, 0, ClickType.SWAP, player)); // a hotbar key over the hotbar
        if (offhand >= 0) ways.add(() -> {
            menu.clicked(from, 0, ClickType.PICKUP, player);
            menu.clicked(offhand, 0, ClickType.PICKUP, player);
        });
        for (int way = 0; way < ways.size(); way++) {
            inv.clearContent();
            menu.setCarried(ItemStack.EMPTY);
            if (chest != null) chest.clearContent();
            if (full) for (int i = 0; i < 36; i++) inv.setItem(i, new ItemStack(Items.BREAD, 64));
            inv.setItem(9, stack.copy());
            int bread = count(inv, new ItemStack(Items.BREAD));
            ways.get(way).run();
            ItemStack carried = menu.getCarried();
            String what = stack + ", way " + way + (full ? ", full inventory" : ", empty inventory");
            for (int i = 0; i < 9; i++) check(helper, !inv.getItem(i).is(stack.getItem()), what + ": it is on the hotbar");
            check(helper, !inv.getItem(OFFHAND).is(stack.getItem()), what + ": it is in the offhand");
            check(helper, count(inv, stack) + (chest == null ? 0 : chest.countItem(stack.getItem())) + (carried.is(stack.getItem()) ? carried.getCount() : 0) == stack.getCount(), what + ": some of it is gone");
            check(helper, count(inv, new ItemStack(Items.BREAD)) + (carried.is(Items.BREAD) ? carried.getCount() : 0) == bread, what + ": bread is gone");
        }
        menu.setCarried(ItemStack.EMPTY);
    }

    /** A pack from before the rule, given back slot by slot, is put right without losing anything, even with no room. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "pack")
    public static void oldPackIsTidied(GameTestHelper helper) {
        with(helper, player -> {
            Inventory inv = player.getInventory();
            ItemStack ring = passive(Passive.CHECKSUM_RING, 2);
            inv.setItem(0, new ItemStack(KitRegistry.BLADE.get()));
            inv.setItem(2, ring.copy());
            inv.setItem(5, bullets(30));
            inv.setItem(20, bullets(50));
            inv.setItem(OFFHAND, passive(Passive.RETRY, 1));
            RunPack old = RunPack.of(player);
            inv.clearContent();
            old.giveTo(player);
            PackRules.tidy(player);
            check(helper, hands(inv) == 1 && count(inv, ring) == 2 && count(inv, bullets(1)) == 80 && count(inv, passive(Passive.RETRY, 1)) == 1, "an old pack was not put right: " + inv.items);
            RunPack tidy = RunPack.of(player);
            PackRules.tidy(player);
            check(helper, RunPack.of(player).inventory().equals(tidy.inventory()), "a tidy pack was moved again");
            inv.clearContent();
            inv.setItem(12, new ItemStack(KitRegistry.BLADE.get()));
            inv.setItem(30, new ItemStack(Items.BREAD, 7));
            PackRules.tidy(player);
            check(helper, hands(inv) == 2 && count(inv, new ItemStack(Items.BREAD)) == 7, "a weapon and food from an old pack did not come to the hotbar: " + inv.items);

            // Full of food: it changes places. Full of what may not be in the hand either: it stays.
            inv.clearContent();
            for (int i = 0; i < 36; i++) inv.setItem(i, new ItemStack(Items.BREAD, 64));
            inv.setItem(4, ring.copy());
            PackRules.tidy(player);
            check(helper, inv.getItem(4).is(Items.BREAD) && count(inv, ring) == 2 && count(inv, new ItemStack(Items.BREAD)) == 35 * 64, "changing places went wrong");
            for (int i = 9; i < 36; i++) inv.setItem(i, passive(Passive.HEADROOM, 64));
            inv.setItem(4, ring.copy());
            PackRules.tidy(player);
            check(helper, inv.getItem(4).is(ring.getItem()) && inv.getItem(4).getCount() == 2, "an item with no slot left must stay where it is");
        });
    }

    /** Minecraft's armour is not in the game (COMBAT §2.9): nothing gives it, and an old save's turns into rings. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "pack", timeoutTicks = 100)
    public static void noArmour(GameTestHelper helper) {
        with(helper, player -> {
            for (LootRolls.Source source : LootRolls.Source.values()) {
                for (int i = 0; i < 600; i++) for (ItemStack stack : LootRolls.roll(player, source, 1 + i % 3, i)) check(helper, !isArmour(stack), source + " gave " + stack);
            }
            for (LootRolls.Kind kind : LootRolls.Kind.values()) {
                for (int i = 0; i < 600; i++) check(helper, !isArmour(LootRolls.one(null, kind, 1 + i % 3, i)), kind + " gave armour");
            }
            for (StartingSet set : StartingSet.values()) for (ItemStack stack : set.startingItems()) check(helper, !isArmour(stack), set.id() + " starts with " + stack);

            Inventory inv = player.getInventory();

            // A run saved while there was armour: two pieces worn, one in the pack, one ring already there.
            inv.clearContent();
            inv.setItem(36, new ItemStack(Items.CHAINMAIL_BOOTS));
            inv.setItem(39, new ItemStack(Items.IRON_HELMET));
            inv.setItem(12, new ItemStack(Items.IRON_CHESTPLATE));
            inv.setItem(13, passive(Passive.CHECKSUM_RING, 1));
            RunPack old = RunPack.of(player);
            inv.clearContent();
            old.giveTo(player);
            ItemServer.tick(player);
            check(helper, inv.armor.stream().allMatch(ItemStack::isEmpty) && inv.getItem(12).isEmpty(), "armour is still there: " + inv.armor);
            check(helper, inv.getItem(13).getCount() == 4 && count(inv, passive(Passive.CHECKSUM_RING, 1)) == 4, "three pieces did not become three rings: " + inv.items);
            check(helper, Math.abs(Combat.api().stats(player).get(Stat.DAMAGE_REDUCTION) - Passive.CHECKSUM_RING.strength(4) * ItemTuning.CHECKSUM_REDUCTION) < 1e-6, "only the rings may stop damage");
        });
    }

    private static boolean isArmour(ItemStack stack) {
        return stack.getItem() instanceof ArmorItem;
    }

    /** The pack takes 24 stacks of anything, and three more of ammo. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "pack")
    public static void packHasRoom(GameTestHelper helper) {
        with(helper, player -> {
            Inventory inv = player.getInventory();
            ItemStack stick = new ItemStack(Items.STICK, 64);
            inv.clearContent();
            int taken = 0;
            while (inv.add(stick.copy())) taken++;
            check(helper, taken == 9 + 24, "room for " + taken + " stacks, expected " + (9 + 24));
            for (int i = PackRules.AMMO_FROM; i < 36; i++) check(helper, inv.getItem(i).isEmpty(), "an ammo slot took a stick");
            for (int i = 0; i < 3; i++) check(helper, inv.add(bullets(64)), "no ammo slot for stack " + i);
            check(helper, !inv.add(bullets(64)), "a full pack took a fourth stack of ammo");
            // Ammo goes on into the other slots.
            inv.clearContent();
            for (int i = 0; i < 4; i++) inv.add(bullets(64));
            check(helper, inv.getItem(PackRules.AMMO_FROM + 2).getCount() == 64 && inv.getItem(9).getCount() == 64, "ammo does not fill its slots first");
        });
    }

    /** Swap Space opens one row for passives, whatever is in the pack. It is saved, counted, and given back as far as it goes. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "pack")
    public static void swapSpaceAddsRow(GameTestHelper helper) {
        with(helper, player -> {
            Inventory inv = player.getInventory();
            ItemStack stick = new ItemStack(Items.STICK, 64);
            inv.clearContent();
            while (inv.add(stick.copy())) {}
            check(helper, !PackRules.hasRoom(inv, passive(Passive.HEADROOM, 1)) && !player.inventoryMenu.slots.getLast().mayPlace(passive(Passive.HEADROOM, 1)), "room in a row that is not open");
            inv.setItem(9, passive(Passive.SWAP_SPACE, 2));
            check(helper, !PackRules.hasRoom(inv, new ItemStack(Items.BREAD)) && PackRules.hasRoom(inv, bullets(1)), "bread in the row, or no room for ammo");
            List<Passive> nine = List.of(Passive.HEADROOM, Passive.LOW_LATENCY, Passive.FINE_TUNE, Passive.RETRY, Passive.WEBHOOK, Passive.BURN_RATE, Passive.CHECKSUM_RING, Passive.ZERO_SHOT, Passive.BACKPORT);
            for (Passive p : nine) check(helper, inv.add(passive(p, 1)), "no room for " + p);
            check(helper, !PackRules.hasRoom(inv, passive(Passive.SEGFAULT, 1)), "a tenth found room");
            check(helper, inv.add(passive(Passive.HEADROOM, 1)) && count(inv, passive(Passive.HEADROOM, 1)) == 2, "a second copy does not stack in the row");
            ItemServer.tick(player);
            check(helper, ItemServer.count(player, Passive.HEADROOM) == 2, "what is in the row does not work");

            // Itself and the nine, however many copies: ten different ones.
            double more = com.killclaude.combat.Combat.api().stats(player).get(com.killclaude.combat.Stat.DAMAGE) - com.killclaude.combat.Stat.DAMAGE.base;
            check(helper, Math.abs(more - 10 * com.killclaude.items.ItemTuning.SWAP_DAMAGE) < 1e-6, "ten different items are worth " + more);

            RunPack kept = RunPack.of(player);
            inv.clearContent();
            check(helper, inv.isEmpty() && inv.getItem(PackRules.ROW_FROM).isEmpty(), "clearing leaves the row");
            kept.giveTo(player);
            for (Passive p : nine) check(helper, count(inv, passive(p, 1)) == (p == Passive.HEADROOM ? 2 : 1), p + " was not saved");

            // Without Swap Space and with two free slots, two things come back and the rest waits, still there and still working.
            inv.setItem(9, ItemStack.EMPTY);
            inv.setItem(10, ItemStack.EMPTY);
            PackRules.tidy(player);
            check(helper, !inv.getItem(9).isEmpty() && !inv.getItem(10).isEmpty(), "the row gave nothing back");
            for (Passive p : nine) check(helper, count(inv, passive(p, 1)) > 0, p + " was lost");
            check(helper, !PackRules.hasRoom(inv, passive(Passive.SEGFAULT, 1)), "the closed row takes something");

            // Shift-click goes there and back.
            inv.clearContent();
            inv.setItem(9, passive(Passive.SWAP_SPACE, 1));
            inv.setItem(12, passive(Passive.RETRY, 3));
            player.inventoryMenu.clicked(12, 0, ClickType.QUICK_MOVE, player);
            check(helper, inv.getItem(12).isEmpty() && inv.getItem(PackRules.ROW_FROM).getCount() == 3, "shift-click does not reach the row");
            player.inventoryMenu.clicked(player.inventoryMenu.slots.size() - PackRules.ROW, 0, ClickType.QUICK_MOVE, player);
            check(helper, inv.getItem(PackRules.ROW_FROM).isEmpty() && count(inv, passive(Passive.RETRY, 1)) == 3, "shift-click does not come back");
        });
    }

    /** Each starting set: the weapon first, ammo in the pack. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "pack")
    public static void startingSetsAreSorted(GameTestHelper helper) {
        with(helper, player -> {
            Inventory inv = player.getInventory();
            for (StartingSet set : StartingSet.values()) {
                inv.clearContent();
                ArenaSession.giveKit(player, set.startingItems());
                check(helper, ItemKind.of(inv.getItem(0)) == ItemKind.WEAPON, set.id() + " does not start with its weapon in slot 1");
                for (int i = 0; i < 9; i++) check(helper, ItemKind.of(inv.getItem(i)).inHand, set.id() + ": slot " + i + " holds " + inv.getItem(i));
                int bullets = set.startingItems().stream().filter(GunKit::isBullet).mapToInt(ItemStack::getCount).sum();
                check(helper, count(inv, bullets(1)) == bullets, set.id() + " lost bullets");
            }
        });
    }

    // --- helpers --------------------------------------------------------------------------------

    private static ItemStack passive(Passive passive, int count) {
        return new ItemStack(ItemModule.item(passive), count);
    }

    private static ItemStack bullets(int count) {
        return GunKit.bullets(count).getFirst();
    }

    /** Filled slots on the hotbar and in the offhand. */
    private static int hands(Inventory inv) {
        int filled = inv.getItem(OFFHAND).isEmpty() ? 0 : 1;
        for (int i = 0; i < Inventory.getSelectionSize(); i++) if (!inv.getItem(i).isEmpty()) filled++;
        return filled;
    }

    private static int count(Inventory inv, ItemStack like) {
        return inv.countItem(like.getItem());
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) throw new net.minecraft.gametest.framework.GameTestAssertException(message);
    }

    private static void with(GameTestHelper helper, Consumer<ServerPlayer> test) {
        ServerPlayer player = TestKit.fakePlayer(TestKit.arena(helper));
        try {
            player.teleportTo(TestKit.arena(helper), 0.5, 100, 0.5, 0, 0);
            player.setGameMode(GameType.ADVENTURE);
            player.getInventory().clearContent();
            test.accept(player);
        } finally {
            TestKit.leave(player);
        }
        helper.succeed();
    }
}
