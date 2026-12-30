package com.killclaude.dev;

import static com.killclaude.dev.RunSelfTest.act;
import static com.killclaude.dev.RunSelfTest.check;
import static com.killclaude.dev.RunSelfTest.log;
import static com.killclaude.dev.RunSelfTest.me;
import static com.killclaude.dev.RunSelfTest.on;
import static com.killclaude.dev.RunSelfTest.until;
import static com.killclaude.dev.RunSelfTest.waitTicks;

import com.killclaude.KcIds;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.CollectorArmEntity;
import com.killclaude.enemy.boss.CollectorArmEntity.Phase;
import com.killclaude.enemy.boss.CollectorEntity;
import com.killclaude.enemy.boss.ThermostatEntity;
import com.killclaude.rooms.content.parked.collector.CollectorCourt;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Fights The Thermostat with the real client, in its own arena, and The Collector on the court it is parked on. Part of {@link RunSelfTest}. */
final class LastBossRobot {
    private LastBossRobot() {}

    private static LiveSite site;
    private static Run run;
    private static Vec3 middle;
    /** What its pictures start with. */
    private static String called;
    private static final Set<String> SHOTS = new HashSet<>();

    static boolean knows(String boss) {
        return boss.endsWith("/thermostat") || boss.endsWith("/collector");
    }

    static void fight(String id) {
        called = id.substring(id.lastIndexOf('/') + 1);
        act(() -> RunSelfTest.server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(RunSelfTest.server, List.of(me()), called.equals("thermostat") ? "cold_storage" : CollectorCourt.ID, RunSelfTest.SEED, RunSelfTest.SET, id));
        if (refused != null) throw new IllegalStateException("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        run = RunManager.current();
        site = run.hub();
        waitTicks(60);
        middle = on(() -> site.site.world(site.site.examFloor.centre()));
        // A court has no bell: the fight starts by itself.
        if (called.equals("thermostat")) RunSelfTest.ring(site);
        until("the way to the last fight", site.site.examDelay + 600, () -> site.fighting(Run.EXAM));
        Supplier<BossEntity> find = () -> RunSelfTest.enemies(site.level).stream().filter(e -> e instanceof ThermostatEntity || e instanceof CollectorEntity).map(e -> (BossEntity) e).findFirst().orElse(null);
        until("the boss", 400, () -> find.get() != null);
        BossEntity boss = on(find);
        // The level clears its own things away for the fight, so not before now.
        Map<BlockPos, BlockState> before = on(LastBossRobot::floor);
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        waitTicks(30);
        quick("1_enters");
        PlaygroundSelfTest.aimAt = () -> middle.add(30, 0, 14);
        waitTicks(12);
        quick("1_edge");
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        int began = RunSelfTest.ticks, round = 0, started = 0;
        Map<String, Integer> did = new HashMap<>();
        while (!on(boss::isFreed)) {
            if (RunSelfTest.ticks - began > 9000) throw new IllegalStateException("stuck in round " + on(() -> boss.round() + " " + boss.getEnemyState() + ", I am at " + me().position().subtract(middle)));
            if (on(boss::round) != round) {
                if (round > 0) log("  round {} won in {} s, seen {}", round, (RunSelfTest.ticks - started) / 20, did);
                round = on(boss::round);
                started = RunSelfTest.ticks;
                did.clear();
            }
            EnemyState state = on(boss::getEnemyState);
            if (state == EnemyState.STUNNED) {
                PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
                BooleanSupplier far = () -> me().position().subtract(boss.position()).horizontalDistance() > 4;
                PlaygroundSelfTest.holdForward = on(far::getAsBoolean);
                shot("r" + round + "_down", 0);
                if (!PlaygroundSelfTest.holdForward) RunSelfTest.attack();
                waitTicks(1);
                continue;
            }
            RunSelfTest.holdAttack = false;
            PlaygroundSelfTest.holdForward = false;
            // It gets to show what it can do for a while.
            boolean wins = RunSelfTest.ticks - started > 700;
            if (boss instanceof ThermostatEntity it) thermostat(it, round, state, wins, did);
            else thieving((CollectorEntity) boss, round, state, wins, did);
        }
        RunSelfTest.holdAttack = false;
        PlaygroundSelfTest.holdForward = false;
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        log("  round {} won in {} s, seen {}", round, (RunSelfTest.ticks - started) / 20, did);
        log("  fought in {} s with the {}", (RunSelfTest.ticks - began) / 20, RunSelfTest.SET.id());
        place(middle.add(0, 0, -10));
        waitTicks(125);
        quick("4_freed");
        Map<BlockPos, BlockState> after = on(LastBossRobot::floor);
        long changed = before.entrySet().stream().filter(e -> after.get(e.getKey()) != e.getValue()).count();
        check(changed == 0, changed + " blocks of the floor are not as they were");
        until("the run to be won", 1200, () -> RunManager.current() != run || run.outcome() != null);
        if (RunManager.current() == run) {
            place(middle.add(-4, 0, -8));
            PlaygroundSelfTest.aimAt = () -> middle.add(6, 4, -50);
            waitTicks(20);
            quick("5_won");
        }
        PlaygroundSelfTest.aimAt = null;
        act(RunManager::quit);
        waitTicks(20);
    }

    private static Map<BlockPos, BlockState> floor() {
        Map<BlockPos, BlockState> out = new HashMap<>();
        BlockPos at = BlockPos.containing(middle);
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-22, -1, -22), at.offset(22, 3, 22))) out.put(pos.immutable(), site.level.getBlockState(pos));
        return out;
    }

    private static void place(Vec3 at) {
        act(() -> run.teleport(me(), new Vec3(at.x, middle.y + 0.1, at.z), 0));
    }

    private static void quick(String name) {
        RunSelfTest.quick(called + "_" + name);
    }

    /** One picture of each kind. @param in ticks after now */
    private static void shot(String name, int in) {
        if (!SHOTS.add(name)) return;
        waitTicks(in);
        quick(name.toLowerCase(Locale.ROOT));
    }

    /** Looks on from a little way off, and stands before its dial once its needle creeps. */
    private static void thermostat(ThermostatEntity boss, int round, EnemyState state, boolean wins, Map<String, Integer> did) {
        String doing = state + "_" + on(boss::doing);
        did.merge(doing, 1, Integer::sum);
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        if (state == EnemyState.TELEGRAPH && on(boss::isCreeping) && wins) {
            Vec3 before = on(() -> boss.position().add(KcEnemyEntity.dirOfYaw(boss.getYRot()).scale(3.8)));
            if (on(() -> me().position().subtract(before).horizontalDistance() > 1.8)) place(before);
            RunSelfTest.attack();
            shot("r" + round + "_knocked", 6);
            waitTicks(1);
            return;
        }
        Vec3 from = on(() -> me().position().subtract(boss.position()));
        if (from.horizontalDistance() > 15 || from.horizontalDistance() < 6 || on(() -> me().position().subtract(middle).horizontalDistance() > 18)) {
            place(on(() -> boss.position().add(middle.subtract(boss.position()).multiply(1, 0, 1).add(0.1, 0, -0.1).normalize().scale(11))));
            waitTicks(3);
        }
        if (state == EnemyState.TELEGRAPH || state == EnemyState.ATTACK) shot("r" + round + "_" + doing, state == EnemyState.TELEGRAPH ? 12 : 8);
        waitTicks(2);
    }

    /** Looks at one arm after another, and once it has seen enough beats the nearest one off. */
    private static void thieving(CollectorEntity boss, int round, EnemyState state, boolean wins, Map<String, Integer> did) {
        CollectorArmEntity arm = on(() -> boss.arms().stream().filter(a -> !a.isEmpty() && a.phase() != Phase.UNDER && a.phase() != Phase.RISING)
                .min(java.util.Comparator.comparingDouble(a -> a.distanceToSqr(me()))).orElse(null));
        if (state == EnemyState.TELEGRAPH) {
            did.merge("MINE", 1, Integer::sum);
            PlaygroundSelfTest.aimAt = () -> boss.position().add(0, 3, 0);
            place(middle.add(0, 0, -11));
            shot("r" + round + "_mine", 12);
            waitTicks(4);
            return;
        }
        if (wins && arm != null) {
            PlaygroundSelfTest.aimAt = () -> arm.getBoundingBox().getCenter();
            if (on(() -> me().position().subtract(arm.position()).horizontalDistance() > 3)) place(on(() -> arm.position().add(middle.subtract(arm.position()).normalize().scale(-2.4))));
            RunSelfTest.attack();
            shot("r" + round + "_beaten", 12);
            waitTicks(1);
            // In round 3 it gets to fetch one of them first.
            if (round == 3 && on(() -> boss.arms().stream().anyMatch(a -> a.lying(1) > 0)) && SHOTS.add("felt")) {
                RunSelfTest.holdAttack = false;
                CollectorArmEntity lies = on(() -> boss.arms().stream().filter(a -> a.lying(1) > 0).findFirst().orElseThrow());
                PlaygroundSelfTest.aimAt = () -> lies.position().add(0, 1, 0);
                place(on(() -> lies.position().add(middle.subtract(lies.position()).normalize().scale(6))));
                waitTicks(60);
                quick("r3_lies");
                until("a hand to feel for it", 300, () -> lies.phase() == Phase.FELT_FOR || !lies.isEmpty());
                waitTicks(20);
                quick("r3_felt_for");
            }
            return;
        }
        CollectorArmEntity rises = on(() -> boss.arms().stream().filter(a -> a.phase() == Phase.RISING).findFirst().orElse(null));
        if (rises != null && !SHOTS.contains("rises")) {
            PlaygroundSelfTest.aimAt = () -> rises.position().add(0, 1, 0);
            shot("rises", 2);
        }
        CollectorArmEntity busy = on(() -> boss.arms().stream().filter(a -> a.phase() == Phase.TELEGRAPH || a.phase() == Phase.ATTACK).findFirst().orElse(null));
        if (on(() -> me().position().subtract(middle).horizontalDistance() < 14 || me().position().subtract(middle).horizontalDistance() > 19)) place(middle.add(0, 0, -16));
        if (busy == null) {
            PlaygroundSelfTest.aimAt = () -> boss.position().add(0, 3, 0);
            shot("r" + round + "_all", 30);
            waitTicks(2);
            return;
        }
        String doing = on(() -> busy.thing() + "_" + busy.phase());
        did.merge(doing, 1, Integer::sum);
        PlaygroundSelfTest.aimAt = () -> busy.position().add(0, 2.5, 0);
        if (!SHOTS.contains(doing)) {
            place(on(() -> busy.position().add(middle.subtract(busy.position()).normalize().cross(new Vec3(0, 1, 0)).scale(7))));
            shot(doing, on(busy::phase) == Phase.ATTACK && busy.thing() == CollectorArmEntity.Thing.ANCHOR ? 0 : 9);
        }
        waitTicks(2);
    }
}
