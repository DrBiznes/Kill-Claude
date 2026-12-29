package com.killclaude.dev;

import static com.killclaude.dev.RunSelfTest.act;
import static com.killclaude.dev.RunSelfTest.check;
import static com.killclaude.dev.RunSelfTest.cut;
import static com.killclaude.dev.RunSelfTest.friend;
import static com.killclaude.dev.RunSelfTest.log;
import static com.killclaude.dev.RunSelfTest.me;
import static com.killclaude.dev.RunSelfTest.on;
import static com.killclaude.dev.RunSelfTest.until;
import static com.killclaude.dev.RunSelfTest.waitTicks;

import com.killclaude.KcIds;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layers;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.watch.Watchers;
import com.killclaude.world.Playground;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/**
 * {@code gradlew runRunSelfTest -Pguest=watch} with {@code runRunGuest}: the second client watches the first one's run, through a
 * branch, a lost connection, the next layer and the way home; comes in late; and loses the connection before a run has begun.
 */
final class WatchRobot {
    private WatchRobot() {}

    private static final List<String> TWO = Layers.ALL.stream().limit(2).map(Layer::id).toList();

    static void watches() {
        chosen();
        late();
        lostBeforeItBegan();
    }

    private static void chosen() {
        RunSelfTest.packFriend();
        act(() -> Watchers.choose(friend(), true));
        Run run = start(() -> RunManager.startRoute(RunSelfTest.server, List.of(me(), friend()), TWO, 100, null));
        until("the friend to watch", 200, WatchRobot::watching);
        outside(run);
        check(on(() -> friend().getInventory().isEmpty()), "the watcher brought things along");
        check(on(() -> run.party().size() == 1 && run.countdowns().host() == me()), "the party is " + run.party());

        // The party of one goes into a branch, without waiting for anybody.
        Map.Entry<String, String> door = run.dealt().entrySet().stream().filter(e -> !com.killclaude.layout.Wings.get(e.getValue()).building()).findFirst().orElseThrow();
        LiveSite wing = run.sites().stream().filter(s -> s.site.id.equals(door.getValue())).findFirst().orElseThrow();
        act(() -> run.travel(run.hub(), "wing:" + door.getKey(), run.party()));
        waitTicks(30);
        check(on(() -> run.siteOf(me()) == wing), "the robot is not in the branch");
        near("the branch");
        act(() -> run.travel(wing, "back", run.party()));
        waitTicks(30);
        near("the main area again");

        // Through somebody's eyes, and a long way at once.
        act(() -> friend().setCamera(me()));
        waitTicks(10);
        act(() -> run.travel(run.hub(), "wing:" + door.getKey(), run.party()));
        waitTicks(30);
        near("the branch, through the robot's eyes");
        act(() -> run.travel(wing, "back", run.party()));
        waitTicks(30);

        cut();
        check(on(() -> !run.away().contains(RunSelfTest.friendId())), "a watcher is waited for");
        until("the watcher to come back", 80 * 90, () -> friend() != null && watching());
        outside(run);
        log("  watched a branch, lost the connection and watches again");

        act(() -> Watchers.leave(friend()));
        waitTicks(60);
        home("left while the run goes on");
        check(on(() -> RunManager.current() == run && run.outcome() == null), "the run ended with its watcher");
        act(() -> Watchers.choose(friend(), true));
        until("the friend to watch again", 200, WatchRobot::watching);

        act(() -> {
            run.examWon(run.hub());
            run.goOn();
        });
        until("the next layer", 8000, () -> RunManager.current() != null && RunManager.current() != run && me().level().dimension() == KcIds.RUN);
        waitTicks(40);
        Run next = RunManager.current();
        check(watching(), "the watcher did not come along into the next layer");
        near("the next layer");
        outside(next);
        log("  watched the way into the next layer");

        act(() -> next.hub().after(1, RunManager::quit));
        until("the end", 400, () -> !RunManager.busy());
        waitTicks(20);
        home("the end of the run");
        check(on(() -> Watchers.chose(RunSelfTest.friendId())), "the choice did not hold");
        act(() -> Watchers.choose(friend(), false));
    }

    /** Not in the run and not lost from it: they watch, and play the next one. */
    private static void late() {
        RunSelfTest.turnAway = true;
        cut();
        Run run = start(() -> RunManager.start(RunSelfTest.server, List.of(me()), "terraces", 100L, null));
        RunSelfTest.turnAway = false;
        until("the latecomer to watch", 80 * 90, () -> friend() != null && watching());
        outside(run);
        waitTicks(20);
        act(RunManager::quit);
        until("the end", 400, () -> !RunManager.busy());
        waitTicks(20);
        check(on(() -> Playground.isPlayground(friend().level()) && !friend().isSpectator() && !Watchers.chose(RunSelfTest.friendId())), "the latecomer did not come home to play");
        log("  came late, watched, and is a player again");
    }

    private static void lostBeforeItBegan() {
        act(() -> {
            Component refused = RunManager.start(RunSelfTest.server, List.of(me(), friend()), "sandbox", 100L, null);
            if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
            friend().connection.disconnect(Component.literal("robot: the line went dead"));
        });
        until("the levels", 8000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        Run run = RunManager.current();
        until("the friend to play", 80 * 90, () -> friend() != null && run.has(friend()));
        waitTicks(30);
        check(on(() -> !friend().isSpectator() && !Watchers.isWatching(friend()) && !friend().getInventory().isEmpty()), "whoever was asked along does not play");
        act(RunManager::quit);
        until("the end", 400, () -> !RunManager.busy());
        log("  lost the connection while the levels were built, and plays");
    }

    private static Run start(java.util.function.Supplier<Component> how) {
        Component refused = on(how);
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 8000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        waitTicks(20);
        return RunManager.current();
    }

    private static boolean watching() {
        ServerPlayer p = friend();
        return p != null && Watchers.isWatching(p) && p.isSpectator() && p.level().dimension() == KcIds.RUN;
    }

    private static void outside(Run run) {
        check(on(() -> !run.has(friend()) && run.siteOf(friend()) == null && !run.away().contains(RunSelfTest.friendId()) && run.audience().contains(friend())), "the watcher counts as a player");
    }

    private static void near(String where) {
        double far = on(() -> friend().level() == me().level() ? friend().position().distanceTo(me().position()) : 1e9);
        check(far < 50, "in " + where + " the watcher is " + far + " blocks away");
    }

    private static void home(String when) {
        check(on(() -> Playground.isPlayground(friend().level()) && friend().gameMode.getGameModeForPlayer() != GameType.SPECTATOR && !Watchers.isWatching(friend())), when + ": not back");
        // Whoever logged in again has what was saved at the logout.
        check(on(() -> friend().getInventory().countItem(Items.EMERALD)) == 5, when + ": what the friend had is gone");
    }
}
