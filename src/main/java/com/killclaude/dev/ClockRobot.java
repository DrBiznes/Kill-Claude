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
import com.killclaude.enemy.boss.GrandfatherEntity;
import com.killclaude.rooms.content.onboarding.built.clock.ClockHandEntity;
import com.killclaude.rooms.content.onboarding.built.clock.ClockTower;
import com.killclaude.rooms.content.onboarding.built.clock.Dial;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A robot climbs The Clock Tower: gradlew runRunSelfTest -Pboss=branch/clock_tower. It puts out both rings of bells, walks the first stair, stands in the
 * way of a hand once, and rings so that the hands catch The Grandfather in every round. Whole runs do it too, without the pictures and up to the boss.
 */
final class ClockRobot {
    private ClockRobot() {}

    static final String MAP = "terraces.clock_tower.greenhouse";
    private static final int X = 107, Z = -35, FEET = 68;

    static void branch(MinecraftServer server) {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), MAP, RunSelfTest.SEED, StartingSet.BLADE, "branch/clock_tower"));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        waitTicks(60);
        Run run = RunManager.current();
        LiveSite live = run.hub();
        puzzles(run, live, true);
        until("The Grandfather", 300, () -> live.fighting("clock_top"));
        for (int round = 1; round <= 3; round++) round(live, round);
        until("the end of the fight", 400, () -> live.isCleared("clock_top"));
        waitTicks(40);
        put(live, 4, 16, 0);
        look(live, 4, 22, 1.5, -2, true, "9_wool");
        act(RunManager::quit);
        waitTicks(20);
        PlaygroundSelfTest.aimAt = null;
    }

    static void puzzles(Run run, LiveSite live, boolean pictures) {
        MinecraftServer server = live.level.getServer();
        float fast = on(() -> server.tickRateManager().tickrate());
        act(() -> server.tickRateManager().setTickRate(20));
        put(live, 0, -6, 0);
        look(live, 0, 6, 2, 0, pictures, "0_hall");
        RunSelfTest.hint(run, ClockTower.ID);
        if (pictures) wrongWay(live);
        strike(live, "clock_hall", 0, new int[] {0, 3, 2, 4, 5, 1}, pictures);
        if (pictures) stair(live);
        put(live, 1, 0, -7);
        look(live, 1, 0, 1, 6, pictures, "1_works");
        fight(run, live, "clock_works", 1, pictures);
        put(live, 2, 7, 0);
        look(live, 2, -6, 2, 0, pictures, "2_strike");
        strike(live, "clock_strike", 2, new int[] {0, 7, 1, 4, 5, 3, 6, 2}, pictures);
        put(live, 3, 0, 7);
        look(live, 3, 0, 1, -6, pictures, "3_gallery");
        fight(run, live, "clock_gallery", 3, pictures);
        act(() -> server.tickRateManager().setTickRate(fast));
        PlaygroundSelfTest.aimAt = null;
        log("  the clock tower: up to the last floor");
        if (pictures) put(live, 4, -5, 0);
    }

    /** By a way that is known to work. */
    private static void strike(LiveSite live, String id, int storey, int[] way, boolean pictures) {
        Dial dial = on(() -> ClockTower.dial(live, id));
        until("the hands", 100, () -> !dial.hands().isEmpty());
        for (int i = 0; i < way.length; i++) {
            int bell = way[i];
            check(!on(() -> live.facts().has(ClockTower.ID, id)), id + " is solved before its last bell");
            until("bell " + bell, 100, () -> dial.ready(bell));
            act(() -> RunSelfTest.click(live, dial.bell(bell)));
            waitTicks(20);
            if (i == 2 && pictures) quick("clock_" + storey + "_rung");
        }
        until(id, 60, () -> live.facts().has(ClockTower.ID, id));
    }

    /** Rings the hall's bells into a dead end: a bell no hand points at stays lit, and the dial says why it starts over. */
    private static void wrongWay(LiveSite live) {
        Dial dial = on(() -> ClockTower.dial(live, "clock_hall"));
        until("the hands", 100, () -> !dial.hands().isEmpty());
        int[] way = {3, 0, 4, 5, 1};
        for (int i = 0; i < way.length; i++) {
            int bell = way[i];
            until("bell " + bell, 100, () -> dial.ready(bell));
            act(() -> RunSelfTest.click(live, dial.bell(bell)));
            waitTicks(22);
            if (i == 1) quick("clock_0_open");
        }
        quick("clock_0_stuck");
        check(!on(() -> live.facts().has(ClockTower.ID, "clock_hall")), "the hall is solved by a dead end");
        waitTicks(110);
        quick("clock_0_again");
    }

    /** On its own feet up to the first floor. */
    private static void stair(LiveSite live) {
        put(live, 0, 8, 0);
        for (int i = 0; i <= 18; i++) {
            double a = Math.toRadians(4 + i * 14.6);
            Vec3 to = at(live, 0, Math.cos(a) * 12.2, 0, Math.sin(a) * 12.2);
            PlaygroundSelfTest.aimAt = () -> new Vec3(to.x, me().getEyeY(), to.z);
            waitTicks(3);
            PlaygroundSelfTest.holdForward = true;
            try {
                until("step " + i + " of the stair", 200, () -> me().position().subtract(to).horizontalDistance() < 1);
            } finally {
                PlaygroundSelfTest.holdForward = false;
            }
            if (i == 8) quick("clock_0_stair");
        }
        check(on(() -> me().getY()) > at(live, 1, 0, 0, 0).y - 0.6, "the stair does not reach the next floor");
    }

    private static void fight(Run run, LiveSite live, String id, int storey, boolean pictures) {
        if (on(() -> live.isCleared(id))) return;
        put(live, storey, 0, 3);
        until(id, 200, () -> live.fighting(id));
        if (pictures) {
            // In the way, until a hand gets it.
            Dial dial = on(() -> ClockTower.dial(live, id));
            waitTicks(50);
            act(() -> me().setHealth(me().getMaxHealth()));
            act(() -> RunSelfTest.click(live, dial.bell(1)));
            waitTicks(4);
            quick("clock_" + storey + "_leap");
        }
        slay(id, run, live, () -> live.isCleared(id));
        waitTicks(10);
    }

    /** Rings whenever a leap would get there without him hopping. */
    private static void round(LiveSite live, int round) {
        until("round " + round, 400, () -> boss(live) != null && boss(live).round() == round && boss(live).getEnemyState() == EnemyState.MOVE);
        Dial dial = on(() -> ClockTower.dial(live, "clock_top"));
        PlaygroundSelfTest.aimAt = () -> boss(live) == null ? me().getEyePosition() : boss(live).position().add(0, 2, 0);
        put(live, 4, -2, 0);
        waitTicks(12);
        quick("clock_5_round" + round);
        int[] rung = {0};
        for (int tries = 0; tries < 1800 && !on(() -> boss(live).isDown()); tries++) {
            act(() -> {
                me().setHealth(me().getMaxHealth());
                GrandfatherEntity boss = boss(live);
                if (boss.isDown()) return;
                Vec3 off = boss.position().subtract(at(live, 4, 0, 0, 0));
                double his = Math.toDegrees(Math.atan2(off.z, off.x));
                int most = 0;
                boolean both = true;
                for (int i = 0; i < dial.hands().size(); i++) {
                    ClockHandEntity hand = dial.hands().get(i);
                    if (hand.leaps()) return;
                    double gap = Mth.positiveModulo((his - hand.angle()) * (i == 0 ? 1 : -1), 360);
                    if (gap < 12 || gap > (round == 2 ? GrandfatherEntity.HEARS - 15 : 140)) both = false;
                    most = Math.max(most, (int) Math.ceil((gap + 12) / 30));
                }
                if (!both) return;
                for (int bell = 0; bell < dial.bells(); bell++) if (dial.number(bell) >= most && dial.ready(bell)) {
                    rung[0]++;
                    RunSelfTest.click(live, dial.bell(bell));
                    return;
                }
            });
            waitTicks(1);
        }
        check(on(() -> boss(live).isDown()), "round " + round + ": no hand caught The Grandfather after " + rung[0] + " rings");
        waitTicks(16);
        quick("clock_6_down" + round);
        act(() -> Combat.api().damage(DamageEvent.of(me(), boss(live), KcIds.id("selftest"), DamageEvent.Kind.MELEE, 5000).noCrit().hitStop(0)));
        waitTicks(20);
        log("  the grandfather: round {} done after {} rings", round, rung[0]);
    }

    private static @Nullable GrandfatherEntity boss(LiveSite live) {
        for (Entity e : live.level.getAllEntities()) if (e instanceof GrandfatherEntity boss && boss.isAlive()) return boss;
        return null;
    }

    /** From the middle of a floor. */
    private static Vec3 at(LiveSite live, int storey, double dx, double up, double dz) {
        return live.site.world(new Vec3(X + 0.5 + dx, FEET + 12 * storey + up, Z + 0.5 + dz));
    }

    private static void put(LiveSite live, int storey, double dx, double dz) {
        act(() -> live.run.teleport(me(), at(live, storey, dx, 0, dz), 0));
        waitTicks(6);
    }

    private static void look(LiveSite live, int storey, double dx, double up, double dz, boolean pictures, String name) {
        PlaygroundSelfTest.aimAt = () -> at(live, storey, dx, up, dz);
        if (!pictures) return;
        waitTicks(14);
        quick("clock_" + name);
    }
}
