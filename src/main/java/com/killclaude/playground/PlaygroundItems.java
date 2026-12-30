package com.killclaude.playground;

import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.gun.GunTuning;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.director.LootRolls;
import com.killclaude.items.ItemModule;
import com.killclaude.items.PackRules;
import com.killclaude.items.Passive;
import com.killclaude.items.Tier;
import com.killclaude.items.PassiveItem;
import com.killclaude.items.RunItems;
import com.killclaude.items.swap.Swaps;
import com.killclaude.items.Tokens;
import com.killclaude.items.tool.Tool;
import com.killclaude.items.tool.ToolServer;
import com.killclaude.world.ArenaSession;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import java.util.function.ToIntFunction;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** {@code /killclaude playground items ...}: the wiring behind the items console. */
public final class PlaygroundItems {
    private PlaygroundItems() {}

    private static List<ItemStack> pair(Passive small, Passive big, int copies) {
        return List.of(new ItemStack(ItemModule.item(small), copies), new ItemStack(ItemModule.item(big)));
    }

    static LiteralArgumentBuilder<CommandSourceStack> branch() {
        return Commands.literal("items")
                .then(give("common", () -> ItemModule.passives(Tier.COMMON)))
                .then(give("uncommon", () -> ItemModule.passives(Tier.UNCOMMON)))
                .then(give("rare", () -> ItemModule.passives(Tier.RARE)))
                .then(give("legendary", () -> ItemModule.passives(Tier.LEGENDARY)))
                .then(give("many", () -> {
                    List<ItemStack> all = ItemModule.passives(Tier.values());
                    all.forEach(stack -> stack.setCount(10));
                    return all;
                }))
                .then(button("healing", player -> {
                    // Two Hotfixes would become one, and keep the better version.
                    player.getInventory().clearOrCountMatchingItems(stack -> stack.is(ItemModule.HOTFIX.get()), -1, player.inventoryMenu.getCraftSlots());
                    return ArenaSession.give(player, List.of(new ItemStack(ItemModule.HOTFIX.get())));
                }))
                .then(give("patch", () -> List.of(new ItemStack(ItemModule.PATCH.get()))))
                .then(give("update", () -> List.of(new ItemStack(ItemModule.UPDATE.get()))))
                .then(give("luck", () -> stacks(1, Passive.LUCKY_SEED)))
                // Three whole builds (docs/COMBAT_AND_ITEMS.md §3a), about what two layers give someone who only finds the right things.
                .then(give("build_bleed", () -> stacks(3, Passive.MEMORY_LEAK, Passive.STACK_TRACE, Passive.LOW_LATENCY, Passive.SEGFAULT, Passive.BUG_REPORT, Passive.LUCKY_SEED)))
                .then(give("build_crit", () -> stacks(3, Passive.HIGH_CONFIDENCE, Passive.POSITIVE_FEEDBACK, Passive.SEGFAULT, Passive.ZERO_SHOT, Passive.LUCKY_SEED)))
                .then(give("build_chain", () -> stacks(2, Passive.BURN_RATE, Passive.CASCADING_FAILURE, Passive.ORPHAN_PROCESS, Passive.CHAIN_OF_THOUGHT, Passive.WEBHOOK, Passive.LUCKY_SEED)))
                // The three plain ones for speed (§3d).
                .then(give("build_speed", () -> stacks(3, Passive.SHORTCUT, Passive.TURBO_BUTTON, Passive.LOW_LATENCY)))
                // The first wave of items 2.0 (docs/COMBAT_AND_ITEMS.md §3f), each with what it works with.
                .then(give("new_shock", () -> stacks(2, Passive.STATIC_CHARGE, Passive.LOAD_BALANCER, Passive.CHAIN_OF_THOUGHT, Passive.LOW_LATENCY)))
                .then(give("new_frost", () -> stacks(3, Passive.FROST_BYTE, Passive.COLD_BOOT_BAND, Passive.FIRST_IMPRESSION)))
                .then(give("new_blasts", () -> stacks(2, Passive.OVERHEAT, Passive.PAYLOAD, Passive.BLAST_RADIUS, Passive.BURN_RATE, Passive.CASCADING_FAILURE)))
                .then(give("new_sky", () -> stacks(2, Passive.JUMP_TABLE, Passive.HANG_TIME, Passive.PAYLOAD, Passive.AIR_GAP, Passive.GRADIENT_DESCENT)))
                .then(give("new_bolts", () -> stacks(2, Passive.RETURN_CALL, Passive.WEBHOOK, Passive.AUTOCOMPLETE, Passive.ORPHAN_PROCESS)))
                // The second wave.
                .then(give("new2_guns", () -> stacks(2, Passive.LAST_TOKEN, Passive.FLUSH, Passive.PAYLOAD, Passive.DOUBLE_DISPATCH, Passive.ROOT_ACCESS)))
                .then(give("new2_wands", () -> stacks(4, Passive.RECURSION, Passive.WARM_CACHE)))
                .then(give("new2_melee", () -> stacks(2, Passive.FOLLOW_THROUGH, Passive.UNDER_LOAD, Passive.EXCEPTION_HANDLER, Passive.HEAP_SPACE)))
                .then(give("new2_frost", () -> stacks(3, Passive.FROST_BYTE, Passive.COLD_BOOT_BAND, Passive.DEEP_FREEZE, Passive.THERMAL_THROTTLE)))
                .then(give("new2_storm", () -> stacks(2, Passive.STATIC_CHARGE, Passive.POWER_SURGE, Passive.LOAD_BALANCER, Passive.LOW_LATENCY)))
                .then(give("new2_sky", () -> stacks(1, Passive.TERMINAL_VELOCITY, Passive.GRADIENT_DESCENT, Passive.JUMP_TABLE, Passive.HANG_TIME, Passive.PACKAGE_MANAGER)))
                .then(give("new_healing", () -> stacks(2, Passive.HEAP_SPACE, Passive.CHECKPOINT, Passive.UNIT_TEST, Passive.MARK_SWEEP, Passive.EXCEPTION_HANDLER, Passive.MEMORY_LEAK, Passive.HIGH_CONFIDENCE)))
                // A smaller item and the Legendary that makes it (§3c).
                .then(give("pair_missiles", () -> pair(Passive.WEBHOOK, Passive.FAN_OUT, 5)))
                .then(give("pair_lightning", () -> pair(Passive.CHAIN_OF_THOUGHT, Passive.BROADCAST_STORM, 5)))
                .then(give("pair_crits", () -> pair(Passive.HIGH_CONFIDENCE, Passive.CRITICAL_PATH, 5)))
                .then(give("pair_bands", () -> stacks(1, Passive.WARM_BOOT_BAND, Passive.COLD_BOOT_BAND)))
                .then(button("hurt", player -> {
                    player.setHealth(2);
                    return 1;
                }))
                .then(give("container", () -> List.of(new ItemStack(ItemModule.HEART_CONTAINER.get()))))
                .then(give("pieces", () -> List.of(new ItemStack(ItemModule.HEART_PIECE.get(), 4))))
                .then(button("tokens", player -> {
                    Tokens.add(player, 25);
                    say(player, Component.translatable("killclaude.playground.items.tokens", Tokens.balance(player)));
                    return 1;
                }))
                .then(button("hookshot", player -> {
                    ToolServer.grant(player, Tool.HOOKSHOT);
                    say(player, Component.translatable("killclaude.playground.items.hookshot"));
                    return 1;
                }))
                .then(button("chest", player -> {
                    int tier = 1 + player.getRandom().nextInt(3);
                    int given = ArenaSession.give(player, LootRolls.roll(player, LootRolls.Source.CHEST, tier, player.getRandom().nextLong()));
                    say(player, Component.translatable("killclaude.playground.items.chest", tier));
                    return given;
                }))
                .then(button("sorted", player -> {
                    List<ItemStack> mixed = new java.util.ArrayList<>(com.killclaude.run.kits.StartingSet.WAND.startingItems());
                    for (ItemStack passive : ItemModule.passives(Tier.UNCOMMON)) mixed.add(passive);
                    mixed.addAll(GunKit.bullets(150));
                    mixed.add(new ItemStack(ItemModule.HOOKSHOT.get()));
                    ArenaSession.rekit(player, mixed);
                    say(player, Component.translatable("killclaude.playground.items.sorted"));
                    return mixed.size();
                }))
                .then(button("full", player -> {
                    fill(player, Passive.HEARTBEAT_PENDANT);
                    ItemEntity lying = new ItemEntity(player.level(), player.getX(), player.getY() + 0.5, player.getZ(), new ItemStack(ItemModule.item(Passive.HEARTBEAT_PENDANT)), 0, 0, 0);
                    lying.setNoPickUpDelay();
                    player.level().addFreshEntity(lying);
                    player.inventoryMenu.broadcastChanges();
                    say(player, Component.translatable("killclaude.playground.items.full"));
                    return 1;
                }))
                .then(button("swap", player -> {
                    offerSwap(player);
                    return 1;
                }))
                .then(button("reset", player -> {
                    RunItems.reset(player);
                    Inventory inv = player.getInventory();
                    for (int i = 0; i < inv.getContainerSize(); i++) {
                        ItemStack stack = inv.getItem(i);
                        if (stack.getItem() instanceof PassiveItem || stack.is(ItemModule.HOOKSHOT.get()) || stack.is(Items.STICK)) inv.setItem(i, ItemStack.EMPTY);
                    }
                    player.inventoryMenu.broadcastChanges();
                    say(player, Component.translatable("killclaude.playground.items.reset"));
                    return 1;
                }));
    }

    /** What the Swap screen button offers, one after the other: numbers up, hearts, a proc alone, one that looks at the rest, a weapon. */
    private static int swapTurn;

    /** A full pack and hotbar, and the swap window for one more. */
    private static void offerSwap(ServerPlayer player) {
        List<ItemStack> offers = List.of(new ItemStack(ItemModule.item(Passive.LOW_LATENCY), 3), new ItemStack(ItemModule.item(Passive.HEADROOM)),
                new ItemStack(ItemModule.item(Passive.WEBHOOK)), new ItemStack(ItemModule.item(Passive.SWAP_SPACE)), GunKit.gun(GunTuning.MUSKET));
        ItemStack offered = offers.get(Math.floorMod(swapTurn++, offers.size()));
        RunItems.reset(player);
        player.getInventory().clearContent();
        fill(player, offered.getItem() instanceof PassiveItem item ? item.passive() : Passive.WEBHOOK);
        Swaps.offer(player, offered, 0, () -> true, old -> player.getInventory().add(offered.copy()));
    }

    /** The pack full of items, all but this one and two or three copies of some, and the hotbar full of weapons. */
    public static void fill(ServerPlayer player, Passive but) {
        Inventory inventory = player.getInventory();
        int n = 0;
        for (Passive passive : Passive.values()) {
            ItemStack stack = new ItemStack(ItemModule.item(passive), 1 + n % 3);
            if (passive == but || passive == Passive.SWAP_SPACE || passive.shopOnly() || inventory.countItem(stack.getItem()) > 0 || PackRules.freeSlot(inventory, stack) < 0) continue;
            inventory.add(stack);
            n++;
        }
        for (WeaponLoot.Entry entry : WeaponLoot.all()) {
            ItemStack weapon = entry.stack().get();
            // Not the one the full chests hold.
            if (!weapon.is(GunKit.gun(GunTuning.MUSKET).getItem()) && PackRules.freeSlot(inventory, weapon) >= 0) inventory.add(weapon);
        }
        inventory.player.inventoryMenu.broadcastChanges();
    }

    private static List<ItemStack> stacks(int copies, Passive... passives) {
        return java.util.Arrays.stream(passives).map(passive -> new ItemStack(ItemModule.item(passive), copies)).toList();
    }

    private static LiteralArgumentBuilder<CommandSourceStack> give(String id, java.util.function.Supplier<List<ItemStack>> items) {
        return button(id, player -> {
            int given = ArenaSession.give(player, items.get());
            say(player, Component.translatable("killclaude.playground.items.give", given));
            return given;
        });
    }

    private static LiteralArgumentBuilder<CommandSourceStack> button(String id, ToIntFunction<ServerPlayer> action) {
        return Commands.literal(id).executes(ctx -> {
            ServerPlayer player = PlaygroundCommands.playgroundPlayer(ctx.getSource());
            return player == null ? 0 : action.applyAsInt(player);
        });
    }

    private static void say(ServerPlayer player, Component text) {
        player.sendSystemMessage(text);
    }
}
