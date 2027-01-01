package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.items.ItemModule;
import com.killclaude.items.Passive;
import com.killclaude.items.trade.TradeInEntity;
import com.killclaude.items.trade.TradeInStation;
import com.killclaude.playground.BoardLayout.Board;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.run.kits.StartingSet;
import com.killclaude.world.ArenaSession;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** The trade-in machine's board, for {@link PlaygroundSelfTest}: the real client clicks, with a wand in hand, whose own right click must stay out of it. */
final class TradeInScript {
    private TradeInScript() {}

    static void trade(Map<String, PlacedButton> buttons) {
        Board board = PlaygroundBuilder.layout().boards().stream().filter(b -> b.station().id().equals("trade_in")).findFirst().orElseThrow();
        BlockPos machine = TradeInStation.machine(board.plot());
        // Until the client has drawn the plot, or the first clicks go nowhere.
        go(buttons, "go", 160);
        then(60, player -> {
            player.setGameMode(GameType.ADVENTURE);
            ArenaSession.rekit(player, StartingSet.WAND.startingItems());
            give(player, Passive.HEADROOM, 2);
            give(player, Passive.RETRY, 1);
            ((TradeInEntity) player.level().getBlockEntity(machine)).show(Passive.MEMORY_LEAK);
            look(player, Vec3.atCenterOf(machine));
        });
        then(20, player -> check("nothing traded before a click", has(player, Passive.MEMORY_LEAK) == 0, items(player)));
        click();
        then(20, player -> check("the first click only asks", has(player, Passive.MEMORY_LEAK) == 0 && has(player, Passive.RETRY) == 1, items(player)));
        click();
        then(20, player -> check("the second trades", has(player, Passive.MEMORY_LEAK) == 1 && has(player, Passive.RETRY) == 0, items(player)));
        then(1, player -> player.getInventory().add(new ItemStack(ItemModule.item(Passive.BACKPORT))));
        then(5, player -> PlaygroundSelfTest.walk = "c");
        click();
        then(20, player -> PlaygroundSelfTest.walk = "");
        // Which one is the game tests' job: under the software renderer one press here can be two.
        then(5, player -> check("sneaking trades nothing", has(player, Passive.MEMORY_LEAK) == 1, items(player)));
        click();
        then(20, player -> check("and the next click gives one of the two", has(player, Passive.MEMORY_LEAK) == 2 && has(player, Passive.BACKPORT) + has(player, Passive.HEADROOM) == 2, items(player)));
        for (String id : new String[] {"mine", "uncommon", "rare", "common", "layer3"}) go(buttons, id, 40);
        go(buttons, "clear", 5);
        then(10, player -> look(player, Vec3.atCenterOf(machine)));
        click();
        then(40, player -> check("with nothing to give it says so", has(player, Passive.MEMORY_LEAK) == 0, items(player)));
        then(20, player -> {});
    }

    private static void click() {
        // Short, because a button held down clicks again every few ticks. The software renderer needs the wait to catch up.
        then(2, player -> PlaygroundSelfTest.holdUse = true);
        then(20, player -> PlaygroundSelfTest.holdUse = false);
    }

    private static void go(Map<String, PlacedButton> buttons, String id, int delay) {
        then(delay, player -> buttons.get("trade_in/" + id).button().action().accept(player));
    }

    private static void give(ServerPlayer player, Passive passive, int count) {
        player.getInventory().add(new ItemStack(ItemModule.item(passive), count));
    }

    private static int has(ServerPlayer player, Passive passive) {
        return player.getInventory().countItem(ItemModule.item(passive));
    }

    private static String items(ServerPlayer player) {
        return player.getInventory().items.stream().filter(s -> !s.isEmpty()).toList().toString();
    }
}
