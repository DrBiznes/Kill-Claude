package com.killclaude.dev;

import static com.killclaude.dev.RunSelfTest.act;
import static com.killclaude.dev.RunSelfTest.check;
import static com.killclaude.dev.RunSelfTest.log;
import static com.killclaude.dev.RunSelfTest.me;
import static com.killclaude.dev.RunSelfTest.on;
import static com.killclaude.dev.RunSelfTest.until;
import static com.killclaude.dev.RunSelfTest.waitTicks;

import com.killclaude.KcIds;
import com.killclaude.run.kits.StartingSet;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.turtle.Turtle;
import com.killclaude.physics.turtle.TurtleShape;
import com.killclaude.rooms.content.sandbox.TurtleRun;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** The sand turtle in a real run of The Sandbox, for {@link RunSelfTest}: it wakes with the first wool, carries whoever is on it past a stop, its chest is the run's, and nothing is left behind. */
final class TurtleRunRobot {
    private TurtleRunRobot() {}

    static void ride() {
        act(() -> RunSelfTest.server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(RunSelfTest.server, List.of(me()), "sandbox", RunSelfTest.SEED, StartingSet.BLADE, "place/turtle+1"));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        Run run = RunManager.current();
        LiveSite hub = run.hub();
        Turtle turtle = on(() -> TurtleRun.turtle(hub));
        check(turtle != null && on(turtle::sleeps), "it isn't asleep at the start");
        check(on(() -> hub.loot().bigChest()) == null, "the big chest is known before it wakes");
        waitTicks(40);
        RunSelfTest.quick("turtle_hill");
        until("it to get up", 600, turtle::crawls);
        RunSelfTest.quick("turtle_up");
        act(() -> {
            Vec3 at = turtle.point(hub.level, TurtleShape.STAND.add(0, 0.2, 0));
            me().teleportTo(hub.level, at.x, at.y, at.z, me().getYRot(), 10);
        });
        waitTicks(10);
        int off = 0;
        for (int i = 0; i < 60 && !on(() -> turtle.crawl().restsAt(1)); i++) {
            waitTicks(10);
            if (!on(() -> turtle.riders(hub.level).contains(me()))) off++;
            if (i % 12 == 8) RunSelfTest.quick("turtle_ride_" + i);
        }
        log("  at the second stop: {}, off its back in {} looks", on(() -> turtle.crawl().restsAt(1)), off);
        check(off == 0, "thrown off the turtle in " + off + " looks");
        check(on(() -> hub.loot().bigChest().distanceTo(me().position())) < 8, "the big chest isn't on its back");
        RunSelfTest.openBigChest(run);
        check(run.bigChestOpen(), "the big chest did not open");
        waitTicks(40);
        RunSelfTest.quick("turtle_chest");
        act(RunManager::quit);
        waitTicks(60);
        check(on(() -> PhysicsRegistry.bodies(RunSelfTest.server.getLevel(KcIds.RUN), TurtleRun.OWNER).isEmpty()), "the turtle is left behind after the run");
    }
}
