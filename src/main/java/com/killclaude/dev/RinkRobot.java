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
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.Vec3;

/** A robot in The Rink's first room: gradlew runRunSelfTest -Pboss=branch/rink -Pmap=cold_storage. It gets a real stone onto both plates, only by walking into it. */
final class RinkRobot {
    private RinkRobot() {}

    static void branch(MinecraftServer server) {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), "cold_storage", RunSelfTest.SEED, StartingSet.BLADE, "branch/rink"));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        waitTicks(60);
        Run run = RunManager.current();
        LiveSite live = on(() -> run.sites().stream().filter(s -> s.site.id.equals("rink")).findFirst().orElseThrow());
        skateHire(live);
        act(RunManager::quit);
        waitTicks(20);
        PlaygroundSelfTest.aimAt = null;
    }

    private static void skateHire(LiveSite live) {
        for (String plate : List.of("r1_plate", "r1_plate_2")) {
            Site.Sensor sensor = live.site.sensors.stream().filter(s -> s.id().equals(plate)).findFirst().orElseThrow();
            Vec3 to = live.site.world(sensor.box().getCenter());
            for (int push = 0; push < 25 && !on(() -> live.facts().has("plate", plate)); push++) push(live, to);
            quick("rink_" + plate);
            check(on(() -> live.facts().has("plate", plate)), "no stone gets onto " + plate);
            waitTicks(40);
        }
        check(on(() -> live.level.getBlockState(live.site.world(live.site.doors.get("skate_out").cells().get(0))).isAir()), "both plates are down and the door is shut");
        log("  the rink: a stone on both plates");
    }

    /** From behind the stone that is nearest to it, against the stone. */
    private static void push(LiveSite live, Vec3 to) {
        Vec3 stone = on(() -> List.of("r1_stone_extra", "r1_stone").stream().map(live::bodyId).filter(java.util.Objects::nonNull).map(id -> SableBridge.info(live.level, id))
                .filter(java.util.Objects::nonNull).map(b -> b.box().getCenter()).findFirst().orElseThrow());
        Vec3 way = to.subtract(stone).multiply(1, 0, 1).normalize(), from = stone.subtract(way.scale(1.8));
        put(live, new Vec3(from.x, live.site.origin.getY() + 1.05, from.z).subtract(Vec3.atLowerCornerOf(live.site.origin)));
        PlaygroundSelfTest.aimAt = () -> new Vec3(to.x, from.y + 1.6, to.z);
        waitTicks(4);
        PlaygroundSelfTest.holdForward = true;
        waitTicks(25);
        PlaygroundSelfTest.holdForward = false;
        waitTicks(20);
        log("  pushed from {} towards {}", stone.subtract(Vec3.atLowerCornerOf(live.site.origin)), to.subtract(Vec3.atLowerCornerOf(live.site.origin)));
    }

    private static void put(LiveSite live, Vec3 local) {
        act(() -> live.run.teleport(me(), live.site.world(local), 0));
        waitTicks(6);
    }

}
