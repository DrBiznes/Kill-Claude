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
import com.killclaude.rooms.content.cache.PumpRaft;
import com.killclaude.rooms.content.cache.PumpTanks;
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
 * A robot goes up The Pump House: gradlew runRunSelfTest -Pboss=branch/pump_house -Pmap=cache. It pours the tanks by the shortest way,
 * rides the raft and runs from valve to valve on real keys, hitting each with its sword. Whole runs do it too, without the pictures.
 */
final class PumpRobot {
    private PumpRobot() {}

    private static final int CX = 98, CZ = -14, FLOOR = 47, RISE = 14;

    static void branch(MinecraftServer server) {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), "cache", RunSelfTest.SEED, StartingSet.BLADE, "branch/pump_house"));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        waitTicks(60);
        Run run = RunManager.current();
        climb(run, run.hub(), true);
        until("The Siphon", 300, () -> run.hub().fighting("pump_boss"));
        look(run.hub(), new Vec3(CX, FLOOR + 2 * RISE + 1, CZ), true, "9_boss");
        act(RunManager::quit);
        waitTicks(20);
        PlaygroundSelfTest.aimAt = null;
    }

    static void climb(Run run, LiveSite live, boolean pictures) {
        MinecraftServer server = live.level.getServer();
        float fast = on(() -> server.tickRateManager().tickrate());
        act(() -> server.tickRateManager().setTickRate(20));
        tanks(live, pictures);
        ride(run, live, 0, pictures);
        until("the gallery's fight", 100, () -> live.fighting("pump_gallery"));
        look(live, new Vec3(CX + 10, FLOOR + RISE + 1, CZ), pictures, "5_gallery");
        slay("the gallery", run, live, () -> live.isCleared("pump_gallery"));
        ride(run, live, 1, pictures);
        act(() -> server.tickRateManager().setTickRate(fast));
    }

    private static void tanks(LiveSite live, boolean pictures) {
        PumpTanks tanks = on(() -> PumpTanks.of(live));
        BlockPos middle = new BlockPos(CX, FLOOR, CZ);
        put(live, new Vec3(CX - 9.5, FLOOR, CZ + 0.5));
        look(live, new Vec3(CX + 10, FLOOR + 4, CZ), pictures, "0_door");
        put(live, new Vec3(CX - 4.5, FLOOR, CZ - 3.5));
        look(live, new Vec3(CX + 4, FLOOR + 3, CZ + 11), pictures, "1_tanks");
        int nth = 0;
        for (int[] pour : PumpTanks.solve(on(tanks::holds))) {
            check(!on(() -> live.facts().has("pump_house", "tanks")), "solved after " + nth + " pours already");
            nth++;
            act(() -> RunSelfTest.click(live, PumpTanks.valve(middle, pour[0], pour[1])));
            check(on(tanks::busy), "valve " + pour[0] + pour[1] + " pours nothing");
            until("the pouring", 200, () -> !tanks.busy());
            if (nth == 4 && pictures) quick("pump_2_pours");
        }
        check(on(() -> live.facts().has("pump_house", "tanks")), "the tanks are right and the pump does not know");
        log("  pump house: the tanks took {} pours", nth);
    }

    private static void ride(Run run, LiveSite live, int nth, boolean pictures) {
        PumpRaft raft = on(() -> PumpRaft.of(live));
        put(live, new Vec3(CX + 0.5, FLOOR + nth * RISE + 0.1, CZ + 2.5));
        double before = on(raft::height);
        act(() -> RunSelfTest.click(live, new BlockPos(CX - 9, FLOOR + nth * RISE + 1, CZ + 4)));
        check(on(raft::rides), "the handle did not start the raft");
        long began = on(() -> live.level.getGameTime());
        int shut = 0, shots = 0, overboard = 0;
        while (on(raft::rides)) {
            if (on(() -> live.level.getGameTime()) - began > 2400) throw new RunSelfTest.Failed("the raft hangs at " + on(raft::height) + ", leaks " + on(raft::leaks));
            double feet = on(() -> me().getY() - live.site.origin.getY()) - FLOOR;
            if (Math.abs(feet - on(raft::height)) > 1.5) overboard++;
            List<BlockPos> leaks = on(raft::leaks);
            if (leaks.isEmpty()) {
                PlaygroundSelfTest.holdForward = false;
                String fight = nth == 0 ? "pump_rise1" : "pump_rise2";
                if (on(raft::height) - before > 10 && !on(() -> live.isCleared(fight))) slay(fight, run, live, () -> live.isCleared(fight));
                waitTicks(2);
                continue;
            }
            if (pictures && shots < leaks.size() && leaks.size() > 1) {
                shots = leaks.size();
                waitTicks(10);
                quick("pump_" + (nth == 0 ? "3" : "7") + "_leak" + shots);
            }
            BlockPos valve = leaks.get(0);
            shutOne(live, raft, valve);
            shut++;
        }
        waitTicks(10);
        double feet = on(() -> me().getY() - live.site.origin.getY()) - FLOOR - (nth + 1) * RISE;
        check(Math.abs(feet) < 0.3, "after the ride the robot stands " + feet + " over the floor");
        log("  pump house: ride {} took {} ticks and {} valves; seen in the water {} times", nth + 1, on(() -> live.level.getGameTime()) - began, shut, overboard);
    }

    /** Runs to it and swings until it is shut. */
    private static void shutOne(LiveSite live, PumpRaft raft, BlockPos valve) {
        Vec3 at = live.site.world(Vec3.atCenterOf(valve));
        PlaygroundSelfTest.aimAt = () -> at;
        waitTicks(2);
        PlaygroundSelfTest.holdForward = true;
        try {
            until("a run to the valve", 200, () -> me().getEyePosition().multiply(1, 0, 1).distanceTo(at.multiply(1, 0, 1)) < 3.6);
        } catch (RunSelfTest.Failed stuck) {
            Vec3 stands = me().position().subtract(Vec3.atLowerCornerOf(live.site.origin));
            throw new RunSelfTest.Failed(stuck.getMessage() + " at " + valve + ": the robot is at " + stands + ", the raft at " + on(raft::height)
                    + ", in water " + me().isInWater() + ", against a wall " + me().horizontalCollision);
        } finally {
            PlaygroundSelfTest.holdForward = false;
        }
        for (int i = 0; i < 10 && on(raft::leaks).contains(valve); i++) {
            RunSelfTest.clickAttack = true;
            waitTicks(5);
        }
        check(!on(raft::leaks).contains(valve), "the sword does not shut the valve at " + valve);
    }

    private static void put(LiveSite live, Vec3 local) {
        act(() -> live.run.teleport(me(), live.site.world(local), 0));
        waitTicks(6);
    }

    private static void look(LiveSite live, Vec3 local, boolean pictures, String name) {
        PlaygroundSelfTest.aimAt = () -> live.site.world(local);
        if (!pictures) return;
        waitTicks(25);
        quick("pump_" + name);
    }
}
