package com.killclaude.dev;

import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.content.frontier.hidden.heist.Passing;
import static com.killclaude.dev.RunSelfTest.act;
import static com.killclaude.dev.RunSelfTest.check;
import static com.killclaude.dev.RunSelfTest.log;
import static com.killclaude.dev.RunSelfTest.me;
import static com.killclaude.dev.RunSelfTest.on;
import static com.killclaude.dev.RunSelfTest.quick;
import static com.killclaude.dev.RunSelfTest.until;
import static com.killclaude.dev.RunSelfTest.waitTicks;

import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.Combat;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.boss.MailHookEntity;
import com.killclaude.KcIds;
import com.killclaude.rooms.content.frontier.hidden.heist.Heist;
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
        // The land goes past, and a bend slides the crates on the flat cars.
        int shown = on(() -> Passing.shown);
        long parts = on(() -> java.util.stream.StreamSupport.stream(live.level.getAllEntities().spliterator(), false).filter(e -> e != null && e.getTags().contains("kc_passing")).count());
        check(shown >= 4 && parts >= shown * 5, "the land does not go past: " + shown + " pieces, " + parts + " parts");
        // From the end of the second roof, close enough to the flat cars that their crates are there.
        act(() -> run.teleport(me(), live.site.world(new Vec3(0.5, 6, 57.5)), 0));
        waitTicks(60);
        int after = on(() -> Passing.bends);
        until("a bend", 700, () -> Passing.bends > after);
        Vec3 crateWas = on(() -> live.bodyId("flat_1") == null ? null : SableBridge.position(live.level, live.bodyId("flat_1")));
        waitTicks(80);
        quick("heist_bend");
        waitTicks(70);
        for (int i = 0; i < 6; i++) {
            String id = "flat_" + i;
            log("  heist: after the bend {} is at {}", id, on(() -> live.bodyId(id) == null ? null : SableBridge.position(live.level, live.bodyId(id))));
        }
        Vec3 crateIs = on(() -> live.bodyId("flat_1") == null ? null : SableBridge.position(live.level, live.bodyId("flat_1")));
        check(crateWas != null && crateIs != null && Math.abs(crateIs.x - crateWas.x) > 0.5, "a bend did not slide the crate: " + crateWas + " to " + crateIs);
        log("  heist: {} pieces of land in {} parts go past, and a bend slid a crate from {} to {}", shown, parts, crateWas, crateIs);

        // Off the side, and back on the train.
        act(() -> run.teleport(me(), live.site.world(new Vec3(12.5, 2, 70.5)), 0));
        waitTicks(15);
        until("the way back onto the train", 400, () -> me().onGround() && Math.abs(me().getX() - live.site.origin.getX() - 0.5) < 4 && run.siteOf(me()) == live);
        log("  heist: fell off, and stands at {} again", on(() -> me().position().subtract(Vec3.atLowerCornerOf(live.site.origin))));

        for (Site.Fight fight : live.site.fights) {
            if (fight.id().equals("van")) hook(run, live);
            RunSelfTest.fights(run, live, f -> f == fight);
            waitTicks(40);
            quick("heist_" + fight.id());
            check(on(() -> live.isCleared(fight.id())), "the fight " + fight.id() + " was not won");
            for (String door : fight.opens()) check(on(() -> live.level.getBlockState(live.site.world(live.site.doors.get(door).cells().getFirst())).isAir()), "the fight " + fight.id() + " is won and " + door + " is shut");
        }
        log("  heist: four cars won, the way to the wool is open; {} enemies were put back from under the train or off a roof", on(() -> Heist.herded));
        act(RunManager::quit);
        waitTicks(20);
    }

    /**
     * The Mail Hook: the robot lets itself be held once, then fetches a sack from a post each round, stands where the claw comes
     * down and hits the hook while its claw is full. It ducks for the gantry.
     */
    private static void hook(Run run, LiveSite live) {
        // The lesson on the tender first: the door to the van is shut until the mail crane has taken a sack.
        net.minecraft.core.BlockPos door = live.site.world(new net.minecraft.core.BlockPos(0, 1, 152));
        check(!on(() -> live.level.getBlockState(door).isAir()), "the door behind the mail crane is open before anybody fed it");
        act(() -> run.teleport(me(), live.site.world(new Vec3(0.5, 1, 151.5)), 180));
        waitTicks(50);
        quick("heist_crane");
        int took = on(() -> com.killclaude.rooms.content.frontier.hidden.heist.MailCrane.taken);
        act(() -> run.teleport(me(), live.site.world(new Vec3(0.5, 1, 146.5)), 0));
        waitTicks(100);
        check(on(() -> com.killclaude.rooms.content.frontier.hidden.heist.MailCrane.taken) == took, "the mail crane took a sack from somebody who had none");
        quick("heist_crane_empty");
        act(() -> run.teleport(me(), live.site.world(new Vec3(2.5, 1, 142.5)), 0));
        waitTicks(10);
        quick("heist_crane_sack");
        act(() -> run.teleport(me(), live.site.world(new Vec3(0.5, 1, 146.5)), 0));
        until("the mail crane to take the sack", 200, () -> com.killclaude.rooms.content.frontier.hidden.heist.MailCrane.taken > took);
        waitTicks(6);
        quick("heist_crane_fed");
        check(on(() -> live.level.getBlockState(door).isAir()), "the mail crane took a sack and the door to the van is shut");
        log("  heist: the mail crane left the robot alone without a sack, took its sack, and the door to the van opened");
        Vec3 stand = live.site.world(new Vec3(0.5, 1, 170.5));
        act(() -> run.teleport(me(), stand, 0));
        until("The Mail Hook", 800, () -> {
            if (RunSelfTest.ticks % 40 == 0) run.teleport(me(), stand, 0);
            return RunSelfTest.enemies(live.level).stream().anyMatch(e -> e instanceof MailHookEntity m && m.getEnemyState() != EnemyState.SPAWNING && !m.waits());
        });
        MailHookEntity boss = on(() -> (MailHookEntity) RunSelfTest.enemies(live.level).stream().filter(e -> e instanceof MailHookEntity).findFirst().orElseThrow());
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        java.util.Set<String> shots = new java.util.HashSet<>();
        int began = RunSelfTest.ticks;
        while (!on(boss::isFreed)) {
            if (RunSelfTest.ticks - began > 8000) throw new RunSelfTest.Failed("the hook: stuck in round " + on(() -> boss.round() + " " + boss.getEnemyState()) + ", fed " + on(boss::fed) + ", held " + on(boss::held));
            EnemyState state = on(boss::getEnemyState);
            int round = on(boss::round);
            if (round == 3 && shots.add("tunnel")) {
                check(on(() -> live.level.getBlockState(live.site.world(new net.minecraft.core.BlockPos(7, 6, 175))).is(net.minecraft.world.level.block.Blocks.DEEPSLATE)), "round 3 and no tunnel over the van");
                waitTicks(10);
                quick("heist_hook_tunnel");
            }
            act(() -> me().setShiftKeyDown(boss.warnsOfGantry()));
            if (state == EnemyState.STUNNED) {
                if (shots.add("full" + round)) quick("heist_hook_r" + round + "_full");
                act(() -> Combat.api().damage(DamageEvent.of(me(), boss, KcIds.id("selftest"), DamageEvent.Kind.MELEE, 30).noCrit().hitStop(0)));
                waitTicks(8);
                continue;
            }
            if (state == EnemyState.ATTACK && on(boss::held) == 1 && on(boss::fed) == 0 && shots.add("held")) {
                waitTicks(20);
                quick("heist_hook_held");
            }
            boolean carries = on(() -> boss.carries(me()));
            // Once with empty hands, to be held. After that only with a sack.
            if (!carries && on(boss::held) > 0 && state != EnemyState.ATTACK) {
                List<Vec3> sacks = on(boss::sacksHanging);
                if (!sacks.isEmpty()) {
                    Vec3 post = sacks.get(0), in = stand.subtract(post).multiply(1, 0, 0).normalize();
                    act(() -> run.teleport(me(), post.add(in.scale(1.2)), 0));
                    waitTicks(4);
                    if (shots.add("sack" + round)) quick("heist_hook_r" + round + "_sack");
                    continue;
                }
                // None hangs yet: on the middle line, away from where the claw comes down.
                if (on(boss::warnsOfGrab)) act(() -> run.teleport(me(), boss.grabsAt().z > stand.z + 4 ? stand.add(0, 0, -6) : stand.add(0, 0, 12), 0));
            } else if (on(boss::warnsOfGrab)) {
                act(() -> run.teleport(me(), boss.grabsAt(), 0));
            }
            waitTicks(2);
        }
        act(() -> me().setShiftKeyDown(false));
        log("  heist: the hook held the robot {} times and took {} sacks", on(boss::held), on(boss::fed));
        check(on(boss::fed) >= 3 && on(boss::held) >= 1, "sacks did not fill its claw: fed " + on(boss::fed) + ", held " + on(boss::held));
        PlaygroundSelfTest.aimAt = null;
        waitTicks(100);
    }
}
