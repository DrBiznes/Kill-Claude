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
import com.killclaude.enemy.boss.GhostwriterEntity;
import com.killclaude.enemy.boss.GhostwriterEntity.Attack;
import com.killclaude.rooms.content.fine_print.LastPage;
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
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Fights The Ghostwriter on its bare court with the real client (docs/layers/fine_print/GHOSTWRITER.md): looks on for a while each
 * round, then gets a letter stamped where the press will land, and steps aside for the page. Part of {@link RunSelfTest}.
 */
final class GhostwriterRobot {
    private GhostwriterRobot() {}

    private static LiveSite site;
    private static Run run;
    private static Vec3 middle;
    private static final Set<String> SHOTS = new HashSet<>();

    static boolean knows(String boss) {
        return boss.endsWith("/ghostwriter");
    }

    static void fight(String id) {
        act(() -> RunSelfTest.server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(RunSelfTest.server, List.of(me()), LastPage.ID, RunSelfTest.SEED, RunSelfTest.SET, id));
        if (refused != null) throw new IllegalStateException("start refused: " + refused.getString());
        until("the court", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        run = RunManager.current();
        site = run.hub();
        waitTicks(40);
        middle = on(() -> site.site.world(site.site.examFloor.centre()));
        Map<BlockPos, BlockState> before = on(GhostwriterRobot::floor);
        until("the last fight", 600, () -> site.fighting(Run.EXAM));
        until("the boss", 400, () -> find() != null);
        GhostwriterEntity boss = on(GhostwriterRobot::find);
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        waitTicks(30);
        quick("1_enters");
        int began = RunSelfTest.ticks, round = 0, started = 0, carried = 0;
        Map<String, Integer> did = new HashMap<>();
        boolean wasPage = false;
        double side = 0;
        while (!on(boss::isFreed)) {
            if (RunSelfTest.ticks - began > 12000) throw new IllegalStateException("stuck in round " + on(() -> boss.round() + " " + boss.getEnemyState() + " " + boss.attack() + ", I am at " + me().position().subtract(middle)));
            if (on(boss::round) != round) {
                if (round > 0) log("  round {} won in {} s, seen {}", round, (RunSelfTest.ticks - started) / 20, did);
                round = on(boss::round);
                started = RunSelfTest.ticks;
                did.clear();
            }
            EnemyState state = on(boss::getEnemyState);
            if (state == EnemyState.STUNNED) {
                PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
                BooleanSupplier far = () -> me().position().subtract(boss.position()).horizontalDistance() > 5;
                PlaygroundSelfTest.holdForward = on(far::getAsBoolean);
                shot("r" + round + "_down", 0);
                if (!PlaygroundSelfTest.holdForward) RunSelfTest.attack();
                waitTicks(1);
                continue;
            }
            RunSelfTest.holdAttack = false;
            PlaygroundSelfTest.holdForward = false;
            Attack attack = on(boss::attack);
            boolean busy = state == EnemyState.TELEGRAPH || state == EnemyState.ATTACK;
            if (busy) did.merge(attack + "_" + state, 1, Integer::sum);
            boolean page = busy && attack == Attack.PAGE;
            // After a page: was I carried over?
            if (wasPage && !page) {
                double now = on(() -> me().position().subtract(middle).dot(boss.across()));
                if (now * side < 0) carried++;
                shot("r" + round + "_landed", 2);
            }
            wasPage = page;
            // It gets to show what it can do for a while.
            boolean wins = RunSelfTest.ticks - started > (round == 1 ? 500 : 700);
            Vec3 lands = on(boss::landsOnIt), along = on(boss::along), across = on(boss::across);
            Vec3 aside = lands.add(along.scale(7)), watch = middle.subtract(across.scale(16)).add(along.scale(-9));
            Vec3 want = page ? wins ? aside : watch : wins ? lands : watch;
            // Seen from the side, so that both halves are in the picture.
            PlaygroundSelfTest.aimAt = () -> middle.add(0, 1.5, 0).add(boss.position().subtract(middle).scale(0.5));
            if (on(() -> me().position().subtract(want).horizontalDistance() > (page ? 3 : 1.5)) && !(page && state == EnemyState.ATTACK)) place(want);
            if (page && state == EnemyState.TELEGRAPH) side = on(() -> me().position().subtract(middle).dot(boss.across()));
            if (busy) shot("r" + round + "_" + attack + "_" + state, state == EnemyState.TELEGRAPH ? 14 : attack == Attack.PAGE ? 5 : attack == Attack.ROLLER ? 12 : 6);
            if (state == EnemyState.AIM) shot("r" + round + "_crease_turns", 14);
            waitTicks(2);
        }
        RunSelfTest.holdAttack = false;
        PlaygroundSelfTest.holdForward = false;
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        log("  round {} won in {} s, seen {}", round, (RunSelfTest.ticks - started) / 20, did);
        log("  fought in {} s with the {}, carried over by {} pages", (RunSelfTest.ticks - began) / 20, RunSelfTest.SET.id(), carried);
        check(carried > 0, "no page carried me over");
        place(middle.add(0, 0, 0));
        waitTicks(125);
        quick("4_freed");
        Map<BlockPos, BlockState> after = on(GhostwriterRobot::floor);
        long changed = before.entrySet().stream().filter(e -> after.get(e.getKey()) != e.getValue()).count();
        check(changed == 0, changed + " blocks of the court are not as they were");
        until("the run to be won", 1200, () -> RunManager.current() != run || run.outcome() != null);
        PlaygroundSelfTest.aimAt = null;
        act(RunManager::quit);
        waitTicks(20);
    }

    private static GhostwriterEntity find() {
        return RunSelfTest.enemies(site.level).stream().filter(e -> e instanceof GhostwriterEntity).map(e -> (GhostwriterEntity) e).findFirst().orElse(null);
    }

    private static Map<BlockPos, BlockState> floor() {
        Map<BlockPos, BlockState> out = new HashMap<>();
        BlockPos at = BlockPos.containing(middle);
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-27, -1, -27), at.offset(27, 3, 27))) out.put(pos.immutable(), site.level.getBlockState(pos));
        return out;
    }

    private static void place(Vec3 at) {
        act(() -> run.teleport(me(), new Vec3(at.x, middle.y + 0.1, at.z), me().getYRot()));
    }

    private static void quick(String name) {
        RunSelfTest.quick("ghostwriter_" + name);
    }

    /** One picture of each kind. @param in ticks after now */
    private static void shot(String name, int in) {
        if (!SHOTS.add(name)) return;
        waitTicks(in);
        quick(name.toLowerCase(Locale.ROOT));
    }
}
