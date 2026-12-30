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
import com.killclaude.items.Tokens;
import com.killclaude.rooms.content.cold_storage.hidden.sled.VoidCourse;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.Vec3;

/** A robot rides a sled course in the void from the top to the wool: gradlew runRunSelfTest -Pboss=branch/slippery_slope, or branch/gradient_descent. */
final class CourseRobot {
    private CourseRobot() {}

    static void branch(MinecraftServer server, String id) {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), "cold_storage", RunSelfTest.SEED, StartingSet.BLADE, "branch/" + id));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        waitTicks(60);
        Run run = RunManager.current();
        LiveSite live = on(() -> run.sites().stream().filter(s -> s.site.id.equals(id)).findFirst().orElseThrow());
        play(run, live, true);
        act(RunManager::quit);
        waitTicks(20);
        PlaygroundSelfTest.aimAt = null;
    }

    static void play(Run run, LiveSite live, boolean pictures) {
        String id = live.site.id;
        VoidCourse.Ride ride = on(() -> VoidCourse.of(live));
        LighthouseRobot.put(live, live.site.arrivals.get("in").pos());
        int before = on(() -> Tokens.balance(me()));
        for (int leg = 0; leg < ride.legs(); leg++) {
            int now = leg;
            log("  ride {}: standing at {}, sleds {}", leg, on(() -> me().position().subtract(Vec3.atLowerCornerOf(live.site.origin))), on(() -> ride.sleds(now) == null ? "none" : ride.sleds(now).sleds().size() + ""));
            until("the sleds of ride " + leg, 300, () -> ride.sleds(now) != null && !ride.sleds(now).sleds().isEmpty());
            Vec3 start = on(() -> ride.sleds(now).chute.at(0)), far = on(() -> ride.sleds(now).chute.at(60));
            if (pictures) {
                act(() -> run.teleport(me(), start.add(0, 1, 0), 0));
                PlaygroundSelfTest.aimAt = () -> far;
                waitTicks(60);
                quick(id + "_" + leg + "_start");
            }
            int coins = on(ride::coinsLeft);
            LighthouseRobot.ride(live, on(() -> ride.sleds(now)), pictures ? id + "_" + leg + "_ride_" : null);
            log("  {} coins of {} on the way", coins - on(ride::coinsLeft), coins);
            waitTicks(70);
            act(() -> me().stopRiding());
            if (pictures) quick(id + "_" + leg + "_down");
            if (id.equals("gradient_descent") && leg == 1) log("  {} pins down", on(ride::knocked));
            RunSelfTest.fights(run, live, fight -> true);
        }
        check(on(() -> Tokens.balance(me())) > before, "the coins paid nothing");
        for (Site.Door door : live.site.doors.values()) {
            boolean open = on(() -> live.level.getBlockState(live.site.world(door.cells().getFirst())).isAir());
            log("  door {} is {}", door.id(), open ? "open" : "shut");
            check(open || !door.id().equals("cage"), "down, and the wool's cage is shut");
        }
        log("  {}: down and at the wool", id);
    }
}
