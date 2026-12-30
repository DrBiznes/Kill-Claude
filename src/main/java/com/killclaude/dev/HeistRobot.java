package com.killclaude.dev;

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
import com.killclaude.items.ItemModule;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.content.frontier.hidden.heist.Heist;
import com.killclaude.rooms.content.frontier.hidden.heist.MailSackEntity;
import com.killclaude.rooms.content.frontier.hidden.heist.Passer;
import com.killclaude.rooms.content.frontier.hidden.heist.Passing;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A robot goes through The Heist with the real client: every sack is aimed at, hooked and thrown with the Hookshot, and it swings over the gaps of
 * the mail run by itself. gradlew runRunSelfTest -Pboss=branch/heist.
 */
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

        lobby(run, live);
        // A signal arm, in its way and on the other half. The roof of the first car, before its fight is woken from inside.
        Vec3 roof = live.site.world(new Vec3(0.5, 6, 24.5));
        int before = on(() -> Passer.armHits);
        int began = RunSelfTest.ticks;
        while (on(() -> Passer.armHits) == before) {
            if (RunSelfTest.ticks - began > 1200) throw new RunSelfTest.Failed("no signal arm hit anybody on the roof");
            Passer arm = on(() -> arm(live));
            act(() -> run.teleport(me(), roof.add(arm == null ? 0 : arm.side() * 2, 0, 0), 0));
            if (arm != null && on(() -> arm.getZ() - me().getZ()) < 16) quick("heist_arm");
            waitTicks(4);
        }
        log("  heist: a signal arm hit somebody in its way");
        waitTicks(60);
        int clear = on(() -> Passer.armHits);
        int[] passed = {0};
        until("two more arms to pass", 1400, () -> {
            Passer arm = arm(live);
            if (arm == null) return passed[0] >= 2;
            if (Math.abs(me().getX() - roof.x + arm.side() * 2) > 0.5) {
                run.teleport(me(), roof.add(-arm.side() * 2, 0, 0), 0);
                passed[0]++;
            }
            return false;
        });
        check(on(() -> Passer.armHits) == clear, "an arm hit somebody on the other half of the roof");
        // The land goes past, and a bend slides the crates on the flat cars.
        int shown = on(() -> Passing.shown);
        long parts = on(() -> java.util.stream.StreamSupport.stream(live.level.getAllEntities().spliterator(), false).filter(e -> e != null && e.getTags().contains("kc_passing")).count());
        check(shown >= 4 && parts >= shown * 5, "the land does not go past: " + shown + " pieces, " + parts + " parts");
        // From the end of the second roof, close enough to the flat cars that their crates are there.
        act(() -> run.teleport(me(), live.site.world(new Vec3(-2.5, 6, 57.5)), 0));
        waitTicks(60);
        int after = on(() -> Passing.bends);
        until("a bend", 700, () -> Passing.bends > after);
        Vec3 crateWas = on(() -> live.bodyId("flat_1") == null ? null : SableBridge.position(live.level, live.bodyId("flat_1")));
        waitTicks(80);
        quick("heist_bend");
        waitTicks(70);
        for (int i = 0; i < 2; i++) {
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
            if (fight.id().equals("dining")) mailRun(run, live);
            if (fight.id().equals("van")) hook(run, live);
            RunSelfTest.fights(run, live, f -> f == fight);
            waitTicks(40);
            PlaygroundSelfTest.aimAt = null;
            quick("heist_" + fight.id());
            check(on(() -> live.isCleared(fight.id())), "the fight " + fight.id() + " was not won");
            for (String door : fight.opens()) check(on(() -> live.level.getBlockState(live.site.world(live.site.doors.get(door).cells().getFirst())).isAir()), "the fight " + fight.id() + " is won and " + door + " is shut");
        }
        log("  heist: every car won, the way to the wool is open; {} enemies were put back from under the train or off a roof", on(() -> Heist.herded));
        act(RunManager::quit);
        waitTicks(20);
        buttons(server);
    }

    /** What the playground's buttons start: the mail run, and the boss in the round that was asked for. */
    private static void buttons(MinecraftServer server) {
        for (String from : List.of("branch/heist@mail_run", "heist@2", "heist@3")) {
            until("the last run to end", 1200, () -> RunManager.current() == null);
            waitTicks(40);
            Component refused = on(() -> RunManager.start(server, List.of(me()), "frontier", RunSelfTest.SEED, StartingSet.BLADE, from));
            if (refused != null) throw new RunSelfTest.Failed(from + " refused: " + refused.getString());
            until(from, 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
            waitTicks(40);
            Run run = RunManager.current();
            LiveSite live = on(() -> run.sites().stream().filter(s -> s.site.id.equals(Heist.ID)).findFirst().orElseThrow());
            check(on(() -> me().getInventory().countItem(ItemModule.HOOKSHOT.get())) == 1, from + " starts without the Hookshot");
            if (from.startsWith("branch")) {
                check(Math.abs(on(() -> local(live).z) - 64.5) < 3, from + " starts at " + on(() -> local(live)));
                until("mail to go by", 200, () -> sacks(live).stream().anyMatch(s -> s.mode() == MailSackEntity.Mode.HUNG));
            } else {
                int round = Integer.parseInt(from.substring(from.length() - 1));
                act(() -> run.teleport(me(), live.site.world(new Vec3(0.5, 1, 206.5)), 0));
                until("The Mail Hook", 800, () -> RunSelfTest.enemies(live.level).stream().anyMatch(e -> e instanceof MailHookEntity));
                check(on(() -> RunSelfTest.enemies(live.level).stream().anyMatch(e -> e instanceof MailHookEntity m && m.round() == round)), from + " starts in another round");
                check(on(() -> live.level.getBlockState(live.site.world(new BlockPos(9, 6, 203))).isAir()) == (round < 3), from + ": the tunnel is wrong");
            }
            log("  heist: the button for {} works", from);
            act(RunManager::quit);
        }
        waitTicks(20);
    }

    private static Passer arm(LiveSite live) {
        return passers(live, Passer.Kind.ARM).stream().filter(a -> a.getZ() - live.site.origin.getZ() > 20).findFirst().orElse(null);
    }

    private static List<Passer> passers(LiveSite live, Passer.Kind kind) {
        return live.level.getEntitiesOfClass(Passer.class, new AABB(me().blockPosition()).inflate(160), p -> p.kind() == kind);
    }

    private static List<MailSackEntity> sacks(LiveSite live) {
        return MailSackEntity.in(live.level, new AABB(me().blockPosition()).inflate(90));
    }

    private static Vec3 local(LiveSite live) {
        return me().position().subtract(Vec3.atLowerCornerOf(live.site.origin));
    }

    private static MailSackEntity carried(LiveSite live) {
        return sacks(live).stream().filter(s -> s.holder() == me() && s.mode() == MailSackEntity.Mode.HELD).findFirst().orElse(null);
    }

    /** Aims at the nearest sack that it may take, follows it with its eyes and fires, until one is in its hands. */
    private static MailSackEntity snatch(LiveSite live, String what, Predicate<MailSackEntity> which) {
        int began = RunSelfTest.ticks;
        while (on(() -> carried(live)) == null) {
            if (RunSelfTest.ticks - began > 900) throw new RunSelfTest.Failed("no sack snatched: " + what + ", " + on(() -> sacks(live).stream().map(s -> s.mode() + " " + s.position().subtract(Vec3.atLowerCornerOf(live.site.origin))).toList()));
            MailSackEntity next = on(() -> sacks(live).stream().filter(s -> s.canHook(me()) && which.test(s) && s.aimPoint().distanceTo(me().getEyePosition()) < 17 && me().hasLineOfSight(s))
                    .min(Comparator.comparingDouble(s -> s.distanceTo(me()))).orElse(null));
            if (next == null) {
                waitTicks(2);
                continue;
            }
            PlaygroundSelfTest.aimAt = next::aimPoint;
            waitTicks(4);
            PlaygroundSelfTest.holdUse = true;
            waitTicks(16);
            PlaygroundSelfTest.holdUse = false;
            waitTicks(3);
        }
        waitTicks(4);
        return on(() -> carried(live));
    }

    /** Throws what it carries so that it comes down there, as somebody would who watches the ring. */
    private static void toss(LiveSite live, Vec3 to) {
        Vec3 way = on(() -> {
            Vec3 eye = me().getEyePosition();
            float yaw = com.killclaude.enemy.KcEnemyEntity.yawOf(to.x - eye.x, to.z - eye.z);
            Vec3 best = null;
            double near = Double.MAX_VALUE;
            for (float pitch = -70; pitch < 88; pitch += 0.5f) {
                Vec3 look = Vec3.directionFromRotation(pitch, yaw), ahead = Vec3.directionFromRotation(0, yaw);
                Vec3 at = me().position().add(ahead.scale(0.9)).add(0, 0.9, 0), go = look.scale(MailSackEntity.THROW).add(0, MailSackEntity.LIFT, 0);
                for (int i = 0; i < 90 && (at.y > to.y || go.y > 0); i++) {
                    go = go.add(0, -MailSackEntity.GRAVITY, 0);
                    at = at.add(go);
                    go = go.scale(MailSackEntity.DRAG);
                }
                double off = at.subtract(to).horizontalDistance();
                if (off >= near) continue;
                near = off;
                best = look;
            }
            return best;
        });
        PlaygroundSelfTest.aimAt = () -> me().getEyePosition().add(way.scale(20));
        waitTicks(8);
        PlaygroundSelfTest.holdUse = true;
        waitTicks(3);
        PlaygroundSelfTest.holdUse = false;
        waitTicks(4);
        check(on(() -> carried(live)) == null, "the click threw nothing");
    }

    /**
     * One swing: fires when a hook is so many blocks ahead, and lets go so many ticks after the hook has it. A picture never holds it up.
     *
     * @return where it stands two seconds later
     */
    private static Vec3 swingOnce(Run run, LiveSite live, Vec3 stand, double land, double ahead, int late, String shot) {
        PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(0.5, 6, land));
        act(() -> run.teleport(me(), live.site.world(stand), 0));
        waitTicks(10);
        int began = RunSelfTest.ticks;
        Passer hook = null;
        while (hook == null) {
            if (RunSelfTest.ticks - began > 400) throw new RunSelfTest.Failed("no green hook goes by");
            // Two ticks to look at it.
            hook = on(() -> passers(live, Passer.Kind.HOOKS).stream().filter(p -> p.canHook(me()) && Math.abs(p.getZ() - me().getZ() - ahead - 1.6) < 0.45).findFirst().orElse(null));
            waitTicks(1);
        }
        Passer on = hook;
        PlaygroundSelfTest.aimAt = on::hookPoint;
        waitTicks(2);
        PlaygroundSelfTest.holdUse = true;
        int from = RunSelfTest.ticks;
        while (RunSelfTest.ticks - from < 40 && on(() -> on.hookPoint().distanceTo(me().getEyePosition())) > 2.6) waitTicks(1);
        if (shot != null) RoomShots.pendingShot = java.nio.file.Path.of(System.getProperty("killclaude.bake.review", "build/room-review"), "boss", shot + ".png");
        if (late > 0) waitTicks(late);
        PlaygroundSelfTest.holdUse = false;
        PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(0.5, 2, land + 12));
        for (int i = 0; i < 45; i++) {
            Vec3 at = on(() -> local(live));
            boolean ground = on(() -> me().onGround());
            // Forward until it is over the car, then the brake until it stands.
            PlaygroundSelfTest.holdForward = !ground && at.z < land + 1.5;
            PlaygroundSelfTest.holdBack = !ground && at.z >= land + 1.5;
            waitTicks(1);
        }
        PlaygroundSelfTest.holdForward = false;
        PlaygroundSelfTest.holdBack = false;
        return on(() -> local(live));
    }

    private static boolean over(Vec3 at, double land) {
        // The hopper's pit is a block deep.
        return at.z >= land && at.y > -0.5;
    }

    private static void swing(Run run, LiveSite live, Vec3 stand, double land, String shot) {
        for (int tries = 0; tries < 6; tries++) {
            Vec3 at = swingOnce(run, live, stand, land, 18, 0, tries == 0 ? shot : null);
            log("  heist: try {}, swung from {} to {}", tries + 1, stand.z, at);
            if (over(at, land)) return;
        }
        throw new RunSelfTest.Failed("the robot can't swing over the gap to " + land);
    }

    /** How much room a person has: fired early and late, let go at once and late. */
    private static void window(Run run, LiveSite live) {
        double[][] tried = {{22, 0}, {22, 3}, {20, 0}, {20, 4}, {18, 0}, {18, 4}, {16, 0}, {16, 4}, {14, 0}, {14, 4}, {12.5, 0}, {11, 0}};
        StringBuilder out = new StringBuilder();
        int fine = 0;
        for (double[] one : tried) {
            Vec3 at = swingOnce(run, live, new Vec3(0.5, 1, 78.6), 95.5, one[0], (int) one[1], null);
            boolean landed = over(at, 95.5);
            if (landed) fine++;
            out.append(String.format(java.util.Locale.ROOT, "%.1f+%.0f %s; ", one[0], one[1], landed ? "over" : String.format(java.util.Locale.ROOT, "%.1f/%.1f", at.z, at.y)));
        }
        log("  heist: the first swing, {} of {} over: {}", fine, tried.length, out);
        check(fine >= 9, "the first swing is too tight: " + out);
    }

    private static void view(boolean behind) {
        net.minecraft.client.Minecraft.getInstance().execute(() -> com.killclaude.camera.client.CameraClient.robot(behind));
        waitTicks(12);
    }

    /** The Hookshot from its stand, the sack from its rack and into the hopper: the door opens, and not before. */
    private static void lobby(Run run, LiveSite live) {
        BlockPos stand = new BlockPos(-4, 2, 6), door = live.site.world(live.site.doors.get("first_out").cells().getFirst());
        quick("heist_lobby");
        act(() -> {
            RunSelfTest.stand(live, stand.offset(0, -1, -2));
            RunSelfTest.click(live, stand);
        });
        until("the Hookshot from its stand", 40, () -> me().getInventory().countItem(ItemModule.HOOKSHOT.get()) == 1);
        act(RunSelfTest::holdHookshot);
        check(!on(() -> live.level.getBlockState(door).isAir()), "the first door is open before any sack is in the hopper");
        act(() -> run.teleport(me(), live.site.world(new Vec3(-1.5, 1, 3.5)), 0));
        MailSackEntity sack = snatch(live, "in the lobby", s -> true);
        waitTicks(10);
        PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(5.5, 0, 5.5));
        waitTicks(8);
        quick("heist_sack_held");
        view(false);
        quick("heist_sack_held_eyes");
        view(true);
        toss(live, live.site.world(new Vec3(5.5, 0, 5.5)));
        until("the hopper to take the sack", 60, () -> sack.isRemoved() && live.level.getBlockState(door).isAir());
        log("  heist: the first sack was hooked and thrown into the hopper");
    }

    /** The puzzle as somebody alone would do it: one sack over the gap, one on the scale, swing, and again. */
    private static void mailRun(Run run, LiveSite live) {
        BlockPos door = live.site.world(live.site.doors.get("flats_out").cells().getFirst());
        act(RunSelfTest::holdHookshot);
        act(() -> run.teleport(me(), live.site.world(new Vec3(-1.5, 1, 72.5)), 0));
        waitTicks(100);
        quick("heist_mail_run");
        Predicate<MailSackEntity> hung = s -> s.mode() == MailSackEntity.Mode.HUNG;
        MailSackEntity first = snatch(live, "from a post", hung);
        quick("heist_mail_snatched");
        act(() -> run.teleport(me(), live.site.world(new Vec3(0.5, 1, 79.3)), 0));
        waitTicks(6);
        toss(live, live.site.world(new Vec3(0.5, 1, 98.5)));
        waitTicks(50);
        log("  heist: over the first gap, a sack lies at {}", on(() -> first.isRemoved() ? "nowhere" : first.position().subtract(Vec3.atLowerCornerOf(live.site.origin)).toString()));
        check(on(() -> !first.isRemoved() && first.getZ() - live.site.origin.getZ() > 95.5), "a sack can't be thrown over the first gap");
        act(() -> run.teleport(me(), live.site.world(new Vec3(-1.5, 1, 72.5)), 0));
        snatch(live, "a second from a post", hung);
        toss(live, live.site.world(new Vec3(0.5, -1, 76.5)));
        until("the scale to go down", 60, () -> live.level.getBlockState(live.site.world(new BlockPos(-3, 4, 79))).is(net.minecraft.world.level.block.Blocks.VERDANT_FROGLIGHT));
        waitTicks(60);
        quick("heist_mail_green");
        window(run, live);
        swing(run, live, new Vec3(0.5, 1, 78.6), 95.5, "heist_mail_swing");
        // Over the second gap and back again for the sack, to know that both can be done.
        swing(run, live, new Vec3(0.5, 1, 102.6), 119.5, "heist_mail_swing_2");
        act(() -> run.teleport(me(), live.site.world(new Vec3(0.5, 1, 98)), 0));
        waitTicks(10);
        MailSackEntity again = snatch(live, "on the half car", s -> s == first);
        act(() -> run.teleport(me(), live.site.world(new Vec3(0.5, 1, 103)), 0));
        waitTicks(6);
        toss(live, live.site.world(new Vec3(1.5, 1, 122.5)));
        waitTicks(50);
        check(on(() -> !again.isRemoved() || live.level.getBlockState(door).isAir()), "the second throw lost the sack");
        if (!on(() -> live.level.getBlockState(door).isAir())) {
            act(() -> run.teleport(me(), live.site.world(new Vec3(2.5, 1, 121)), 0));
            waitTicks(6);
            snatch(live, "on the ledge", s -> s == again);
            act(() -> run.teleport(me(), live.site.world(new Vec3(2.5, 1, 121)), 0));
            waitTicks(6);
            toss(live, live.site.world(new Vec3(-0.5, 0, 124.5)));
        }
        until("the hopper to open the door", 80, () -> live.level.getBlockState(door).isAir());
        waitTicks(10);
        check(on(() -> !live.level.getBlockState(live.site.world(new BlockPos(0, 0, 88))).isAir()), "no planks over the gap");
        quick("heist_mail_done");
        log("  heist: the mail run is solved with two sacks and two swings");
    }

    /**
     * The Mail Hook: the robot lets itself be held once. Then it hooks sacks off posts and throws them in, round 1; round 2 it stands in the circle
     * with one; round 3 it takes the mail that was thrown at it.
     */
    private static void hook(Run run, LiveSite live) {
        Vec3 stand = live.site.world(new Vec3(0.5, 1, 206.5));
        act(RunSelfTest::holdHookshot);
        act(() -> run.teleport(me(), stand, 0));
        until("The Mail Hook", 800, () -> {
            if (RunSelfTest.ticks % 40 == 0) run.teleport(me(), stand, 0);
            return RunSelfTest.enemies(live.level).stream().anyMatch(e -> e instanceof MailHookEntity m && m.getEnemyState() != EnemyState.SPAWNING && !m.waits());
        });
        MailHookEntity boss = on(() -> (MailHookEntity) RunSelfTest.enemies(live.level).stream().filter(e -> e instanceof MailHookEntity).findFirst().orElseThrow());
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        Set<String> shots = new HashSet<>();
        int began = RunSelfTest.ticks, fired = 0;
        while (!on(boss::isFreed)) {
            if (RunSelfTest.ticks - began > 9000) throw new RunSelfTest.Failed("the hook: stuck in round " + on(() -> boss.round() + " " + boss.getEnemyState()) + ", fed " + on(boss::fed) + ", held " + on(boss::held) + ", batted " + on(boss::batted));
            EnemyState state = on(boss::getEnemyState);
            int round = on(boss::round);
            if (round == 3 && shots.add("tunnel")) {
                check(on(() -> live.level.getBlockState(live.site.world(new BlockPos(9, 6, 203))).is(net.minecraft.world.level.block.Blocks.DEEPSLATE)), "round 3 and no tunnel over the van");
                waitTicks(10);
                quick("heist_hook_tunnel");
            }
            act(() -> me().setHealth(me().getMaxHealth()));
            if (state == EnemyState.STUNNED) {
                PlaygroundSelfTest.holdUse = false;
                PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
                if (shots.add("full" + round)) quick("heist_hook_r" + round + "_full");
                act(() -> Combat.api().damage(DamageEvent.of(me(), boss, KcIds.id("selftest"), DamageEvent.Kind.MELEE, 30).noCrit().hitStop(0)));
                waitTicks(8);
                continue;
            }
            if (state == EnemyState.ATTACK && on(boss::held) == 1 && on(boss::fed) == 0 && shots.add("held")) {
                waitTicks(20);
                quick("heist_hook_held");
            }
            if (on(boss::warnsOfSignal)) {
                if (round == 3 ? shots.add("arm3") : shots.add("arm")) {
                    waitTicks(24);
                    quick("heist_hook_signal_" + round);
                }
                act(() -> run.teleport(me(), new Vec3(boss.freeSide().x, stand.y, stand.z), 0));
            }
            if (on(boss::warnsOfMail)) {
                waitTicks(10);
                if (shots.add("mail")) quick("heist_hook_mail");
                act(() -> run.teleport(me(), stand.add(0, 0, boss.grabsAt().z > stand.z - 2 ? -6 : 0), 0));
            }
            MailSackEntity has = on(() -> carried(live));
            if (on(boss::warnsOfGrab)) {
                // Once with empty hands, to be held. After that only with a sack.
                if (on(boss::held) == 0 || has != null) act(() -> run.teleport(me(), boss.grabsAt(), 0));
                else act(() -> run.teleport(me(), stand.add(0, 0, boss.grabsAt().z > stand.z - 2 ? -6 : 0), 0));
                if (has != null && shots.add("circle" + round)) {
                    PlaygroundSelfTest.aimAt = () -> boss.position().add(0, 2.6, 0);
                    waitTicks(4);
                    quick("heist_hook_r" + round + "_circle");
                }
            } else if (has != null && round == 1 && on(boss::held) > 0) {
                PlaygroundSelfTest.aimAt = () -> boss.position().add(0, 2.6, 0);
                waitTicks(8);
                quick("heist_hook_r1_sack");
                if (shots.add("eyes")) {
                    view(false);
                    quick("heist_hook_r1_eyes");
                    view(true);
                }
                toss(live, on(() -> boss.position().add(0, 1.5, 0)));
                waitTicks(20);
            } else if (has == null && on(boss::held) > 0 && state != EnemyState.ATTACK && RunSelfTest.ticks - fired > 24) {
                MailSackEntity next = on(() -> sacks(live).stream().filter(s -> s.canHook(me()) && s.mode() != MailSackEntity.Mode.ARC && s.mode() != MailSackEntity.Mode.CLAW && s.distanceTo(me()) < 15)
                        .min(Comparator.comparingDouble(s -> s.distanceTo(me()))).orElse(null));
                if (next != null) {
                    fired = RunSelfTest.ticks;
                    PlaygroundSelfTest.aimAt = next::aimPoint;
                    waitTicks(3);
                    PlaygroundSelfTest.holdUse = true;
                    waitTicks(8);
                    PlaygroundSelfTest.holdUse = false;
                }
            }
            waitTicks(2);
        }
        log("  heist: the hook held the robot {} times and took {} sacks", on(boss::held), on(boss::fed));
        check(on(boss::fed) >= 3 && on(boss::held) >= 1, "sacks did not fill its claw: fed " + on(boss::fed) + ", held " + on(boss::held));
        waitTicks(20);
        check(on(() -> sacks(live).stream().allMatch(s -> s.getZ() - live.site.origin.getZ() < 180)), "the hook is free and sacks are left on the van");
        PlaygroundSelfTest.aimAt = null;
        waitTicks(100);
    }
}
