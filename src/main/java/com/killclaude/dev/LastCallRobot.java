package com.killclaude.dev;

import static com.killclaude.dev.RunSelfTest.act;
import static com.killclaude.dev.RunSelfTest.check;
import static com.killclaude.dev.RunSelfTest.log;
import static com.killclaude.dev.RunSelfTest.me;
import static com.killclaude.dev.RunSelfTest.on;
import static com.killclaude.dev.RunSelfTest.quick;
import static com.killclaude.dev.RunSelfTest.until;
import static com.killclaude.dev.RunSelfTest.waitTicks;

import com.killclaude.physics.PhysicsTuning;
import com.killclaude.physics.GrabController;
import com.killclaude.physics.SableBridge;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.Combat;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.boss.PlayerPianoEntity;
import com.killclaude.KcIds;
import com.killclaude.items.tool.ToolServer;
import com.killclaude.rooms.content.frontier.hidden.last_call.LastCall;
import com.killclaude.rooms.content.frontier.hidden.last_call.LastCallStation;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.style.HeldPlates;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.Vec3;

/**
 * A robot takes Tool Use at the door of Last Call, fights its three rooms, lifts the stockroom's shutter with two kegs and beats
 * The Player Piano: gradlew runRunSelfTest -Pboss=branch/last_call.
 */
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
            if (fight.id().equals("piano")) {
                stock(run, live);
                piano(run, live);
            }
            RunSelfTest.fights(run, live, f -> f == fight);
            waitTicks(40);
            quick("last_call_" + fight.id());
            check(on(() -> live.isCleared(fight.id())), "the fight " + fight.id() + " was not won");
            for (String door : fight.opens()) check(!shut(live, door), "the fight " + fight.id() + " is won and " + door + " is shut");
        }
        check(on(() -> !LastCall.lidShut(live)), "the piano is free and the shutter is still over it");
        log("  last call: five rooms done, the way to the wool is open");
        act(RunManager::quit);
        waitTicks(20);
    }

    /** The four buttons of its playground page start where they say: gradlew runRunSelfTest -Pboss=buttons/last_call. */
    static void buttons(MinecraftServer server) {
        act(() -> server.tickRateManager().setTickRate(20));
        for (int wave = 0; wave <= PlayerPianoEntity.ROUNDS; wave++) {
            int asked = wave;
            act(() -> LastCallStation.start(me(), asked, asked == 0));
            until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
            Run run = RunManager.current();
            LiveSite live = on(() -> run.sites().stream().filter(s -> s.site.id.equals(LastCall.ID)).findFirst().orElseThrow());
            waitTicks(60);
            check(on(() -> ToolServer.has(me())), "button " + wave + " starts without Tool Use");
            check(on(() -> live.isCleared("bar")), "button " + wave + " asks for the fight in the bar");
            if (wave == 0) {
                Vec3 at = on(() -> me().position().subtract(origin(live)));
                check(at.z > 140 && at.z < 166, "the stockroom's button leads to " + at);
                check(shut(live, "stock_out"), "the stockroom's button starts with its shutter up");
                quick("last_call_button_stock");
            } else {
                Vec3 stand = live.site.world(new Vec3(0.5, 1, 205.5));
                act(() -> run.teleport(me(), stand, 0));
                until("The Player Piano", 800, () -> RunSelfTest.enemies(live.level).stream().anyMatch(e -> e instanceof PlayerPianoEntity p && !p.entering()));
                waitTicks(20);
                int round = on(() -> RunSelfTest.enemies(live.level).stream().filter(e -> e instanceof PlayerPianoEntity).map(e -> ((PlayerPianoEntity) e).round()).findFirst().orElse(-1));
                check(round == asked, "button " + wave + " starts round " + round);
                check(on(() -> LastCall.lidShut(live)) == (wave == 3), "round " + wave + " begins with the wrong top");
                quick("last_call_button_wave_" + wave);
            }
            log("  last call: button {} starts where it says", wave);
            act(RunManager::quit);
            until("the way back", 800, () -> RunManager.current() == null && me().level().dimension() != KcIds.RUN);
            waitTicks(40);
        }
    }

    /**
     * The stockroom, all by hand with Tool Use: the first keg onto the locker's plate, the second out of the locker and onto a plate
     * before the shutter, and the first one moved to the other. The shutter goes up, and stays up once the robot is through.
     */
    private static void stock(Run run, LiveSite live) {
        PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(0.5, 2, 167.5));
        act(() -> run.teleport(me(), live.site.world(new Vec3(0.5, 1, 141.5)), 0));
        until("the stockroom's kegs", 400, () -> live.bodyId("stock_0") != null && live.bodyId("stock_1") != null);
        waitTicks(20);
        quick("last_call_stock");
        check(shut(live, "stock_out") && shut(live, "locker"), "a shutter in the stockroom is up before a keg was moved");
        carry(run, live, "stock_0", "locker_plate", new Vec3(-5.5, 2.4, 147.5), new Vec3(0.5, 1, 148), new Vec3(-2.5, 1, 147.5));
        until("the locker to open", 100, () -> !shutNow(live, "locker"));
        PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(9.5, 1.5, 147.5));
        act(() -> run.teleport(me(), live.site.world(new Vec3(2.5, 1, 145.5)), -90));
        waitTicks(12);
        quick("last_call_stock_locker");
        carry(run, live, "stock_1", "treadle_1", new Vec3(6.5, 2.4, 158.5), new Vec3(5.5, 1, 147.5), new Vec3(6.5, 1, 151.5), new Vec3(6.5, 1, 155.5));
        check(shut(live, "stock_out"), "one keg of two lifted the shutter");
        carry(run, live, "stock_0", "treadle_0", new Vec3(-5.5, 2.4, 158.5), new Vec3(-2.5, 1, 147.5), new Vec3(-2.5, 1, 151.5), new Vec3(-5.5, 1, 155.5));
        until("the shutter to go up", 200, () -> !shutNow(live, "stock_out"));
        check(shut(live, "locker"), "the locker stands open without its keg");
        PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(0.5, 2, 167.5));
        act(() -> run.teleport(me(), live.site.world(new Vec3(0.5, 1, 151.5)), 0));
        waitTicks(12);
        quick("last_call_stock_open");
        act(() -> run.teleport(me(), live.site.world(new Vec3(0.5, 1, 168.5)), 0));
        until("the shutter to stay up", 200, () -> live.facts().has(HeldPlates.FACT, "treadle_0"));
        PlaygroundSelfTest.aimAt = null;
    }

    /** Takes hold of a keg from the first of these spots, walks along the others looking at the plate, and lets go. No keg is put anywhere for the robot. */
    private static void carry(Run run, LiveSite live, String keg, String plate, Vec3 onto, Vec3... way) {
        java.util.UUID id = live.bodyId(keg);
        PlaygroundSelfTest.aimAt = () -> SableBridge.position(live.level, id);
        act(() -> run.teleport(me(), live.site.world(way[0]), 0));
        waitTicks(12);
        check(on(() -> GrabController.grab(me())), "no grip on " + keg);
        PlaygroundSelfTest.aimAt = () -> live.site.world(onto);
        waitTicks(12);
        for (int leg = 1; leg < way.length; leg++) {
            Vec3 from = way[leg - 1], to = way[leg];
            int hops = (int) Math.ceil(from.distanceTo(to) / 0.4);
            for (int hop = 1; hop <= hops; hop++) {
                Vec3 spot = from.lerp(to, hop / (double) hops);
                act(() -> run.teleport(me(), live.site.world(spot), me().getYRot()));
                waitTicks(2);
            }
        }
        waitTicks(20);
        quick("last_call_stock_" + plate);
        act(() -> GrabController.release(me()));
        waitTicks(20);
        Vec3 lies = on(() -> SableBridge.position(live.level, id).subtract(origin(live)));
        log("  last call: {} let go over {} lies at {}", keg, plate, lies);
        check(on(() -> HeldPlates.down(live, plate)), keg + " was carried to " + plate + " by hand and doesn't hold it down: it lies at " + lies);
    }

    /**
     * The Player Piano: the robot stands through a tune, then throws a real keg into its top with Tool Use and hits it while its
     * roll is torn. A throw that misses is made good by a keg that is driven there. In round 2 that takes two, and in round 3 two
     * more kegs are set on the pedals first, and again whenever it has stamped one off.
     */
    private static void piano(Run run, LiveSite live) {
        // Seven blocks before the piano, with two kegs in reach.
        Vec3 stand = live.site.world(new Vec3(0.5, 1, 217.5));
        act(() -> run.teleport(me(), stand, 0));
        until("The Player Piano", 800, () -> {
            if (RunSelfTest.ticks % 40 == 0) run.teleport(me(), stand, 0);
            return RunSelfTest.enemies(live.level).stream().anyMatch(e -> e instanceof PlayerPianoEntity p && p.getEnemyState() != EnemyState.SPAWNING && !p.waits());
        });
        PlayerPianoEntity boss = on(() -> (PlayerPianoEntity) RunSelfTest.enemies(live.level).stream().filter(e -> e instanceof PlayerPianoEntity).findFirst().orElseThrow());
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        java.util.Set<String> shots = new java.util.HashSet<>();
        int began = RunSelfTest.ticks, keg = 0, flung = 0, byHand = 0, pedals = 0;
        while (!on(boss::isFreed)) {
            if (RunSelfTest.ticks - began > 6000) throw new RunSelfTest.Failed("the piano: stuck in round " + on(() -> boss.round() + " " + boss.getEnemyState()) + " after " + flung + " kegs, torn " + on(boss::torn));
            EnemyState state = on(boss::getEnemyState);
            int round = on(boss::round);
            if (state == EnemyState.STUNNED) {
                if (shots.add("down" + round)) quick("last_call_piano_r" + round + "_torn");
                act(() -> Combat.api().damage(DamageEvent.of(me(), boss, KcIds.id("selftest"), DamageEvent.Kind.MELEE, 30).noCrit().hitStop(0)));
                waitTicks(8);
                continue;
            }
            if (state == EnemyState.ATTACK && on(boss::into) > 50 && shots.add("plays" + round)) quick("last_call_piano_r" + round + "_plays");
            if (round == 3 && on(() -> LastCall.lidShut(live))) {
                if (shots.add("shutter")) {
                    PlaygroundSelfTest.aimAt = () -> boss.top();
                    act(() -> run.teleport(me(), live.site.world(new Vec3(0.5, 1, 208.5)), 0));
                    waitTicks(12);
                    quick("last_call_piano_r3_shutter");
                }
                // Kegs 4 and 5 are the pedals' own. Whichever pedal is bare gets its keg again.
                for (int i = 0; i < 2; i++) {
                    int pedal = i;
                    if (on(() -> HeldPlates.down(live, "pedal_" + pedal))) continue;
                    act(() -> live.putBody("piano_" + (4 + pedal), live.site.world(new net.minecraft.core.BlockPos(pedal == 0 ? -9 : 9, 2, 218))));
                    pedals++;
                }
                until("the piano's shutter to go up", 200, () -> !LastCall.lidShut(live) || boss.isFreed());
                if (shots.add("lifted")) {
                    waitTicks(12);
                    quick("last_call_piano_r3_lifted");
                    act(() -> run.teleport(me(), stand, 0));
                }
                PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
            }
            if (state == EnemyState.RECOVER) {
                // By hand first: look at the nearest keg, grab it with Tool Use, look at the open top, throw.
                Vec3 eye = on(() -> me().getEyePosition());
                java.util.UUID near = null;
                double best = PhysicsTuning.GRAB_RANGE - 1;
                for (int i = 0; i < 4; i++) {
                    java.util.UUID id = live.bodyId("piano_" + i);
                    Vec3 at = id == null ? null : on(() -> SableBridge.position(live.level, id));
                    if (at != null && at.distanceTo(eye) < best) {
                        best = at.distanceTo(eye);
                        near = id;
                    }
                }
                int before = on(() -> boss.torn() + boss.dents());
                if (near != null) {
                    java.util.UUID keg0 = near;
                    PlaygroundSelfTest.aimAt = () -> SableBridge.position(live.level, keg0);
                    waitTicks(6);
                    boolean grabbed = on(() -> GrabController.grab(me()));
                    PlaygroundSelfTest.aimAt = () -> boss.top().add(0, 0.8, 0);
                    waitTicks(14);
                    if (grabbed && shots.add("holds")) quick("last_call_piano_holds_a_keg");
                    Vec3 from = on(() -> SableBridge.position(live.level, keg0));
                    if (grabbed) act(() -> GrabController.launch(me()));
                    // How near the open top it came, for the log.
                    double nearest = 99;
                    Vec3 where = from;
                    for (int i = 0; i < 16; i++) {
                        Vec3 at = on(() -> SableBridge.position(live.level, keg0));
                        if (at != null && at.distanceTo(boss.top()) < nearest) {
                            nearest = at.distanceTo(boss.top());
                            where = at;
                        }
                        waitTicks(1);
                    }
                    if (on(() -> boss.torn() + boss.dents()) > before) byHand++;
                    else log("  last call: a throw by hand missed (grabbed {}, the keg was {} away): thrown from {}, nearest {} at {}, its top is {}", grabbed, best, from.subtract(origin(live)), nearest, where.subtract(origin(live)), boss.top().subtract(origin(live)));
                    PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
                }
                // If the hand missed, a keg is driven there, so that the fight goes on.
                java.util.UUID body = on(() -> boss.torn() + boss.dents()) > before || on(boss::getEnemyState) != EnemyState.RECOVER ? null : live.bodyId("piano_" + keg++ % 4);
                if (body != null) {
                    flung++;
                    for (int i = 0; i < 30 && on(boss::getEnemyState) == EnemyState.RECOVER; i++) {
                        act(() -> SableBridge.drive(live.level, body, null, boss.top(), 0, 0, 0, 0.05, 14, 3));
                        waitTicks(1);
                    }
                }
            }
            waitTicks(2);
        }
        log("  last call: the piano's roll was torn {} times and half torn {} times: {} kegs thrown by hand with Tool Use, {} driven there; {} kegs set on pedals, {} stamps, {} kegs at its shut top",
                on(boss::torn), on(boss::dents), byHand, flung, pedals, on(boss::stamps), on(boss::bounced));
        check(on(boss::torn) >= 3, "kegs did not tear its roll: torn " + on(boss::torn));
        check(on(boss::dents) >= 1, "round 2 was won with one keg");
        check(pedals >= 2, "round 3 was won with bare pedals");
        check(byHand > 0, "no keg thrown by hand reached its top");
        PlaygroundSelfTest.aimAt = null;
        waitTicks(100);
    }

    private static Vec3 origin(LiveSite live) {
        return Vec3.atLowerCornerOf(live.site.origin);
    }

    private static boolean shut(LiveSite live, String door) {
        return on(() -> shutNow(live, door));
    }

    /** On the server's own thread. */
    private static boolean shutNow(LiveSite live, String door) {
        return !live.level.getBlockState(live.site.world(live.site.doors.get(door).cells().getFirst())).isAir();
    }
}
