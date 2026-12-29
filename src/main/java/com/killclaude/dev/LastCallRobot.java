package com.killclaude.dev;

import static com.killclaude.dev.RunSelfTest.act;
import static com.killclaude.dev.RunSelfTest.check;
import static com.killclaude.dev.RunSelfTest.log;
import static com.killclaude.dev.RunSelfTest.me;
import static com.killclaude.dev.RunSelfTest.on;
import static com.killclaude.dev.RunSelfTest.quick;
import static com.killclaude.dev.RunSelfTest.until;
import static com.killclaude.dev.RunSelfTest.waitTicks;

import com.killclaude.KcIds;
import com.killclaude.items.tool.ToolServer;
import com.killclaude.rooms.content.frontier.LastCall;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.Vec3;

/** A robot takes Tool Use at the door of Last Call and fights its four rooms to the wool: gradlew runRunSelfTest -Pboss=branch/last_call. */
final class LastCallRobot {
    private LastCallRobot() {}

    static void branch(MinecraftServer server) {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), "frontier", RunSelfTest.SEED, StartingSet.BLADE, "branch/" + LastCall.ID));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        waitTicks(60);
        Run run = RunManager.current();
        LiveSite live = on(() -> run.sites().stream().filter(s -> s.site.id.equals(LastCall.ID)).findFirst().orElseThrow());
        Vec3 origin = Vec3.atLowerCornerOf(live.site.origin);
        log("  last call: standing at {}", on(() -> me().position().subtract(origin)));
        check(shut(live, "tool_out"), "the way on is open before the tool is taken");
        quick("last_call_lobby");
        Site.Interact tool = live.site.interacts.stream().filter(i -> i.id().equals("tool")).findFirst().orElseThrow();
        act(() -> tool.action().accept(live, me()));
        waitTicks(20);
        check(on(() -> ToolServer.has(me())), "the button did not lend Tool Use");
        check(!shut(live, "tool_out"), "the tool is taken and the way on is shut");
        for (Site.Fight fight : live.site.fights) {
            RunSelfTest.fights(run, live, f -> f == fight);
            waitTicks(40);
            quick("last_call_" + fight.id());
            check(on(() -> live.isCleared(fight.id())), "the fight " + fight.id() + " was not won");
            for (String door : fight.opens()) check(!shut(live, door), "the fight " + fight.id() + " is won and " + door + " is shut");
        }
        log("  last call: four rooms won, the way to the wool is open");
        act(RunManager::quit);
        waitTicks(20);
    }

    private static boolean shut(LiveSite live, String door) {
        return on(() -> !live.level.getBlockState(live.site.world(live.site.doors.get(door).cells().getFirst())).isAir());
    }
}
