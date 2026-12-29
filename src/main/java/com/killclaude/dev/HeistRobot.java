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
import com.killclaude.rooms.content.frontier.Heist;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.Vec3;

/** A robot stands on a roof for the gantry, ducks for the next, falls off once and fights The Heist's four cars: gradlew runRunSelfTest -Pboss=branch/heist. */
final class HeistRobot {
    private HeistRobot() {}

    static void branch(MinecraftServer server) {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), "frontier", RunSelfTest.SEED, StartingSet.BLADE, "branch/" + Heist.ID));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        waitTicks(60);
        Run run = RunManager.current();
        LiveSite live = on(() -> run.sites().stream().filter(s -> s.site.id.equals(Heist.ID)).findFirst().orElseThrow());

        // The gantry, standing and ducking. The roof of the first car, before its fight is woken from inside.
        Vec3 roof = live.site.world(new Vec3(0.5, 6, 24.5));
        act(() -> {
            me().setHealth(me().getMaxHealth());
            run.teleport(me(), roof, 0);
        });
        int before = on(() -> Heist.gantryHits);
        for (int i = 0; i < 6 && on(() -> Heist.gantryHits) == before; i++) {
            waitTicks(100);
            log("  heist: waiting on the roof at {}, {} here", on(() -> me().position().subtract(Vec3.atLowerCornerOf(live.site.origin))), on(() -> live.playersHere().size()));
        }
        check(on(() -> Heist.gantryHits) > before, "the gantry hit nobody on the roof");
        log("  heist: the gantry hit somebody standing on the roof");
        quick("heist_gantry");
        act(() -> {
            run.teleport(me(), roof, 0);
            me().setShiftKeyDown(true);
        });
        waitTicks(5);
        int ducking = on(() -> Heist.gantryHits);
        for (int i = 0; i < 90; i++) {
            act(() -> me().setShiftKeyDown(true));
            waitTicks(5);
        }
        check(on(() -> Heist.gantryHits) == ducking, "the gantry hit somebody who ducked");
        act(() -> me().setShiftKeyDown(false));

        // Off the side, and back on the train.
        act(() -> run.teleport(me(), live.site.world(new Vec3(12.5, 2, 70.5)), 0));
        waitTicks(15);
        until("the way back onto the train", 400, () -> me().onGround() && Math.abs(me().getX() - live.site.origin.getX() - 0.5) < 4 && run.siteOf(me()) == live);
        log("  heist: fell off, and stands at {} again", on(() -> me().position().subtract(Vec3.atLowerCornerOf(live.site.origin))));

        for (Site.Fight fight : live.site.fights) {
            RunSelfTest.fights(run, live, f -> f == fight);
            waitTicks(40);
            quick("heist_" + fight.id());
            check(on(() -> live.isCleared(fight.id())), "the fight " + fight.id() + " was not won");
            for (String door : fight.opens()) check(on(() -> live.level.getBlockState(live.site.world(live.site.doors.get(door).cells().getFirst())).isAir()), "the fight " + fight.id() + " is won and " + door + " is shut");
        }
        log("  heist: four cars won, the way to the wool is open");
        act(RunManager::quit);
        waitTicks(20);
    }
}
