package com.killclaude.dev;

import static com.killclaude.dev.RunSelfTest.act;
import static com.killclaude.dev.RunSelfTest.check;
import static com.killclaude.dev.RunSelfTest.log;
import static com.killclaude.dev.RunSelfTest.me;
import static com.killclaude.dev.RunSelfTest.on;
import static com.killclaude.dev.RunSelfTest.quick;
import static com.killclaude.dev.RunSelfTest.slay;
import static com.killclaude.dev.RunSelfTest.until;
import static com.killclaude.dev.RunSelfTest.waitTicks;

import com.killclaude.KcIds;
import com.killclaude.rooms.content.branches.sonar.SonarBridge;
import com.killclaude.rooms.content.branches.sonar.SonarCopy;
import com.killclaude.rooms.content.branches.sonar.SonarTune;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.Vec3;

/**
 * A robot solves Sonar's four puzzles: gradlew runRunSelfTest -Pboss=branch/sonar -Pmap=cache. It walks the bridge behind the ring on real
 * keys, without running. Whole runs do it too, without the pictures.
 */
final class SonarRobot {
    private SonarRobot() {}

    static void branch(MinecraftServer server) {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), "cache", RunSelfTest.SEED, StartingSet.BLADE, "branch/sonar"));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        waitTicks(60);
        Run run = RunManager.current();
        LiveSite live = on(() -> run.sites().stream().filter(s -> s.site.id.equals("sonar")).findFirst().orElseThrow());
        puzzles(run, live, true);
        put(live, new Vec3(0.5, 1, 128));
        look(live, new Vec3(0, 2, 145), true, "7_listening");
        slay("the listening room", run, live, () -> live.isCleared("listening"));
        put(live, new Vec3(0.5, 1, 192));
        until("The Angler", 300, () -> live.fighting("boss"));
        look(live, new Vec3(0, 4, 206), true, "8_boss");
        act(RunManager::quit);
        waitTicks(20);
        PlaygroundSelfTest.aimAt = null;
    }

    static void puzzles(Run run, LiveSite live, boolean pictures) {
        MinecraftServer server = live.level.getServer();
        float fast = on(() -> server.tickRateManager().tickrate());
        act(() -> server.tickRateManager().setTickRate(20));
        firstBell(live, pictures);
        bridge(live, pictures);
        tune(live, pictures);
        copy(live, pictures);
        act(() -> server.tickRateManager().setTickRate(fast));
        PlaygroundSelfTest.aimAt = null;
        log("  sonar: all four puzzles solved");
    }

    private static void firstBell(LiveSite live, boolean pictures) {
        put(live, new Vec3(0.5, 1, 19.5));
        look(live, new Vec3(2, 2, 34), pictures, "0_dark");
        click(live, new BlockPos(0, 2, 22));
        waitTicks(30);
        if (pictures) quick("sonar_1_ring");
        waitTicks(70);
        check(!on(() -> live.facts().has("sonar", "first_bell")), "the first bell alone opens the door");
        put(live, new Vec3(5, 1, 34));
        click(live, new BlockPos(7, 2, 33));
        waitTicks(3);
        click(live, new BlockPos(7, 2, 33));
        until("the door to hear it", 150, () -> live.facts().has("sonar", "first_bell"));
    }

    private static void bridge(LiveSite live, boolean pictures) {
        put(live, new Vec3(0.5, 1, 56));
        look(live, new Vec3(3, 1, 66), pictures, "2_water");
        click(live, SonarBridge.START);
        waitTicks(12);
        for (Vec3 tile : SonarBridge.walk(false)) walk(live, tile);
        walk(live, new Vec3(6.5, 1, 68.5));
        look(live, new Vec3(-4, 1, 76), pictures, "3_island");
        // Once to get the felt off, and once for real.
        act(() -> RunSelfTest.click(live, SonarBridge.HALFWAY));
        waitTicks(100);
        click(live, SonarBridge.ISLAND);
        List<Vec3> way = SonarBridge.walk(true);
        for (int i = 0; i < way.size(); i++) {
            walk(live, way.get(i));
            if (i == 3 && pictures) quick("sonar_4_bridge");
            if (i == 3) act(() -> RunSelfTest.click(live, SonarBridge.HALFWAY));
        }
        walk(live, new Vec3(-8.5, 1, 80.5));
        check(on(() -> me().getY() - live.site.origin.getY()) > 0.9, "the robot fell off the bridge");
    }

    private static void tune(LiveSite live, boolean pictures) {
        SonarTune tune = on(() -> SonarTune.of(live));
        put(live, new Vec3(0.5, 1, 92));
        look(live, new Vec3(0, 3, 108), pictures, "5_chimes");
        List<int[]> ways = SonarTune.solutions();
        check(ways.size() == 1, "the tunes have " + ways.size() + " solutions");
        for (int rail = 0; rail < 4; rail++) {
            int r = rail;
            for (int i = 0; i < 4 && on(tune::stands)[r] != ways.get(0)[r]; i++) {
                act(() -> RunSelfTest.click(live, tune.foot(r)));
                waitTicks(2);
            }
        }
        for (int bell = 0; bell < 2; bell++) {
            int b = bell;
            put(live, new Vec3(bell == 0 ? -5 : 5, 1, bell == 0 ? 97 : 109));
            look(live, new Vec3(bell == 0 ? -12 : 12, 5, bell == 0 ? 97 : 109), pictures, "5_tune" + bell);
            click(live, SonarTune.bell(bell));
            until("tune " + bell, 160, () -> tune.right(b));
            if (pictures) quick("sonar_5_played" + bell);
        }
        check(on(() -> live.facts().has("sonar", "tune")), "both tunes are right and the door is shut");
    }

    private static void copy(LiveSite live, boolean pictures) {
        put(live, new Vec3(-2.5, 1, 163));
        look(live, new Vec3(-4, 0, 170), pictures, "6_copy");
        click(live, new BlockPos(-5, 2, 163));
        waitTicks(45);
        if (pictures) quick("sonar_6_picture");
        // One that isn't on the picture has to go.
        put(live, SonarCopy.middle(0, 0).add(0, 0.05, 0));
        waitTicks(20);
        check(on(() -> me().getY() - live.site.origin.getY()) < 0.5, "a wrong tile holds");
        put(live, new Vec3(7, 1, 163.5));
        look(live, new Vec3(6, 0, 170), pictures, "6_real");
        for (Vec3 tile : SonarCopy.walk()) walk(live, tile);
        walk(live, new Vec3(7, 1, 176.5));
        check(on(() -> me().getY() - live.site.origin.getY()) > 0.9, "the robot fell off the copy");
    }

    private static void click(LiveSite live, BlockPos at) {
        act(() -> RunSelfTest.click(live, at));
    }

    private static void put(LiveSite live, Vec3 local) {
        act(() -> live.run.teleport(me(), live.site.world(local), 0));
        waitTicks(6);
    }

    private static void look(LiveSite live, Vec3 local, boolean pictures, String name) {
        PlaygroundSelfTest.aimAt = () -> live.site.world(local);
        if (!pictures) return;
        waitTicks(25);
        quick("sonar_" + name);
    }

    private static void walk(LiveSite live, Vec3 local) {
        Vec3 to = live.site.world(local);
        PlaygroundSelfTest.aimAt = () -> to.add(0, 1.6, 0);
        waitTicks(4);
        PlaygroundSelfTest.holdForward = true;
        try {
            until("a walk to " + local, 300, () -> me().position().multiply(1, 0, 1).distanceTo(to.multiply(1, 0, 1)) < 0.8);
        } finally {
            PlaygroundSelfTest.holdForward = false;
        }
    }
}
