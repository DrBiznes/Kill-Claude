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
import com.killclaude.physics.Push;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.sled.Sled;
import com.killclaude.physics.sled.Sledding;
import com.killclaude.physics.sled.Trough;
import com.killclaude.physics.yacht.Rut;
import com.killclaude.rooms.content.cold_storage.ColdSled;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Tries what lies about in Cold Storage. Part of {@link RunSelfTest}. */
final class ColdRobot {
    private ColdRobot() {}

    /** Sends the three curling stones down the sheet, the middle one round the snowman first, and sees the case open. */
    static void curling(Run run, Consumer<String> picture) {
        LiveSite hub = run.hub();
        if (!hub.site.doors.containsKey("curling_case")) return;
        BlockPos pane = hub.site.doors.get("curling_case").cells().getFirst(), first = hub.site.bodies.get("curling_0").from();
        check(on(() -> !hub.level.getBlockState(hub.site.world(pane)).isAir()), "the curling case is open before anybody played");
        act(() -> run.teleport(me(), hub.site.world(Vec3.atBottomCenterOf(first.offset(6, 0, 3))), 180));
        until("the curling stones", 100, () -> hub.bodyId("curling_0") != null && hub.bodyId("curling_1") != null && hub.bodyId("curling_2") != null);
        waitTicks(20);
        int[] order = {1, 2, 0};
        double[] aside = {0, 0.12, -0.1};
        for (int i : order) {
            UUID stone = on(stone(hub, i));
            act(() -> Push.at(hub.level, stone, SableBridge.position(hub.level, stone), new Vec3(aside[i], 0, -1).normalize().scale(3), me()));
            waitTicks(120);
            log("  curling stone {} lies at {}", i + 1, on(whereabouts(hub, i)));
        }
        picture.accept("curling");
        for (int i = 0; i < 3; i++) {
            Vec3 at = on(whereabouts(hub, i));
            log("  in the end stone {} lies at {}", i + 1, at);
        }
        until("the curling case to open", 60, () -> hub.level.getBlockState(hub.site.world(pane)).isAir());
        log("  three stones in the ring open the case");
    }

    /** The sled is there once somebody comes near, and nothing stands in its way. */
    static void sledThere(Run run) {
        LiveSite hub = run.hub();
        if (!hub.site.id.equals("cold_storage")) return;
        Vec3 start = ColdSled.rut().at(0);
        act(() -> run.teleport(me(), hub.site.world(start.add(6, 0.1, 0)), 90));
        until("the sled", 200, () -> ColdSled.sled(hub) != null);
        waitTicks(60);
        List<String> way = on(() -> Trough.inTheWay(ColdSled.rut().moved(Vec3.atLowerCornerOf(hub.site.origin)), hub.level));
        check(way.isEmpty(), "in the sled's way: " + way);
    }

    /**
     * Rides it up the glacier and down again without a key, and is still on it at the end. In a run of its own at normal
     * speed, because the pictures and the rider should be what a person gets.
     */
    static void sled() {
        act(() -> RunSelfTest.server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(RunSelfTest.server, List.of(me()), "cold_storage", RunSelfTest.SEED, StartingSet.BLADE, "place/sled"));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        Run run = RunManager.current();
        waitTicks(300);
        ride(run, RunSelfTest::quick);
        act(RunManager::quit);
        waitTicks(60);
        check(on(() -> PhysicsRegistry.bodies(RunSelfTest.server.getLevel(KcIds.RUN), "cold_storage/sled").isEmpty()), "the sled is left behind after the run");
    }

    private static void ride(Run run, Consumer<String> picture) {
        sledThere(run);
        LiveSite hub = run.hub();
        Vec3 start = ColdSled.rut().at(0);
        Sled sled = on(() -> ColdSled.sled(hub));
        act(() -> run.teleport(me(), hub.site.world(start.add(0, 0.1, 0)), 180));
        waitTicks(20);
        for (Sledding.Phase to : new Sledding.Phase[] {Sledding.Phase.TOP, Sledding.Phase.BOTTOM}) {
            check(on(() -> sled.crew(hub.level).contains(me())), "not on the sled before it goes to the " + to);
            act(() -> me().gameMode.useItemOn(me(), hub.level, me().getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(sled.bell().getCenter(), Direction.UP, sled.bell(), false)));
            waitTicks(4);
            check(on(() -> !sled.sledding().lies()), "its bell doesn't send it off");
            double fastest = 0;
            for (int i = 0; i < 100 && on(() -> !sled.sledding().lies()); i++) {
                waitTicks(10);
                fastest = Math.max(fastest, on(() -> sled.sledding().speed()));
                if (!on(() -> sled.crew(hub.level).contains(me()))) throw new RunSelfTest.Failed("fell off the sled at " + on(() -> sled.sledding().along()) + ", " + on(() -> sled.onDeck(hub.level, me().position())));
                double off = on(() -> sled.off(hub.level));
                if (off > 2) throw new RunSelfTest.Failed("the sled is held up, " + off + " blocks behind, at " + on(() -> sled.sledding().along()));
                if (i % 9 == 5) picture.accept("sled_" + to.name().toLowerCase(java.util.Locale.ROOT) + "_" + i);
            }
            check(on(() -> sled.sledding().phase()) == to, "the sled doesn't get to the " + to);
            log("  the sled is at the {}, at most {} blocks a second", to, fastest);
        }
    }

    private static java.util.function.Supplier<UUID> stone(LiveSite hub, int i) {
        return () -> hub.bodyId("curling_" + i);
    }

    private static java.util.function.Supplier<Vec3> whereabouts(LiveSite hub, int i) {
        return () -> SableBridge.position(hub.level, hub.bodyId("curling_" + i)).subtract(Vec3.atLowerCornerOf(hub.site.origin));
    }
}
