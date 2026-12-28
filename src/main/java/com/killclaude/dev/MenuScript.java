package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.KcIds;
import com.killclaude.playground.BoardLayout.Board;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.lab.EnemyLab;
import com.killclaude.run.RunManager;
import com.killclaude.world.Playground;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The playground's menu, for {@link PlaygroundSelfTest}: the real key in every place, then real clicks in the playground and out of a run. */
final class MenuScript {
    private MenuScript() {}

    static void menu(Map<String, PlacedButton> buttons) {
        then(10, player -> {
            player.getInventory().clearContent();
            player.getInventory().setItem(0, new ItemStack(Items.STICK));
            player.getInventory().selected = 0;
        });
        // The client has to hear first that the key works here.
        then(60, player -> {});
        for (District district : District.values()) {
            then(30, player -> PlaygroundBuilder.arrive(player, district));
            opens(district.name(), () -> PlaygroundBuilder.layout().boards().stream().filter(b -> b.station().id().equals(PlaygroundSelfTest.menuShows)).anyMatch(b -> b.station().district() == district));
            close();
        }
        for (Board board : PlaygroundBuilder.layout().boards()) {
            if (board.plot() == null) continue;
            then(20, player -> PlaygroundBuilder.toBoard(player, board.station().id()));
            opens(board.station().id(), () -> PlaygroundSelfTest.menuShows.equals(board.station().id()));
            close();
        }
        then(5, player -> check("the key drops nothing", player.getInventory().getItem(0).is(Items.STICK), "holds " + player.getInventory().getItem(0)));

        // A gun from its page, and the menu stays for the next.
        then(30, player -> PlaygroundBuilder.arrive(player, District.WEAPONS));
        doIt("key", 20);
        String gun = buttons.keySet().stream().filter(key -> key.startsWith("guns/")).sorted().findFirst().orElseThrow();
        doIt(gun, 20);
        then(5, player -> check("a click gives a gun", guns(player, gun) && !PlaygroundSelfTest.menuShows.isEmpty(), gun + ", the menu shows " + PlaygroundSelfTest.menuShows));
        close();

        // A switch says what it is set to.
        then(30, player -> PlaygroundBuilder.arrive(player, District.ENEMIES));
        doIt("key", 20);
        boolean[] was = {false};
        then(1, player -> was[0] = EnemyLab.isElite());
        doIt("type elite", 20);
        doIt("fight/elite", 30);
        then(5, player -> check("a switch turns", EnemyLab.isElite() != was[0], "elite is " + EnemyLab.isElite()));
        doIt("fight/elite", 10);
        close();

        // Found by its name, and away into a run.
        doIt("key", 20);
        doIt("type stargazer", 30);
        doIt("enter", 20);
        RunScripts.until("a run from the search", 2400, player -> player.level().dimension() == KcIds.RUN && RunManager.current() != null);
        then(60, player -> check("the menu is out of the way", PlaygroundSelfTest.menuShows.isEmpty(), "shows " + PlaygroundSelfTest.menuShows));
        // In a run the key opens that world's page, and what you press takes you back first.
        doIt("key", 40);
        then(5, player -> check("the menu knows the world of a run", RunManager.current() != null && PlaygroundSelfTest.menuShows.equals(RunManager.current().hub().site.id), "shows " + PlaygroundSelfTest.menuShows));
        doIt("type live wire", 20);
        doIt("guns/live_wire", 20);
        RunScripts.until("back from a run", 900, player -> Playground.isPlayground(player.level()) && !RunManager.busy());
        then(60, player -> {});
        then(5, player -> check("and it is done there", guns(player, "guns/live_wire"), "holds " + player.getMainHandItem()));
    }

    private static boolean guns(ServerPlayer player, String key) {
        ItemStack wanted = com.killclaude.combat.loot.WeaponLoot.all().stream().filter(e -> key.equals("guns/" + e.id())).findFirst().orElseThrow().stack().get();
        return player.getInventory().contains(stack -> stack.is(wanted.getItem()) && stack.getHoverName().getString().equals(wanted.getHoverName().getString()));
    }

    private static void opens(String where, java.util.function.BooleanSupplier right) {
        doIt("key", 25);
        then(5, player -> check("the menu in " + where, right.getAsBoolean(), "shows " + PlaygroundSelfTest.menuShows));
    }

    private static void close() {
        doIt("key", 10);
        then(2, player -> {
            if (!PlaygroundSelfTest.menuShows.isEmpty()) check("the menu closes", false, "shows " + PlaygroundSelfTest.menuShows);
        });
    }

    private static void doIt(String what, int delay) {
        then(delay, player -> PlaygroundSelfTest.menuDo = what);
    }
}
