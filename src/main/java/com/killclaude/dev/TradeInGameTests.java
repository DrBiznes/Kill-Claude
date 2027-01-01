package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.items.ItemModule;
import com.killclaude.items.PackRules;
import com.killclaude.items.Passive;
import com.killclaude.items.Tier;
import com.killclaude.items.trade.TradeIn;
import com.killclaude.items.trade.TradeInEntity;
import com.killclaude.items.trade.TradeInModule;
import com.killclaude.meta.unlock.ItemPool;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The trade-in machine (docs/COMBAT_AND_ITEMS.md §2.2b). */
@GameTestHolder(KillClaude.MODID)
public final class TradeInGameTests {
    private TradeInGameTests() {}

    private static final String BATCH = "trade_in";

    /** The first use only asks. Then one of the same tier goes for each new one, the shown item itself never does, and other tiers are left alone. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH)
    public static void tradesOneForOne(GameTestHelper helper) {
        with(helper, new BlockPos(0, 118, -10), (player, machine) -> {
            machine.show(Passive.MEMORY_LEAK);
            give(player, Passive.MEMORY_LEAK, 1);
            give(player, Passive.HEADROOM, 2);
            give(player, Passive.RETRY, 1);
            give(player, Passive.FINE_TUNE, 1);
            check(helper, !TradeIn.use(player, machine, false) && has(player, Passive.RETRY) == 1, "traded without asking");
            check(helper, TradeIn.use(player, machine, false), "did not trade when used again");
            check(helper, has(player, Passive.RETRY) == 0 && has(player, Passive.HEADROOM) == 2 && has(player, Passive.MEMORY_LEAK) == 2, "it takes what you have fewest of first: " + player.getInventory().items);
            check(helper, TradeIn.use(player, machine, false) && TradeIn.use(player, machine, false), "stopped although there were more");
            check(helper, !TradeIn.use(player, machine, false), "traded with nothing left");
            check(helper, has(player, Passive.MEMORY_LEAK) == 4 && has(player, Passive.HEADROOM) == 0 && has(player, Passive.FINE_TUNE) == 1, "wrong items: " + player.getInventory().items);
        });
    }

    /** Sneaking goes through all of yours and gives nothing away, and another item on show asks again. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH)
    public static void offersAnother(GameTestHelper helper) {
        with(helper, new BlockPos(0, 124, -10), (player, machine) -> {
            machine.show(Passive.WEBHOOK);
            give(player, Passive.FINE_TUNE, 1);
            give(player, Passive.BURN_RATE, 2);
            give(player, Passive.DROP_TABLE, 1);
            check(helper, TradeIn.candidates(player, Passive.WEBHOOK).getLast() == Passive.DROP_TABLE, "a move is not the last thing to give");
            TradeIn.use(player, machine, false);
            for (int i = 0; i < 4; i++) check(helper, !TradeIn.use(player, machine, true), "sneaking traded");
            check(helper, has(player, Passive.WEBHOOK) == 0, "sneaking gave one");
            // Asked for the first, then four on through three: the second.
            check(helper, TradeIn.use(player, machine, false) && has(player, Passive.BURN_RATE) == 1, "not the one it asked for: " + player.getInventory().items);
            machine.show(Passive.BUG_REPORT);
            check(helper, !TradeIn.use(player, machine, false), "traded for an item nobody was asked about");
        });
    }

    /** In a full pack the last copy makes room for the new one, and of a stack nothing is lost. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH)
    public static void fullPack(GameTestHelper helper) {
        with(helper, new BlockPos(0, 130, -10), (player, machine) -> {
            machine.show(Passive.SEGFAULT);
            give(player, Passive.ZERO_SHOT, 2);
            ItemStack stick = new ItemStack(Items.STICK, 64);
            while (PackRules.hasRoom(player.getInventory(), stick)) player.getInventory().add(stick.copy());
            TradeIn.use(player, machine, false);
            check(helper, !TradeIn.use(player, machine, false) && has(player, Passive.ZERO_SHOT) == 2 && has(player, Passive.SEGFAULT) == 0, "a full pack lost something");
            player.getInventory().clearOrCountMatchingItems(s -> s.is(ItemModule.item(Passive.ZERO_SHOT)), 1, player.inventoryMenu.getCraftSlots());
            check(helper, TradeIn.use(player, machine, false) && has(player, Passive.ZERO_SHOT) == 0 && has(player, Passive.SEGFAULT) == 1, "the last copy did not make room");
        });
    }

    /** It shows Commons most of all, never a Legendary, an accessory, a move or what the host has not unlocked. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH)
    public static void whatItShows(GameTestHelper helper) {
        try {
            ItemPool.begin(Set.of(Passive.MEMORY_LEAK.id, Passive.SEGFAULT.id));
            RandomSource random = RandomSource.create(5);
            EnumSet<Passive> seen = EnumSet.noneOf(Passive.class);
            int[][] tiers = new int[3][Tier.values().length];
            for (int layer = 1; layer <= 3; layer++) {
                for (int i = 0; i < 4000; i++) {
                    Passive passive = TradeIn.roll(random, layer);
                    seen.add(passive);
                    tiers[layer - 1][passive.tier.ordinal()]++;
                }
            }
            check(helper, !seen.contains(Passive.MEMORY_LEAK) && !seen.contains(Passive.SEGFAULT), "it shows a locked item");
            check(helper, seen.stream().noneMatch(p -> p.move() != null), "a move: " + seen);
            String all = java.util.Arrays.deepToString(tiers);
            check(helper, tiers[0][3] == 0 && tiers[0][0] > tiers[0][1] && tiers[0][1] > tiers[0][2], "layer 1: " + all);
            // Each layer deeper gives fewer Commons and more of the better ones.
            for (int layer = 1; layer < 3; layer++) check(helper, tiers[layer][0] < tiers[layer - 1][0] && tiers[layer][2] > tiers[layer - 1][2] && tiers[layer][3] > tiers[layer - 1][3], "no better on layer " + (layer + 1) + ": " + all);
        } finally {
            ItemPool.end();
        }
        helper.succeed();
    }

    private static void with(GameTestHelper helper, BlockPos at, BiConsumer<ServerPlayer, TradeInEntity> test) {
        ServerLevel level = TestKit.arena(helper);
        BlockPos base = TestKit.floor(helper, at), spot = base.offset(0, 1, 2);
        ServerPlayer player = TestKit.fakePlayer(level);
        try {
            player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0, 0);
            player.setGameMode(GameType.ADVENTURE);
            player.getInventory().clearContent();
            level.setBlock(spot, TradeInModule.BLOCK.get().defaultBlockState(), 3);
            test.accept(player, (TradeInEntity) level.getBlockEntity(spot));
        } finally {
            level.removeBlock(spot, false);
            TestKit.leave(player);
        }
        helper.succeed();
    }

    private static void give(ServerPlayer player, Passive passive, int count) {
        player.getInventory().add(new ItemStack(ItemModule.item(passive), count));
    }

    private static int has(ServerPlayer player, Passive passive) {
        Inventory inventory = player.getInventory();
        return inventory.countItem(ItemModule.item(passive));
    }
}
