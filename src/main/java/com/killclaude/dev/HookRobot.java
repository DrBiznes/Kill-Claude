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
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.StackerEntity;
import com.killclaude.items.ItemModule;
import com.killclaude.items.tool.HookMotion;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.hook.HandleEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Goes through The Sandbox's hidden Hookshot branches with the real client: every pull is aimed, fired and held. Part of {@link RunSelfTest}. */
final class HookRobot {
    private HookRobot() {}

    static Run run;
    static LiveSite site;

    // ---- The whole branch, from its door --------------------------------------------------------

    static void branch(String id) {
        enter(id);
        BlockPos stand = new BlockPos(-4, 2, 6), door = site.site.doors.get("hook_out").cells().get(0);
        check(on(() -> !free(door)), "the door is open before anyone took the Hookshot");
        act(() -> {
            RunSelfTest.stand(site, stand.offset(0, -1, -2));
            RunSelfTest.click(site, stand);
        });
        until("the door the Hookshot opens", 20, () -> free(door));
        until("the Hookshot from its stand", 20, () -> me().getInventory().countItem(ItemModule.HOOKSHOT.get()) == 1);
        act(RunSelfTest::holdHookshot);
        if (id.equals("garbage_collection")) garbage();
        else drawers();
        RunSelfTest.fights(run, site, f -> f.id().equals("exam"));
        leave(id);
    }

    /** A run whose aim it is, and in through its door. */
    static void enter(String id) {
        // As the playground's "from its door" does. A start at the boss would count the tool as taken already.
        start(id, "branch/" + id);
        act(() -> {
            String slot = run.dealt().entrySet().stream().filter(e -> e.getValue().equals(id)).findFirst().orElseThrow().getKey();
            run.travel(run.hub(), "wing:" + slot, run.party());
        });
        waitTicks(60);
        quick(id + "_0_door");
    }

    /** Takes the wool and rides the lift behind it. */
    static void leave(String id) {
        BlockPos wool = site.site.wools.get(id);
        act(() -> {
            RunSelfTest.stand(site, wool);
            RunSelfTest.click(site, wool);
        });
        check(on(() -> free(wool)), "the wool is still there");
        waitTicks(10);
        Site.Portal back = site.site.portals.stream().filter(p -> p.id().equals("end_back")).findFirst().orElseThrow();
        act(() -> run.teleport(me(), site.site.world(back.volume().getBottomCenter()), 0));
        until("the lift back", 300, () -> run.siteOf(me()) == run.hub());
        RunSelfTest.toolsStay(run, "after " + id);
        RunSelfTest.inAgain(run, on(() -> run.dealt().entrySet().stream().filter(e -> e.getValue().equals(id)).findFirst().orElseThrow().getKey()), site);
        log("  {} done", id);
        end();
    }

    private static void garbage() {
        for (Site.Hook hook : site.site.hooks) {
            teleport(hook.from());
            waitTicks(30);
            for (int i = 0; i < hook.anchors().size(); i++) {
                BlockPos anchor = hook.anchors().get(i);
                grab(anchor);
                if (i == 1) quick("garbage_collection_1_" + hook.id());
            }
            // Hanging to a rest, or the speed carries me past a small landing.
            waitTicks(14);
            letGo();
            waitTicks(35);
            Vec3 at = on(() -> local(me().position()));
            check(Math.abs(at.y - hook.land().getY()) < 1.1 && at.subtract(Vec3.atBottomCenterOf(hook.land())).horizontalDistance() < 6, "hook " + hook.id() + " ends at " + at);
            log("  crossed {}, standing at {}", hook.id(), at);
        }
        BlockPos first = site.site.hooks.get(0).anchors().get(0);
        until("the first anchor to be back", 200, () -> !free(first));

        teleport(new Vec3(0.5, 9, 155.5));
        waitTicks(20);
        hang(new BlockPos(0, 17, 160));
        quick("garbage_collection_2_plate");
        BlockPos gate = site.site.doors.get("plate_out").cells().get(0);
        until("the plate to open the door", 60, () -> free(gate));
        letGo();
        teleport(new Vec3(-2.5, 9, 173.5));
        waitTicks(20);
        hang(new BlockPos(-3, 17, 179));
        letGo();
        until("the first weight on the lid", 60, () -> site.memory().containsKey("lid"));
        waitTicks(8);
        quick("garbage_collection_3_lid");
        hang(new BlockPos(3, 17, 183));
        letGo();
        until("the lid to go", 60, () -> site.facts().has("progress", "lid"));
        waitTicks(40);
        quick("garbage_collection_4_below");
        Vec3 at = on(() -> local(me().position()));
        check(at.y < 7, "nobody fell through the lid: " + at);

        teleport(new Vec3(0.5, 1, 217.5));
        until("the fight to start", 200, () -> site.fighting("sorting"));
        crush(new BlockPos(0, 10, 229), null);
        RunSelfTest.fights(run, site, f -> f.id().equals("sorting"));
    }

    private static void drawers() {
        teleport(new Vec3(0.5, 1, 27.5));
        waitTicks(30);
        until("the bridge's handle", 100, () -> site.handles().entity("bridge") != null);
        PlaygroundSelfTest.aimAt = () -> site.handles().entity("bridge").aimPoint();
        waitTicks(10);
        quick("pull_request_1_handle");
        pull(on(() -> site.handles().entity("bridge")));
        waitTicks(44);
        quick("pull_request_1_bridge");
        PlaygroundSelfTest.aimAt = () -> site.site.world(new Vec3(0.5, 3, 56));
        walk(() -> local(me().position()).z > 47.5, 130);
        Vec3 at = on(() -> local(me().position()));
        check(at.z > 46 && at.y > 0.9, "the walk over the bridge ended at " + at);
        log("  over the bridge to {}", at);
        until("the bridge to go back in", 300, () -> reach("bridge") < 0.4);

        teleport(new Vec3(0.5, 1, 73.5));
        waitTicks(30);
        until("the handles of the steps", 100, () -> site.handles().entity("west") != null && site.handles().entity("east") != null);
        PlaygroundSelfTest.aimAt = () -> site.handles().entity("east").aimPoint();
        waitTicks(10);
        quick("pull_request_2_handle");
        pull(on(() -> site.handles().entity("west")));
        waitTicks(34);
        quick("pull_request_2_steps");
        leap(new Vec3(0.5, 2.5, 90), 78, "the first drawer");
        waitTicks(6);
        pull(on(() -> site.handles().entity("east")));
        waitTicks(34);
        check(on(() -> SableBridge.bodyUnder(me()) != null), "fell off the first drawer while pulling the second: " + on(() -> local(me().position())));
        // Straight up to the anchor would be from too far: over to the second first.
        leap(new Vec3(0.5, 2.5, 100), 87, "the second drawer");
        quick("pull_request_3_second");
        grab(new BlockPos(0, 16, 110));
        letGo();
        waitTicks(35);
        Vec3 up = on(() -> local(me().position()));
        check(up.y > 8.5 && up.z > 104, "from the second drawer to " + up);
        log("  over the steps to {}", up);

        teleport(new Vec3(-6.5, 9, 138.5));
        waitTicks(30);
        until("the tray's handle", 100, () -> site.handles().entity("tray") != null);
        pull(on(() -> site.handles().entity("tray")));
        UUID tray = on(() -> site.bodyId("tray"));
        teleport(new Vec3(0.5, 9, 139.5));
        until("the tray to come", 100, () -> reach("tray") > 19);
        BlockPos anchor = new BlockPos(0, 17, 167);
        PlaygroundSelfTest.aimAt = () -> Vec3.atCenterOf(site.site.world(anchor)).add(SableBridge.position(site.level, tray).subtract(com.killclaude.physics.KinematicMover.home(site.level, tray)));
        waitTicks(6);
        PlaygroundSelfTest.holdUse = true;
        waitTicks(28);
        quick("pull_request_4_tray");
        until("the tray to be home with me", 80, () -> reach("tray") < 1.5);
        letGo();
        waitTicks(30);
        Vec3 over = on(() -> local(me().position()));
        check(over.y > 8.5 && over.z > 161, "the tray let me down at " + over);
        log("  the tray let me down at {}", over);

        teleport(new Vec3(0.5, 9, 199.5));
        until("the second fight to start", 200, () -> site.fighting("sorting"));
        teleport(new Vec3(2.5, 9, 208.5));
        waitTicks(10);
        crush(new BlockPos(-4, 18, 211), "sacks_west");
        RunSelfTest.fights(run, site, f -> f.id().equals("sorting"));
    }

    /** How far this drawer is out. */
    private static double reach(String body) {
        UUID id = site.bodyId(body);
        return id == null ? 0 : SableBridge.position(site.level, id).distanceTo(com.killclaude.physics.KinematicMover.home(site.level, id));
    }

    /** Puts an enemy on the mark under a weight and brings that down on it, by hand or with a handle. */
    private static void crush(BlockPos weight, String handle) {
        until("an enemy", 200, () -> RunSelfTest.enemies(site.level).stream().anyMatch(e -> e.tickCount > 45));
        LivingEntity enemy = (LivingEntity) on(() -> RunSelfTest.enemies(site.level).stream().filter(e -> e.tickCount > 45).findFirst().orElseThrow());
        double had = on(enemy::getHealth);
        if (handle == null) {
            PlaygroundSelfTest.aimAt = () -> Vec3.atCenterOf(site.site.world(weight));
            waitTicks(6);
            PlaygroundSelfTest.holdUse = true;
        } else {
            pull(on(() -> site.handles().entity(handle)));
        }
        until("the weight to come down", 80, () -> site.weights().isComingDown(weight));
        int floor = on(() -> (int) Math.floor(local(me().position()).y)) > 5 ? 9 : 1;
        for (int i = 0; i < 90 && on(() -> site.weights().isComingDown(weight)); i++) {
            act(() -> {
                Vec3 at = site.site.world(new Vec3(weight.getX() + 0.5, floor, weight.getZ() + 0.5));
                enemy.teleportTo(at.x, at.y, at.z);
            });
            waitTicks(1);
        }
        letGo();
        double has = on(() -> enemy.isAlive() ? enemy.getHealth() : 0f);
        check(has < had, "a weight did nothing to " + enemy.getType() + ", " + had + " health");
        log("  a weight took {} from {} to {}", enemy.getType().toShortString(), had, has);
        quick(site.site.id + "_5_fight");
    }

    // ---- The bosses -----------------------------------------------------------------------------

    static void boss(String id) {
        start(id);
        check(on(() -> run.siteOf(me())) == site, "practice did not start in the branch");
        act(RunSelfTest::holdHookshot);
        Site.Boss spec = site.site.bosses.get("exam");
        double floor = site.site.fights.stream().filter(f -> f.id().equals("exam")).findFirst().orElseThrow().trigger().minY;
        Vec3 centre = on(() -> site.site.world(new Vec3(0.5, floor, id.equals("garbage_collection") ? 276.5 : 258.5)));
        quick(id + "_boss_0_ledge");
        act(() -> run.teleport(me(), centre.add(0, 0, -10), 0));
        until("the boss", 200, () -> find() != null);
        BossEntity boss = on(HookRobot::find);
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        waitTicks(60);
        quick(id + "_boss_1_enters");
        int began = RunSelfTest.ticks;
        for (int round = 1; round <= BossEntity.ROUNDS; round++) {
            int now = round;
            until("round " + round, 400, () -> boss.round() == now && boss.getEnemyState() == EnemyState.MOVE);
            // Long enough to see it fight, and for the floor to go.
            PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
            for (String shot : List.of("a", "b", "c")) {
                until("an attack", 300, () -> boss.getEnemyState() == EnemyState.ATTACK);
                waitTicks(12);
                quick(id + "_boss_r" + round + "_attack_" + shot);
                until("its end", 300, () -> boss.getEnemyState() != EnemyState.ATTACK);
            }
            int openings = 0;
            while (on(() -> boss.round() == now && !boss.isFreed() && boss.getEnemyState() != EnemyState.BREAKING)) {
                if (++openings > 6) throw new RunSelfTest.Failed("round " + round + " is never won: " + on(() -> boss.getEnemyState() + " at " + boss.position().subtract(centre)));
                int from = RunSelfTest.ticks;
                for (int tries = 0; !on(boss::isDown); tries++) {
                    if (tries > 12) throw new RunSelfTest.Failed("round " + round + ": it never went down; " + on(() -> boss.getEnemyState() + " at " + boss.position().subtract(centre)));
                    if (boss instanceof StackerEntity stacker) handle(stacker, centre);
                    else weight(boss, centre);
                }
                letGo();
                log("  round {}: down after {} s", round, String.format("%.1f", (RunSelfTest.ticks - from) / 20.0));
                waitTicks(20);
                act(() -> {
                    Vec3 out = me().position().subtract(boss.position()).multiply(1, 0, 1);
                    out = out.lengthSqr() < 0.1 ? new Vec3(0, 0, 1) : out.normalize();
                    Vec3 at = boss.position().add(out.scale(4));
                    run.teleport(me(), new Vec3(at.x, centre.y, at.z), 0);
                });
                PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
                waitTicks(8);
                quick(id + "_boss_r" + round + "_down");
                while (on(boss::isDown)) {
                    act(() -> Combat.api().damage(DamageEvent.of(me(), boss, KcIds.id("selftest"), DamageEvent.Kind.MELEE, 14).noCrit().hitStop(0)));
                    waitTicks(9);
                }
            }
            log("  round {} won in {} openings", round, openings);
        }
        until("it to be free", 100, boss::isFreed);
        until("the room to be cleared", 200, () -> site.isCleared("exam"));
        log("  fought in {} s, {}", (RunSelfTest.ticks - began) / 20, spec.entity());
        waitTicks(130);
        quick(id + "_boss_9_free");
        teleport(new Vec3(0.5, floor, id.equals("garbage_collection") ? 292.5 : 273.5));
        waitTicks(20);
        check(on(() -> me().onGround() && Math.abs(local(me().position()).y - floor) < 0.6), "no floor to leave by: " + on(() -> local(me().position())));
        end();
    }

    private static BossEntity find() {
        return RunSelfTest.enemies(site.level).stream().filter(e -> e instanceof BossEntity).map(e -> (BossEntity) e).findFirst().orElse(null);
    }

    /** To the weight nearest to where I am, up on it, and off again when it goes. */
    private static void weight(BossEntity boss, Vec3 centre) {
        until("a weight that hangs", 300, () -> next(centre) != null);
        BlockPos weight = on(() -> next(centre));
        boolean flying = on(() -> local(me().position()).y > 3);
        if (!flying) teleport(new Vec3(weight.getX() * 0.55 + 0.5, 1, 276.5 + (weight.getZ() - 276) * 0.55));
        until("it to be done with its attack", 200, () -> boss.isDown() || boss.getEnemyState() == EnemyState.MOVE || boss.getEnemyState() == EnemyState.RECOVER);
        if (on(boss::isDown)) return;
        // It only minds what comes down near it, so it is brought to the mark first.
        Vec3 mark = on(() -> site.site.world(new Vec3(weight.getX() + 0.5, 1, weight.getZ() + 0.5)));
        until("it to come near the mark", 400, () -> boss.isDown() || boss.position().subtract(mark).horizontalDistance() < 6);
        if (on(boss::isDown)) return;
        hang(weight);
        quick("garbage_collection_boss_r" + on(boss::round) + "_hanging");
        letGo();
        until("the weight to land", 80, () -> !site.weights().isComingDown(weight));
        log("    weight {}: it is at {}, {}", weight.toShortString(), on(() -> local(boss.position())), on(boss::getEnemyState));
    }

    private static BlockPos next(Vec3 centre) {
        return site.site.weights.stream().map(Site.Weight::pos).filter(p -> p.getZ() > 262 && site.weights().isHanging(p))
                .min(Comparator.comparingDouble(p -> Vec3.atCenterOf(site.site.world(p)).distanceTo(me().position()))).orElse(null);
    }

    /** In the last round the handles are on two sides: which of them is next. */
    private static boolean otherSide;

    /** Out of a wall comes a drawer, up onto it by its anchor, and the handle on the boss that shows from there. */
    private static void handle(StackerEntity boss, Vec3 centre) {
        until("the stacker to be up with its handles", 300, () -> boss.handles().size() > 0 || boss.getEnemyState() == EnemyState.MOVE);
        double yaw = on(() -> (double) boss.getYRot()) + (boss.round() == 2 ? 180 : boss.round() == 3 ? (otherSide ? -90 : 90) : 0);
        Vec3 way = com.killclaude.enemy.KcEnemyEntity.dirOfYaw((float) yaw);
        // A handle that faces straight along one of the two is seen from either drawer of that side: the one I am nearer.
        Vec3 me = on(() -> local(me().position()));
        int x = Math.abs(way.x) < 0.4 ? (me.x < 0.5 ? -1 : 1) : way.x < 0 ? -1 : 1;
        int z = Math.abs(way.z) < 0.4 ? (me.z < 258.5 ? -1 : 1) : way.z < 0 ? -1 : 1;
        String id = "boss_" + (z < 0 ? "n" : "s") + (x < 0 ? "w" : "e");
        boolean there = on(() -> local(me().position()).y > 13 && local(me().position()).x * x > 6 && (local(me().position()).z - 258.5) * z > 4);
        if (!there) {
            teleport(new Vec3(0.5 + 3 * x, 9, 258.5 + 8 * z));
            until("the drawer " + id + "'s handle", 300, () -> site.handles().entity(id) != null && site.handles().entity(id).isReady());
            pull(on(() -> site.handles().entity(id)));
            waitTicks(28);
            // What it shoots may have knocked me under the drawer, where the anchor is hidden.
            teleport(new Vec3(0.5 + 3 * x, 9, 258.5 + 8 * z));
            waitTicks(2);
            grab(new BlockPos(8 * x, 19, 258 + 8 * z));
            letGo();
            waitTicks(14);
            Vec3 on = on(() -> local(me().position()));
            check(on.y > 13, "not up on " + id + ": " + on);
        }
        until("a handle on the boss", 100, () -> !boss.handles().isEmpty());
        HandleEntity handle = on(() -> boss.handles().stream().min(Comparator.comparingDouble(h -> h.position().distanceTo(me().position()))).orElseThrow());
        PlaygroundSelfTest.aimAt = handle::aimPoint;
        waitTicks(4);
        quick("pull_request_boss_r" + on(boss::round) + "_handle");
        pull(handle);
        if (boss.round() == 3) otherSide = !otherSide;
    }

    // ---- Moves ----------------------------------------------------------------------------------

    static void start(String id) {
        start(id, id);
    }

    /** @param wanted how the run is asked for: the branch's id for its boss */
    private static void start(String id, String wanted) {
        act(() -> RunSelfTest.server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(RunSelfTest.server, List.of(me()), "terraces", RunSelfTest.SEED, StartingSet.BLADE, wanted));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        run = RunManager.current();
        site = run.sites().stream().filter(x -> x.site.id.equals(id)).findFirst().orElseThrow();
        waitTicks(100);
    }

    static void end() {
        letGo();
        PlaygroundSelfTest.aimAt = null;
        act(RunManager::quit);
        waitTicks(30);
        int left = on(() -> (int) java.util.stream.StreamSupport.stream(RunSelfTest.server.getLevel(KcIds.RUN).getAllEntities().spliterator(), false).filter(e -> e.getTags().contains(Site.RUN_TAG)).count());
        check(left == 0, left + " things of the run are left");
    }

    static void teleport(Vec3 at) {
        letGo();
        act(() -> {
            run.teleport(me(), site.site.world(at), 0);
            site.forgetGround(me(), site.site.world(at));
        });
    }

    static Vec3 local(Vec3 world) {
        return world.subtract(Vec3.atLowerCornerOf(site.site.origin));
    }

    static boolean free(BlockPos at) {
        return site.level.getBlockState(site.site.world(at)).isAir();
    }

    private static void letGo() {
        PlaygroundSelfTest.holdUse = false;
    }

    /** Fires at an anchor, from the ground or in the middle of a swing, and holds on until it is there. */
    private static void grab(BlockPos anchor) {
        Vec3 at = site.site.world(Vec3.atCenterOf(anchor));
        PlaygroundSelfTest.aimAt = () -> at;
        waitTicks(3);
        letGo();
        waitTicks(2);
        PlaygroundSelfTest.holdUse = true;
        int start = RunSelfTest.ticks;
        while (on(() -> HookMotion.chest(me()).distanceTo(at)) > 2.4) {
            if (RunSelfTest.ticks - start > 45) {
                check(false, "never got to anchor " + anchor.toShortString() + ", " + on(() -> local(me().position())));
                return;
            }
            waitTicks(1);
        }
        log("    at {} after {} ticks", anchor.toShortString(), RunSelfTest.ticks - start);
    }

    /** The same, and stays until it falls. */
    private static void hang(BlockPos weight) {
        waitTicks(4);
        grab(weight);
        until("weight " + weight.toShortString() + " to go", 80, () -> free(weight));
    }

    private static void pull(HandleEntity handle) {
        PlaygroundSelfTest.aimAt = handle::aimPoint;
        waitTicks(6);
        PlaygroundSelfTest.holdUse = true;
        int start = RunSelfTest.ticks;
        while (on(() -> handle.isReady() && !handle.isRemoved())) {
            if (RunSelfTest.ticks - start > 60) {
                check(false, "the handle at " + on(() -> local(handle.position())) + " never came, I am at " + on(() -> local(me().position())));
                break;
            }
            waitTicks(1);
        }
        log("    pulled after {} ticks", RunSelfTest.ticks - start);
        letGo();
    }

    private static void jump() {
        PlaygroundSelfTest.holdJump = true;
        waitTicks(3);
        PlaygroundSelfTest.holdJump = false;
    }

    /** Runs at a spot and jumps off just before an edge. */
    private static void leap(Vec3 toward, double edge, String onto) {
        PlaygroundSelfTest.aimAt = () -> site.site.world(toward);
        waitTicks(6);
        // Room for a run-up, as a player would take it.
        PlaygroundSelfTest.holdBack = true;
        for (int i = 0; i < 40 && on(() -> local(me().position()).z > edge - 4.2); i++) waitTicks(1);
        PlaygroundSelfTest.holdBack = false;
        PlaygroundSelfTest.holdForward = true;
        until("the edge before " + onto, 60, () -> local(me().position()).z > edge - 0.9);
        jump();
        try {
            until("a landing on " + onto, 60, () -> local(me().position()).z > edge + 2 && SableBridge.bodyUnder(me()) != null && me().onGround());
        } catch (RunSelfTest.Failed e) {
            log("    I am at {}, the drawers are out {} and {}", on(() -> local(me().position())), reach("west"), reach("east"));
            throw e;
        } finally {
            PlaygroundSelfTest.holdForward = false;
        }
        PlaygroundSelfTest.holdForward = false;
    }

    /** Forward, with a jump now and then. */
    private static void walk(java.util.function.BooleanSupplier there, int limit) {
        PlaygroundSelfTest.holdForward = true;
        int start = RunSelfTest.ticks;
        while (RunSelfTest.ticks - start < limit && !on(there::getAsBoolean)) {
            if (on(() -> me().horizontalCollision || local(me().position()).z > 44)) jump();
            waitTicks(4);
        }
        PlaygroundSelfTest.holdForward = false;
        waitTicks(12);
    }
}
