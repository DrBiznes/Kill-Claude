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
import com.killclaude.rooms.content.branches.finders_keepers.LostScales;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.Vec3;

/** A robot in Finders Keepers: gradlew runRunSelfTest -Pboss=branch/finders_keepers -Pmap=cache. It rides the turntable both ways and finds the brass thing with two weighings. */
final class FindersRobot {
    private FindersRobot() {}

    static void branch(MinecraftServer server) {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), "cache", RunSelfTest.SEED, StartingSet.BLADE, "branch/finders_keepers"));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        waitTicks(60);
        Run run = RunManager.current();
        LiveSite live = on(() -> run.sites().stream().filter(s -> s.site.id.equals("finders_keepers")).findFirst().orElseThrow());
        puzzles(live, true);
        put(live, new Vec3(0.5, 1, 124));
        look(live, new Vec3(0, 1, 136), true, "3_heist");
        slay("the turntable", run, live, () -> live.isCleared("turntable"));
        act(RunManager::quit);
        waitTicks(20);
        PlaygroundSelfTest.aimAt = null;
    }

    static void puzzles(LiveSite live, boolean pictures) {
        MinecraftServer server = live.level.getServer();
        float fast = on(() -> server.tickRateManager().tickrate());
        act(() -> server.tickRateManager().setTickRate(20));
        if (pictures) {
            // Its fight would be in the way of a whole run's.
            double one = carried(live);
            click(live, new BlockPos(0, 2, 125));
            double other = carried(live);
            check(one > 1 && other < -1, "the turntable carries " + one + ", and turned round " + other);
            look(live, new Vec3(0, 1, 136), true, "0_table");
        }
        scales(live, pictures);
        act(() -> server.tickRateManager().setTickRate(fast));
        PlaygroundSelfTest.aimAt = null;
    }

    /** How far south a second on its east side takes somebody. */
    private static double carried(LiveSite live) {
        put(live, new Vec3(5.5, 1, 136.5));
        double from = on(() -> me().getZ());
        waitTicks(20);
        return on(() -> me().getZ()) - from;
    }

    private static void scales(LiveSite live, boolean pictures) {
        LostScales scales = on(() -> LostScales.of(live));
        put(live, new Vec3(0.5, 1, 162));
        look(live, new Vec3(-7, 4, 170), pictures, "1_scales");
        look(live, new Vec3(8, 2, 169), pictures, "1_things");
        for (int i = 0; i < 6; i++) move(live, scales, i, i < 3 ? 1 : 2);
        click(live, LostScales.handle());
        waitTicks(5);
        look(live, new Vec3(-7, 4, 168), pictures, "2_weighed");
        // The light side has it.
        int down = on(scales::down), three = down == 0 ? 6 : down == 1 ? 3 : 0;
        for (int i = 0; i < 9; i++) move(live, scales, i, i == three ? 1 : i == three + 1 ? 2 : 0);
        click(live, LostScales.handle());
        waitTicks(5);
        down = on(scales::down);
        int brass = three + (down == 0 ? 2 : down == 1 ? 1 : 0);
        for (int i = 0; i < 9; i++) move(live, scales, i, i == brass ? 1 : 0);
        check(!on(() -> live.facts().has("finders_keepers", "scales")), "the scales are done before anybody rang");
        click(live, LostScales.bell());
        waitTicks(5);
        check(on(() -> live.facts().has("finders_keepers", "scales")), "two weighings did not find the brass thing");
        log("  finders keepers: the brass thing was number {}", brass);
    }

    private static void move(LiveSite live, LostScales scales, int thing, int to) {
        for (int i = 0; i < 3 && on(() -> scales.side(thing)) != to; i++) act(() -> RunSelfTest.click(live, scales.where(thing)));
        check(on(() -> scales.side(thing)) == to, "thing " + thing + " does not get to " + to);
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
        quick("finders_" + name);
    }
}
