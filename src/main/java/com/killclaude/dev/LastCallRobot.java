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
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.Vec3;

/** A robot takes Tool Use at the door of Last Call and fights its four rooms to the wool: gradlew runRunSelfTest -Pboss=branch/last_call. */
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
            if (fight.id().equals("piano")) piano(run, live);
            RunSelfTest.fights(run, live, f -> f == fight);
            waitTicks(40);
            quick("last_call_" + fight.id());
            check(on(() -> live.isCleared(fight.id())), "the fight " + fight.id() + " was not won");
            for (String door : fight.opens()) check(!shut(live, door), "the fight " + fight.id() + " is won and " + door + " is shut");
        }
        log("  last call: four rooms won, the way to the wool is open");
        act(RunManager::quit);
        waitTicks(20);
    }

    /**
     * The Player Piano: the robot stands through a tune, then flings a real keg into its top and hits it while its roll is torn.
     * The keg is driven there, not thrown by a hand.
     */
    private static void piano(Run run, LiveSite live) {
        // Seven blocks before the piano, with two kegs in reach.
        Vec3 stand = live.site.world(new Vec3(0.5, 1, 183.5));
        act(() -> run.teleport(me(), stand, 0));
        until("The Player Piano", 800, () -> {
            if (RunSelfTest.ticks % 40 == 0) run.teleport(me(), stand, 0);
            return RunSelfTest.enemies(live.level).stream().anyMatch(e -> e instanceof PlayerPianoEntity p && p.getEnemyState() != EnemyState.SPAWNING && !p.waits());
        });
        PlayerPianoEntity boss = on(() -> (PlayerPianoEntity) RunSelfTest.enemies(live.level).stream().filter(e -> e instanceof PlayerPianoEntity).findFirst().orElseThrow());
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        java.util.Set<String> shots = new java.util.HashSet<>();
        int began = RunSelfTest.ticks, keg = 0, flung = 0, byHand = 0;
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
            if (state == EnemyState.RECOVER) {
                // By hand first: look at the nearest keg, grab it with Tool Use, look at the open top, throw.
                Vec3 eye = on(() -> me().getEyePosition());
                java.util.UUID near = null;
                double best = PhysicsTuning.GRAB_RANGE - 1;
                for (int i = 0; i < 6; i++) {
                    java.util.UUID id = live.bodyId("piano_" + i);
                    Vec3 at = id == null ? null : on(() -> SableBridge.position(live.level, id));
                    if (at != null && at.distanceTo(eye) < best) {
                        best = at.distanceTo(eye);
                        near = id;
                    }
                }
                int before = on(boss::torn);
                if (near != null) {
                    java.util.UUID keg0 = near;
                    PlaygroundSelfTest.aimAt = () -> SableBridge.position(live.level, keg0);
                    waitTicks(6);
                    boolean grabbed = on(() -> GrabController.grab(me()));
                    PlaygroundSelfTest.aimAt = () -> boss.top().add(0, 0.8, 0);
                    waitTicks(14);
                    if (grabbed && shots.add("holds")) quick("last_call_piano_holds_a_keg");
                    if (grabbed) act(() -> GrabController.launch(me()));
                    waitTicks(16);
                    if (on(boss::torn) > before) byHand++;
                    else log("  last call: a throw by hand missed (grabbed {}, the keg was {} away)", grabbed, best);
                    PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
                }
                // If the hand missed, a keg is driven there, so that the fight goes on.
                java.util.UUID body = on(boss::torn) > before || on(boss::getEnemyState) != EnemyState.RECOVER ? null : live.bodyId("piano_" + keg++ % 6);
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
        log("  last call: the piano's roll was torn {} times: {} by kegs thrown by hand with Tool Use, {} driven there", on(boss::torn), byHand, flung);
        check(on(boss::torn) >= 3, "kegs did not tear its roll: torn " + on(boss::torn));
        check(byHand > 0, "no keg thrown by hand reached its top");
        PlaygroundSelfTest.aimAt = null;
        waitTicks(100);
    }

    private static boolean shut(LiveSite live, String door) {
        return on(() -> !live.level.getBlockState(live.site.world(live.site.doors.get(door).cells().getFirst())).isAir());
    }
}
