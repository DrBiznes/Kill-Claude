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
import com.killclaude.rooms.content.cold_storage.PoolMap;
import com.killclaude.rooms.content.cold_storage.PoolMap.Load;
import com.killclaude.rooms.content.cold_storage.PoolMap.State;
import com.killclaude.rooms.content.cold_storage.PoolMap.Step;
import com.killclaude.rooms.content.cold_storage.PoolPlay;
import com.killclaude.rooms.content.cold_storage.ThawShaft;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.Vec3;

/**
 * A robot solves Thaw's four puzzles: gradlew runRunSelfTest -Pboss=branch/thaw. It looks up the way of each pool, is put behind every
 * load by magic and pushes it with its sword, and walks over the shaft on real keys. Whole runs do it too, without the pictures.
 */
final class ThawRobot {
    private ThawRobot() {}

    static void branch(MinecraftServer server) {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), "cold_storage", RunSelfTest.SEED, StartingSet.BLADE, "branch/thaw"));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        waitTicks(60);
        puzzles(on(() -> RunManager.current().siteOf(me())), true);
        act(RunManager::quit);
        waitTicks(20);
    }

    static void puzzles(LiveSite live, boolean pictures) {
        pool(live, "r1", pictures);
        pool(live, "r2", pictures);
        shaft(live, pictures);
        pool(live, "r5", pictures);
        PlaygroundSelfTest.aimAt = null;
    }

    private static void put(LiveSite live, Vec3 local) {
        act(() -> live.run.teleport(me(), live.site.world(local), 0));
        waitTicks(6);
    }

    private static void picture(boolean pictures, String name) {
        if (!pictures) return;
        waitTicks(20);
        quick("thaw_" + name);
    }

    private static void lever(LiveSite live, PoolPlay pool) {
        RunSelfTest.click(live, pool.pool().levers().get(0));
    }

    private static void pool(LiveSite live, String id, boolean pictures) {
        PoolPlay pool = on(() -> PoolPlay.of(live, id));
        PoolMap map = pool.pool().map();
        Vec3 middle = Vec3.atLowerCornerOf(pool.pool().corner(map.cols / 2, map.rows / 2, map.high));
        Vec3 rim = new Vec3(0.5, pool.pool().feet(), pool.pool().z() - 4.5);
        put(live, rim);
        PlaygroundSelfTest.aimAt = () -> live.site.world(middle);
        picture(pictures, id + "_0");
        int nth = 0;
        for (Step step : map.solve(null)) {
            nth++;
            if (step.isPush()) push(live, pool, step);
            else freeze(live, pool, step);
            if (pictures) {
                put(live, rim);
                PlaygroundSelfTest.aimAt = () -> live.site.world(middle);
                picture(true, id + "_" + nth);
            }
        }
        // What floats over its plate goes down with the water.
        until("the door of " + id, 400, () -> live.facts().has("thaw", id));
        BlockPos door = live.site.doors.get(pool.pool().out()).cells().get(0);
        check(on(() -> live.level.getBlockState(live.site.world(door)).isAir()), id + " is solved and its door is shut");
        act(() -> RunSelfTest.click(live, pool.pool().reset()));
        check(on(pool::state).equals(map.start()), "the reset of " + id + " leaves " + on(pool::state));
        log("  thaw {}: solved in {} steps", id, nth);
    }

    private static void freeze(LiveSite live, PoolPlay pool, Step step) {
        put(live, new Vec3(0.5, pool.pool().feet(), pool.pool().z() - 4.5));
        if (pool.pool().map().zones == 1) {
            if (on(pool::state).frozen() == 0) act(() -> lever(live, pool));
            check(on(pool::state).frozen() == -1, "the lever did not thaw the pool");
            // Where the water stands still, letting it go is all there is to do.
            if (!pool.pool().climbs()) return;
        }
        until("the water at " + step.level(), 600, () -> {
            if (pool.level(step.zone()) != step.level() || pool.busy()) return false;
            lever(live, pool);
            return true;
        });
        State now = on(pool::state);
        check(now.frozen() == step.zone() && now.level() == step.level(), "froze as " + now + " and not as " + step);
    }

    private static void push(LiveSite live, PoolPlay pool, Step step) {
        PoolMap map = pool.pool().map();
        State before = on(pool::state), wanted = map.push(before, step.load(), step.dx(), step.dz());
        Load load = before.loads().get(step.load());
        int col = load.col() - step.dx(), row = load.row() - step.dz();
        // Somebody on the rim stands a block over the highest ice.
        boolean rim = col < 0 || row < 0 || col >= map.cols || row >= map.rows;
        int up = rim ? map.high + 1 : Math.max(before.level(), map.cell(col, row).h());
        put(live, Vec3.atLowerCornerOf(pool.pool().corner(col, row, up)).add(1, 0, 1));
        Vec3 aim = Vec3.atLowerCornerOf(pool.pool().corner(load.col(), load.row(), before.level())).add(1, 1.2, 1);
        PlaygroundSelfTest.aimAt = () -> live.site.world(aim);
        waitTicks(8);
        for (int i = 0; i < 4 && on(pool::state).equals(before); i++) {
            RunSelfTest.clickAttack = true;
            waitTicks(12);
        }
        check(on(pool::state).equals(wanted), step + " led to " + on(pool::state) + " and not to " + wanted);
        until("the load to lie still", 100, () -> !pool.busy());
        waitTicks(6);
    }

    private static void shaft(LiveSite live, boolean pictures) {
        ThawShaft shaft = on(() -> ThawShaft.of(live));
        BlockPos near = new BlockPos(-4, 1, 104), island = new BlockPos(2, 1, 115);
        put(live, new Vec3(0.5, 1, 103.5));
        PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(0.5, 1, 118));
        until("the shaft", 200, () -> live.bodyId("shaft_2") != null);
        picture(pictures, "r3_0");
        act(() -> RunSelfTest.click(live, near));
        waitTicks(30);
        picture(pictures, "r3_1");
        turns(live, shaft, "turning");
        stop(live, shaft, near, () -> shaft.inLine(0));
        waitTicks(20);
        turns(live, shaft, "stopped");
        picture(pictures, "r3_2");
        walk(live, new Vec3(0.5, 1, 115.5));
        act(() -> RunSelfTest.click(live, island));
        waitTicks(10);
        stop(live, shaft, island, () -> shaft.inLine(1) && shaft.inLine(2));
        waitTicks(20);
        picture(pictures, "r3_3");
        check(on(() -> live.facts().has("thaw", "r3")), "the shaft is in line and its door is shut");
        walk(live, new Vec3(0.5, 1, 134.5));
        log("  thaw r3: over the shaft on foot");
    }

    /** The pieces themselves, not only what the room thinks of them: one that touches an edge jams. */
    private static void turns(LiveSite live, ThawShaft shaft, String when) {
        for (int i = 0; i < 3; i++) {
            int piece = i;
            double[] now = on(() -> new double[] {SableBridge.yaw(live.level, live.bodyId("shaft_" + piece)), shaft.angle(piece)});
            // Which way a body counts its turn is Sable's business.
            double behind = Math.min(Math.abs(ThawShaft.off(now[0] - now[1])), Math.abs(ThawShaft.off(now[0] + now[1])));
            check(behind < 0.25, "piece " + i + " of the shaft, " + when + ", is " + Math.toDegrees(behind) + " degrees from where it should be");
        }
    }

    private static void stop(LiveSite live, ThawShaft shaft, BlockPos lever, java.util.function.BooleanSupplier when) {
        until("the shaft in line", 600, () -> {
            if (!when.getAsBoolean()) return false;
            RunSelfTest.click(live, lever);
            return shaft.frozen();
        });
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
        check(Math.abs(on(() -> me().getY()) - to.y) < 0.3, "it fell on the way to " + local);
    }
}
