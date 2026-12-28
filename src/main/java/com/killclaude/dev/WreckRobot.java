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
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.boss.FigureheadEntity;
import com.killclaude.rooms.content.branches.wreck.Ship;
import com.killclaude.rooms.content.branches.wreck.Side;
import com.killclaude.rooms.content.branches.wreck.Wreck;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A robot rolls The Wreck from its stern to its bow: gradlew runRunSelfTest -Pboss=branch/wreck. It uses nothing but the winches, brings the ball home
 * by the shortest way, and rolls the ship under The Figurehead in every round. Whole runs do it too, without the pictures and up to the boss.
 */
final class WreckRobot {
    private WreckRobot() {}

    private static final int CABIN = 28, GUNS_IN = 44, GUNS = 59, GALLEY = 85, LONG_IN = 109, LONG_OUT = 136, FORE = 153, MAST = 185;

    static void branch(MinecraftServer server) {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), "cache", RunSelfTest.SEED, StartingSet.BLADE, "branch/wreck"));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        waitTicks(60);
        Run run = RunManager.current();
        LiveSite live = on(() -> run.sites().stream().filter(s -> s.site.id.equals(Wreck.ID)).findFirst().orElseThrow());
        puzzles(run, live, true);
        put(live, 0, MAST - 12);
        until("The Figurehead", 300, () -> live.fighting("boss"));
        for (int round = 1; round <= 3; round++) round(live, round);
        until("the end of the fight", 400, () -> live.isCleared("boss"));
        until("the ship on its keel", 200, () -> side(live) == Side.KEEL);
        waitTicks(40);
        put(live, 0, 201);
        look(live, new Vec3(0.5, 6, 224), true, "9_way_out");
        act(RunManager::quit);
        waitTicks(20);
        PlaygroundSelfTest.aimAt = null;
    }

    static void puzzles(Run run, LiveSite live, boolean pictures) {
        MinecraftServer server = live.level.getServer();
        float fast = on(() -> server.tickRateManager().tickrate());
        act(() -> server.tickRateManager().setTickRate(20));

        until("the ship at rest", 200, () -> !Wreck.ship(live).busy());
        lie(live, Side.KEEL, CABIN);
        put(live, 0, 21);
        look(live, new Vec3(0, 7, 36), pictures, "0_cabin");
        // The door is at floor height now, but it is locked.
        roll(live, CABIN, -1, pictures ? "1_roll" : null);
        put(live, 0, 35);
        waitTicks(10);
        check(!on(() -> live.facts().has(Wreck.ID, "cabin_open")), "the cabin opens without its key");
        roll(live, CABIN, 1, null);
        put(live, 0, 30);
        roll(live, CABIN, 1, null);
        until("the key", 200, () -> Wreck.cabin(live).key() != null);
        Vec3 key = on(() -> Wreck.cabin(live).key());
        look(live, key, pictures, "1_key");
        act(() -> live.run.teleport(me(), live.site.world(key.add(1, 0, 0)), 0));
        until("the key in hand", 60, () -> Wreck.cabin(live).hasKey());
        lie(live, Side.PORT, CABIN);
        put(live, 0, 35);
        until("the cabin's door", 60, () -> live.facts().has(Wreck.ID, "cabin_open"));
        look(live, new Vec3(-48, 3, 42), pictures, "1_door");
        walk(live, 45);

        look(live, new Vec3(-48, 4, 74), pictures, "2_guns");
        fight(run, live, "guns", 52);
        // Once with somebody in a lane, for the picture.
        put(live, 3, 50);
        roll(live, GUNS, 1, pictures ? "2_cannons" : null);
        put(live, 0, 72);
        walk(live, 83);

        look(live, new Vec3(0, 12, 99), pictures, "3_galley");
        List<Integer> way = on(() -> Wreck.galley(live).solution());
        check(way.size() >= 7, "the ball only takes " + way.size() + " rolls");
        for (int i = 0; i < way.size(); i++) {
            check(!on(() -> Wreck.galley(live).done()), "the ball is home before the last roll");
            roll(live, GALLEY, way.get(i), null);
            if (i == way.size() / 2) look(live, new Vec3(on(() -> side(live)) == Side.KEEL ? 0 : side(live) == Side.PORT ? -48 : 48, 12, 99), pictures, "3_ball");
        }
        until("the ball in the ring", 200, () -> Wreck.galley(live).done());
        waitTicks(20);
        lie(live, Side.STARBOARD, GALLEY);
        put(live, 0, 96);
        walk(live, 107);

        look(live, new Vec3(48, 4, 140), pictures, "4_hold");
        fight(run, live, "hold", 112);
        lie(live, Side.PORT, LONG_OUT);
        put(live, 0, 138);
        walk(live, 149);
        look(live, new Vec3(-48, 4, 158), pictures, "5_forecastle");
        lie(live, Side.KEEL, FORE);
        act(() -> server.tickRateManager().setTickRate(fast));
        PlaygroundSelfTest.aimAt = null;
        log("  the wreck: rolled as far as the forecastle, with {} rolls for the ball", way.size());
    }

    /** First with her anchor in the floor, which does nothing, and then while it is out. */
    private static void round(LiveSite live, int round) {
        until("round " + round, 400, () -> boss(live) != null && boss(live).round() == round && boss(live).getEnemyState() == EnemyState.MOVE && !Wreck.ship(live).busy());
        put(live, 0, MAST - 11);
        PlaygroundSelfTest.aimAt = () -> boss(live) == null ? me().getEyePosition() : boss(live).position().add(0, 1.5, 0);
        waitTicks(12);
        quick("wreck_6_round" + round);
        boolean[] pulled = {false}, still = {round != 1};
        for (int tries = 0; tries < 1500 && !on(() -> boss(live).isDown() || boss(live).hanging()); tries++) {
            act(() -> {
                me().setHealth(me().getMaxHealth());
                Ship ship = Wreck.ship(live);
                if (ship.busy()) return;
                FigureheadEntity boss = boss(live);
                boolean out = boss.anchorOut() && boss.getEnemyState() == EnemyState.TELEGRAPH;
                if (!still[0] && boss.getEnemyState() == EnemyState.MOVE) still[0] = true;
                else if (!out) return;
                pulled[0] = true;
                pull(live, MAST - 10, ship.side() == Side.KEEL ? 1 : ship.side() == Side.PORT ? 1 : -1);
            });
            waitTicks(1);
        }
        check(pulled[0], "round " + round + ": her anchor never came out");
        check(on(() -> boss(live).isDown() || boss(live).hanging()), "round " + round + ": no roll threw The Figurehead");
        if (round == 3) {
            check(on(() -> boss(live).hanging()), "she never caught the mast in the last round");
            waitTicks(20);
            quick("wreck_7_hangs");
            until("the winches again", 100, () -> !Wreck.ship(live).busy());
            act(() -> pull(live, MAST - 10, side(live) == Side.STARBOARD ? -1 : 1));
            until("her fall from the mast", 60, () -> boss(live).isDown());
        }
        waitTicks(24);
        quick("wreck_7_down" + round);
        act(() -> Combat.api().damage(DamageEvent.of(me(), boss(live), KcIds.id("selftest"), DamageEvent.Kind.MELEE, 5000).noCrit().hitStop(0)));
        waitTicks(20);
        log("  the figurehead: round {} done", round);
    }

    private static @Nullable FigureheadEntity boss(LiveSite live) {
        for (Entity e : live.level.getAllEntities()) if (e instanceof FigureheadEntity boss && boss.isAlive()) return boss;
        return null;
    }

    private static Side side(LiveSite live) {
        return Wreck.ship(live).side();
    }

    private static void pull(LiveSite live, int z, int way) {
        RunSelfTest.click(live, Wreck.winchAt(side(live), z, way));
    }

    /** Pulls a winch and waits for everything to lie still. Nobody may be left behind. */
    private static void roll(LiveSite live, int z, int way, @Nullable String picture) {
        until("the ship at rest", 300, () -> !Wreck.ship(live).busy());
        Side from = on(() -> side(live));
        Vec3 before = on(() -> me().position());
        // Its eyes stay where they are: the first picture after the roll has to be the one from before.
        if (picture != null) {
            PlaygroundSelfTest.aimAt = null;
            waitTicks(4);
            quick("wreck_" + picture + "_before");
        }
        act(() -> pull(live, z, way));
        until("a roll from " + from, 60, () -> side(live) != from);
        if (picture != null) for (int i = 0; i < 6; i++) quick("wreck_" + picture + i);
        check(on(() -> Math.abs(me().getX() - live.site.origin.getX() - (side(live).ordinal() - 1) * 48) < 14), "the robot was left behind in a roll from " + from);
        check(on(() -> Math.abs(me().getZ() - before.z)) < 8, "a roll took the robot along the ship");
        until("the ship at rest", 300, () -> !Wreck.ship(live).busy());
        until("the floor", 60, () -> me().onGround());
    }

    private static void lie(LiveSite live, Side side, int z) {
        while (on(() -> side(live)) != side) roll(live, z, on(() -> side(live)).ordinal() < side.ordinal() ? 1 : -1, null);
    }

    private static void fight(Run run, LiveSite live, String id, int z) {
        if (on(() -> live.isCleared(id))) return;
        if (!on(() -> live.fighting(id))) put(live, 0, z);
        until(id, 200, () -> live.fighting(id));
        slay(id, run, live, () -> live.isCleared(id));
        waitTicks(10);
    }

    private static Vec3 floor(LiveSite live, double across, double z) {
        Side side = on(() -> side(live));
        return new Vec3((side.ordinal() - 1) * 48 + 0.5 + across, side == Side.KEEL ? 5 : 1, z + 0.5);
    }

    private static void put(LiveSite live, double across, double z) {
        Vec3 to = floor(live, across, z);
        act(() -> live.run.teleport(me(), live.site.world(to), 0));
        waitTicks(6);
    }

    /** Straight on to the bow, on its own feet: through a tunnel. */
    private static void walk(LiveSite live, double z) {
        Vec3 to = live.site.world(floor(live, 0, z));
        PlaygroundSelfTest.aimAt = () -> to.add(0, 1.6, 0);
        waitTicks(6);
        PlaygroundSelfTest.holdForward = true;
        try {
            until("a walk to " + z, 300, () -> me().getZ() > to.z - 0.8);
        } finally {
            PlaygroundSelfTest.holdForward = false;
        }
    }

    private static void look(LiveSite live, Vec3 local, boolean pictures, String name) {
        PlaygroundSelfTest.aimAt = () -> live.site.world(local);
        if (!pictures) return;
        waitTicks(14);
        quick("wreck_" + name);
    }
}
