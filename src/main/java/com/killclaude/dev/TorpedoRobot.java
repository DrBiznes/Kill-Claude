package com.killclaude.dev;

import static com.killclaude.dev.RunSelfTest.act;
import static com.killclaude.dev.RunSelfTest.check;
import static com.killclaude.dev.RunSelfTest.log;
import static com.killclaude.dev.RunSelfTest.me;
import static com.killclaude.dev.RunSelfTest.on;
import static com.killclaude.dev.RunSelfTest.until;
import static com.killclaude.dev.RunSelfTest.waitTicks;

import com.killclaude.KcIds;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.torpedo.TorpedoEntity;
import com.killclaude.physics.torpedo.TorpedoModule;
import com.killclaude.physics.torpedo.Tube;
import com.killclaude.rooms.content.cache.CacheTubes;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Flies the whole round of torpedo tubes in a real run of The Cache, for {@link RunSelfTest}, and leaves the run in the middle of a flight. */
final class TorpedoRobot {
    private TorpedoRobot() {}

    static void round() {
        act(() -> RunSelfTest.server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(RunSelfTest.server, List.of(me()), "cache", RunSelfTest.SEED, StartingSet.BLADE, "place/tube"));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        Run run = RunManager.current();
        LiveSite hub = run.hub();
        waitTicks(200);
        RunSelfTest.quick("tube_start");
        for (Tube tube : CacheTubes.TUBES) {
            Vec3 land = hub.site.world(tube.land());
            climbIn(run, hub, tube);
            waitTicks(20);
            RunSelfTest.quick("tube_" + tube.id() + "_in");
            for (int i = 0; i < 4; i++) {
                waitTicks(tube.ticks() / 4 - 4);
                RunSelfTest.quick("tube_" + tube.id() + "_" + i);
            }
            until("the end of the flight", 200, () -> me().getVehicle() == null);
            waitTicks(6);
            RunSelfTest.quick("tube_" + tube.id() + "_out");
            waitTicks(50);
            double off = on(() -> me().position().distanceTo(land));
            log("  tube {}: {} ticks, off {} blocks from its ring, health {}", tube.id(), tube.ticks(), off, on(() -> me().getHealth()));
            check(off < 5, "the tube " + tube.id() + " lets off " + off + " blocks from its ring, at " + on(() -> me().position()));
            check(on(() -> PhysicsRegistry.bodies(hub.level, "site/cache/torpedo").isEmpty()), "the torpedo of " + tube.id() + " never burst");
        }
        climbIn(run, hub, CacheTubes.TUBES.getFirst());
        waitTicks(60);
        act(RunManager::quit);
        waitTicks(80);
        ServerLevel level = on(() -> RunSelfTest.server.getLevel(KcIds.RUN));
        check(on(() -> PhysicsRegistry.bodies(level, "site/cache/torpedo").isEmpty() && level.getEntities(TorpedoModule.TORPEDO.get(), e -> true).isEmpty()), "a torpedo is left behind after the run");
        check(on(() -> me().getVehicle() == null), "still on it after the run");
    }

    private static void climbIn(Run run, LiveSite hub, Tube tube) {
        act(() -> run.teleport(me(), hub.site.world(tube.behind().add(0, 0.1, 0)), tube.yaw()));
        waitTicks(20);
        act(() -> me().teleportTo(hub.level, hub.site.world(tube.seat()).x, hub.site.world(tube.seat()).y - Tube.UP + 0.1, hub.site.world(tube.seat()).z, tube.yaw(), 0));
        until("the torpedo " + tube.id(), 100, () -> me().getVehicle() instanceof TorpedoEntity);
    }
}
