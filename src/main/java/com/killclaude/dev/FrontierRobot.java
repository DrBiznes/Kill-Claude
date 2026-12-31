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
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.rooms.content.frontier.built.derby.Course;
import com.killclaude.rooms.content.frontier.built.derby.Derby;
import com.killclaude.rooms.content.frontier.built.few_shot.FewShot;
import com.killclaude.rooms.content.frontier.FrontierHorse;
import com.killclaude.rooms.content.frontier.FrontierRun;
import com.killclaude.rooms.content.frontier.FrontierWalk;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundPlayerLookAtPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.Vec3;

/**
 * A robot plays The Frontier's two games inside a real run, from the button to the wool: it rides all three heats of The Derby
 * with the real keys and shoots all three rounds of Few-Shot with the real gun: gradlew runRunSelfTest -Pboss=branch/games.
 * A heat or a round it loses it plays again, as a party would, and Odds-On and the marks give way a little each time.
 */
final class FrontierRobot {
    private FrontierRobot() {}

    /** More tries than this at one heat or round and something is wrong with the game, not with the robot. */
    private static final int TRIES = 6;

    static void games(MinecraftServer server) {
        game(server, "derby");
        game(server, "few_shot");
    }

    private static void game(MinecraftServer server, String wing) {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), "frontier", RunSelfTest.SEED, StartingSet.BLADE, "branch/" + wing));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        waitTicks(60);
        Run run = RunManager.current();
        LiveSite hub = run.hub();
        BlockPos wool = hub.site.wools.get(wing), cage = hub.site.doors.get("cage_" + wing).cells().get(0);
        check(on(() -> !hub.level.getBlockState(hub.site.world(cage)).isAir()), wing + ": its wool is free before the game is won");
        Site.Interact start = hub.site.interacts.stream().filter(i -> i.id().equals(wing + "_start")).findFirst().orElseThrow();
        boolean derby = wing.equals("derby");
        int lost = 0;
        for (int part = 1; part <= 3; part++) {
            for (int tries = 1; ; tries++) {
                act(() -> start.action().accept(hub, me()));
                waitTicks(20);
                check(on(() -> FrontierRun.playing(wing)), wing + ": its button started nothing for part " + part);
                check(wing.equals(on(run::building)), wing + ": the run does not know the party is playing it");
                boolean won = derby ? ride(part) : shoot(part);
                until(wing + " to let the party go", 400, () -> !FrontierRun.playing(wing));
                if (won) break;
                lost++;
                if (tries >= TRIES) throw new RunSelfTest.Failed(wing + ": part " + part + " lost " + tries + " times running");
            }
        }
        waitTicks(20);
        check(on(run::building) == null, wing + ": won, and the run still has the party in it");
        check(on(() -> hub.level.getBlockState(hub.site.world(cage)).isAir()), wing + ": won, and its wool is still shut in");
        act(() -> {
            me().stopRiding();
            RunSelfTest.stand(hub, wool);
            RunSelfTest.click(hub, wool);
        });
        check(on(() -> hub.level.getBlockState(hub.site.world(wool)).isAir()), wing + ": the wool is still there");
        log("  {}: all three won inside a run, {} lost on the way, and the wool taken", wing, lost);
        act(RunManager::quit);
        waitTicks(20);
    }

    /** One heat, ridden by looking nine blocks up the line and holding forward and sprint, with a carrot whenever there is one. */
    private static boolean ride(int heat) {
        check(on(() -> me().getVehicle() instanceof FrontierHorse), "heat " + heat + ": not on a horse at the line");
        double was = 99;
        // The last heat goes out of the ranch's gate and comes home through it: a picture each time, and which hoops stand then.
        double[] gate = on(() -> Derby.course().crossing());
        int gates = 0;
        for (int now = 0; on(() -> Derby.phase() == Derby.Phase.COUNT || Derby.phase() == Derby.Phase.RUN); now += 2) {
            if (now > 20 * 260) throw new RunSelfTest.Failed("heat " + heat + " never ended");
            double before = was;
            int tick = now;
            was = on(() -> {
                Course course = Derby.course();
                double[] ahead = course.at(Derby.along(me()) + 9);
                Vec3 to = FrontierWalk.world(ahead[0], 0, ahead[1]);
                me().connection.send(new ClientboundPlayerLookAtPacket(EntityAnchorArgument.Anchor.EYES, to.x, me().getEyeY(), to.z));
                // A fence: hold the jump from ten blocks out and let go at three and a half. Stopped at one all the same: a jump from standing.
                Vec3 here = FrontierWalk.local(me().position());
                double nearest = 99;
                for (int[] jump : heat == 2 ? Course.JUMPS : new int[0][]) {
                    double away = jump[2] == 1 ? Math.abs(here.z - jump[1] - 0.5) : Math.abs(here.x - jump[0] - 0.5), beside = jump[2] == 1 ? Math.abs(here.x - jump[0]) : Math.abs(here.z - jump[1]);
                    if (beside < 8) nearest = Math.min(nearest, away);
                }
                boolean jump = nearest < before - 0.01 ? nearest >= 3.5 && nearest <= 10 : nearest < 3.5 && Math.abs(nearest - before) < 0.02 && tick % 20 < 12;
                // The run's own client holds these keys: forward with sprint, jump, and one click of the use key for a carrot.
                boolean runs = Derby.phase() == Derby.Phase.RUN;
                PlaygroundSelfTest.holdForward = runs;
                PlaygroundSelfTest.holdJump = runs && jump;
                if (runs && tick % 60 == 0) com.killclaude.rooms.content.frontier.RanchCarrotItem.spur(me());
                return nearest;
            });
            if (now == 200) quick("derby_heat_" + heat);
            if (gate != null && gates < 2 && on(() -> Derby.along(me())) > gate[2 + gates] - 16) {
                boolean out = gates++ == 0;
                java.util.List<Long> stand = on(com.killclaude.rooms.content.frontier.built.derby.Hoops::standing);
                log("  derby heat 3, {} the gate: the hoops that stand are {} along", out ? "going out of" : "coming home to", stand);
                check(stand.contains(Math.round(gate[out ? 2 : 3])), "no hoop stands in the gate");
                // Only those round the gate count: the oval's far side always stands, and the gate's own ring is both passes'.
                double here = gate[out ? 2 : 3];
                var plan = com.killclaude.rooms.content.frontier.built.derby.Hoops.plan(com.killclaude.rooms.content.frontier.built.derby.Course.heat(3));
                java.util.List<Long> wrong = plan.stream().filter(hoop -> hoop.comes() && stand.contains(Math.round(hoop.along()))
                        && plan.stream().noneMatch(same -> same.ring() == hoop.ring() && Math.abs(same.along() - here) < 150)).map(hoop -> Math.round(hoop.along())).toList();
                check(wrong.isEmpty(), "a hoop of the other pass stands at the gate: " + wrong);
                quick(out ? "derby_gate_out" : "derby_gate_home");
            }
            waitTicks(2);
        }
        PlaygroundSelfTest.holdForward = false;
        PlaygroundSelfTest.holdJump = false;
        boolean won = on(Derby::lastWon);
        // The last heat won, he wants it settled: ridden until he is beaten.
        int thrown = 0;
        for (int now = 0; on(() -> Derby.phase() == Derby.Phase.DUEL); now += 2) {
            if (now > 20 * 240) throw new RunSelfTest.Failed("the showdown with Odds-On never ended");
            PlaygroundSelfTest.holdForward = true;
            if (on(() -> FrontierScript.duelStep(me()))) thrown++;
            if (now == 300) quick("derby_showdown");
            waitTicks(2);
        }
        PlaygroundSelfTest.holdForward = false;
        if (heat == 3 && won) log("  derby showdown: Odds-On {}, the robot was off its horse for {} steps", on(Derby::champion) ? "beaten" : "not beaten", thrown);
        log("  derby heat {}: the robot {} Odds-On (home after {} s, he after {} s)", heat, won ? "beat" : "lost to", on(() -> Derby.home(me())) / 20.0, on(Derby::rivalHome) / 20.0);
        return won;
    }

    /** One round, shot by aiming at whatever is worth most, with the real gun in a real hand. */
    private static boolean shoot(int round) {
        for (int now = 0; on(() -> FewShot.phase() == FewShot.Phase.COUNT || FewShot.phase() == FewShot.Phase.ROUND); now += 4) {
            if (now > 20 * 130) throw new RunSelfTest.Failed("round " + round + " never ended");
            int tick = now;
            act(() -> {
                Vec3 to = FewShot.best(me().getEyePosition());
                if (to == null) return;
                me().connection.send(new ClientboundPlayerLookAtPacket(EntityAnchorArgument.Anchor.EYES, to.x, to.y, to.z));
                // Look for two beats, shoot on the third.
                if (tick % 12 != 8 || FewShot.phase() != FewShot.Phase.ROUND) return;
                ArtificeBridge.readyForTest(me());
                FewShot.aimOnce = to.subtract(me().getEyePosition()).normalize();
                if (!ArtificeBridge.fireForTest(me(), FewShot.aimOnce)) FewShot.aimOnce = null;
            });
            if (now == 400) quick("few_shot_round_" + round);
            waitTicks(4);
        }
        boolean passed = on(FewShot::lastPassed);
        log("  few-shot round {}: {} points against {}, {}", round, on(() -> FewShot.score(me())), on(FewShot::mark), passed ? "passed" : "missed");
        return passed;
    }
}
