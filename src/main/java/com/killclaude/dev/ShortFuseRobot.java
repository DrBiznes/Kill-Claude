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
import com.killclaude.enemy.boss.StampMillEntity;
import com.killclaude.KcIds;
import com.killclaude.rooms.content.frontier.hidden.short_fuse.Dynamite;
import com.killclaude.rooms.content.frontier.FrontierModule;
import com.killclaude.rooms.content.frontier.hidden.short_fuse.ShortFuse;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

/** A robot solves Short Fuse with real sticks and wins its fights: gradlew runRunSelfTest -Pboss=branch/short_fuse. */
final class ShortFuseRobot {
    private ShortFuseRobot() {}

    static void branch(MinecraftServer server) {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), "frontier", RunSelfTest.SEED, StartingSet.BLADE, "branch/" + ShortFuse.ID));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        waitTicks(60);
        Run run = RunManager.current();
        LiveSite live = on(() -> run.sites().stream().filter(s -> s.site.id.equals(ShortFuse.ID)).findFirst().orElseThrow());
        check(shut(live, "fuse_out"), "the way on is open before the sticks are taken");
        Site.Interact rack = live.site.interacts.stream().filter(i -> i.id().equals("rack")).findFirst().orElseThrow();
        act(() -> rack.action().accept(live, me()));
        waitTicks(10);
        check(on(() -> me().getInventory().countItem(FrontierModule.DYNAMITE.get())) == Dynamite.MOST, "the rack gave no five sticks");
        check(!shut(live, "fuse_out"), "the sticks are taken and the way on is shut");

        // Room 1. Thrown with the item, as a player does it. One rock alone falls shut again; a long fuse at one and a short one at the other do it.
        put(run, live, 0.5, 2, 28.5);
        waitTicks(40);
        check(on(() -> me().getMainHandItem().is(FrontierModule.DYNAMITE.get())), "the sticks are not in the hand after the rack");
        put(run, live, 0.5, 2, 22.5);
        waitTicks(30);
        quick("short_fuse_text_walls");
        fuse(120);
        throwStick(live, -7.5, 35.5, -12, 1.5, 35.5);
        waitTicks(30);
        quick("short_fuse_countdown");
        waitTicks(160);
        fuse(20);
        throwStick(live, -7.5, 35.5, -12, 1.5, 35.5);
        waitTicks(35);
        check(!shut(live, "rock_a"), "a stick thrown at the rock did not break it");
        quick("short_fuse_one_rock");
        waitTicks(60);
        check(shut(live, "rock_a") && shut(live, "walls_out"), "one rock alone stayed broken");
        fuse(120);
        throwStick(live, -7.5, 35.5, -12, 1.5, 35.5);
        waitTicks(50);
        fuse(60);
        throwStick(live, 8.5, 35.5, 13, 1.5, 35.5);
        waitTicks(100);
        check(!shut(live, "rock_a") && !shut(live, "rock_b") && !shut(live, "walls_out"), "a long fuse and then a short one, and the way on is shut");
        quick("short_fuse_walls");

        // Room 2. Sticks thrown from the edge of the trench, a block and a half behind the cart, until it is on the plate.
        put(run, live, 2.5, 2, 66.5);
        waitTicks(40);
        put(run, live, -5.5, 2, 58.5);
        waitTicks(30);
        quick("short_fuse_text_cart");
        put(run, live, 2.5, 2, 66.5);
        int sticks = 0;
        for (; sticks < 12 && shut(live, "cart_out"); sticks++) {
            Vec3 cart = cart(live);
            log("  short fuse: the cart is at {}", cart);
            if (cart == null) break;
            fuse(20);
            throwStick(live, 2.5, cart.z - 1.5, cart.x, cart.y - 0.5, cart.z - 1.5);
            waitTicks(90);
            if (sticks == 0) quick("short_fuse_cart");
        }
        check(!shut(live, "cart_out"), "after " + sticks + " thrown sticks the cart is not on the plate");
        log("  short fuse: {} thrown sticks sent the cart to the plate", sticks);

        // Rooms 3 and 4.
        for (Site.Fight fight : live.site.fights) {
            if (fight.id().equals("mill")) mill(run, live);
            RunSelfTest.fights(run, live, f -> f == fight);
            waitTicks(40);
            quick("short_fuse_" + fight.id());
            check(on(() -> live.isCleared(fight.id())), "the fight " + fight.id() + " was not won");
            for (String door : fight.opens()) check(!shut(live, door), "the fight " + fight.id() + " is won and " + door + " is shut");
        }
        log("  short fuse: both puzzles solved with sticks, both fights won");
        act(RunManager::quit);
        waitTicks(20);
    }

    private static void put(Run run, LiveSite live, double x, double y, double z) {
        act(() -> run.teleport(me(), live.site.world(new Vec3(x, y, z)), 0));
    }

    /** Sneak and use until the fuse is this long. */
    private static void fuse(int ticks) {
        act(() -> {
            me().setShiftKeyDown(true);
            for (int i = 0; i < 3 && Dynamite.fuse(me()) != ticks; i++) useHeld();
            me().setShiftKeyDown(false);
        });
        check(on(() -> Dynamite.fuse(me())) == ticks, "sneak and use did not cut the fuse to " + ticks);
    }

    private static void useHeld() {
        me().getCooldowns().removeCooldown(FrontierModule.DYNAMITE.get());
        me().gameMode.useItem(me(), me().level(), me().getMainHandItem(), InteractionHand.MAIN_HAND);
    }

    /** Stands at x, z on the floor, looks at a point and uses the dynamite in hand. All in the level's coordinates. */
    private static void throwStick(LiveSite live, double x, double z, double atX, double atY, double atZ) {
        act(() -> {
            if (me().getInventory().countItem(FrontierModule.DYNAMITE.get()) == 0) Dynamite.fill(me());
            Dynamite.hold(me());
            Vec3 from = live.site.world(new Vec3(x, 1, z)), way = live.site.world(new Vec3(atX, atY, atZ)).subtract(from.add(0, me().getEyeHeight(), 0));
            float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z)), pitch = (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance()));
            me().connection.teleport(from.x, from.y, from.z, yaw, pitch);
            useHeld();
        });
    }

    /** Where the cart is, in the level. */
    private static Vec3 cart(LiveSite live) {
        return on(() -> {
            java.util.UUID id = live.bodyId("cart");
            var info = id == null ? null : com.killclaude.physics.SableBridge.info(live.level, id);
            return info == null ? null : info.position().subtract(Vec3.atLowerCornerOf(live.site.origin));
        });
    }

    private static boolean shut(LiveSite live, String door) {
        return on(() -> !live.level.getBlockState(live.site.world(live.site.doors.get(door).cells().getFirst())).isAir());
    }

    /**
     * The Stamp Mill: the robot sets a real stick at its feet with a one-second fuse a second before a stamp lands, once on
     * purpose at the wrong time, and hits it while it is open. It stands still to do it; nobody has had to run from the stamps.
     */
    private static void mill(Run run, LiveSite live) {
        Vec3 stand = live.site.world(new Vec3(0.5, 1, 176.5));
        act(() -> run.teleport(me(), stand, 0));
        until("The Stamp Mill", 800, () -> {
            if (RunSelfTest.ticks % 40 == 0) run.teleport(me(), stand, 0);
            return RunSelfTest.enemies(live.level).stream().anyMatch(e -> e instanceof StampMillEntity m && m.getEnemyState() != EnemyState.SPAWNING && !m.waits());
        });
        StampMillEntity boss = on(() -> (StampMillEntity) RunSelfTest.enemies(live.level).stream().filter(e -> e instanceof StampMillEntity).findFirst().orElseThrow());
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        java.util.Set<String> shots = new java.util.HashSet<>();
        int began = RunSelfTest.ticks, sticks = 0;
        boolean wrong = false;
        while (!on(boss::isFreed)) {
            if (RunSelfTest.ticks - began > 8000) throw new RunSelfTest.Failed("the mill: stuck in round " + on(() -> boss.round() + " " + boss.getEnemyState()) + " after " + sticks + " sticks, burst " + on(boss::burst));
            EnemyState state = on(boss::getEnemyState);
            int round = on(boss::round), into = on(boss::into);
            // Seven blocks before it, wherever it has walked to.
            act(() -> run.teleport(me(), boss.position().add(com.killclaude.enemy.KcEnemyEntity.dirOfYaw(boss.getYRot()).scale(7)), boss.getYRot() + 180));
            if (state == EnemyState.STUNNED) {
                if (shots.add("open" + round)) quick("short_fuse_mill_r" + round + "_open");
                act(() -> Combat.api().damage(DamageEvent.of(me(), boss, KcIds.id("selftest"), DamageEvent.Kind.MELEE, 30).noCrit().hitStop(0)));
                waitTicks(8);
                continue;
            }
            if (state == EnemyState.ATTACK && into > 60 && shots.add("stamps" + round)) quick("short_fuse_mill_r" + round + "_stamps");
            if (!wrong && state == EnemyState.RECOVER) {
                // Between two rounds of the beat: it only rocks.
                wrong = true;
                act(() -> Dynamite.set(live.level, boss.under(2).add(0, 0.1, 0), 20, me()));
                waitTicks(24);
                check(on(boss::rocked) == 1 && !on(boss::isDown), "a stick between two beats did more than rock it: rocked " + on(boss::rocked));
                continue;
            }
            // A second before a stamp that lets a blast in lands.
            boolean now = wrong && into >= 0 && on(() -> {
                for (int beat = 0; beat < StampMillEntity.STAMPS; beat++) {
                    if (StampMillEntity.lands(beat) - into != 20) continue;
                    for (int stamp : boss.stamps(beat)) if (boss.cracked() < 0 || boss.cracked() == stamp) return true;
                }
                return false;
            });
            if (now) {
                sticks++;
                act(() -> Dynamite.set(live.level, boss.under(2).add(com.killclaude.enemy.KcEnemyEntity.dirOfYaw(boss.getYRot()).scale(1)).add(0, 0.1, 0), 20, me()));
                waitTicks(23);
                continue;
            }
            waitTicks(1);
        }
        log("  short fuse: the mill burst {} times from {} timed sticks, rocked {} times", on(boss::burst), sticks, on(boss::rocked));
        check(on(boss::burst) >= 3, "timed sticks did not go off inside it: " + on(boss::burst) + " of " + sticks);
        PlaygroundSelfTest.aimAt = null;
        waitTicks(100);
    }
}
