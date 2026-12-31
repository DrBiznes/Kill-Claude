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
import com.killclaude.enemy.boss.ExpressEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A robot fights The Express on the turntable: it throws the levers with real clicks so that the table points at the buffer, and
 * hits the engine while its door hangs open: gradlew runRunSelfTest -Pboss=final/express.
 */
final class ExpressRobot {
    private ExpressRobot() {}

    static void fight(MinecraftServer server) {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), "frontier", RunSelfTest.SEED, StartingSet.BLADE, "finale/short_fuse/heist/express"));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        Run run = RunManager.current();
        LiveSite site = run.hub();
        waitTicks(60);
        Vec3 middle = on(() -> site.site.world(site.site.examFloor.centre()));
        RunSelfTest.ring(site);
        until("the way to the last fight", site.site.examDelay + 100, () -> site.fighting(Run.EXAM));
        until("the boss", 400, () -> RunSelfTest.enemies(site.level).stream().anyMatch(e -> e instanceof ExpressEntity));
        ExpressEntity boss = on(() -> (ExpressEntity) RunSelfTest.enemies(site.level).stream().filter(e -> e instanceof ExpressEntity).findFirst().orElseThrow());
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        waitTicks(40);
        quick("express_1_enters");

        Set<String> shots = new HashSet<>();
        int began = RunSelfTest.ticks, clicks = 0, turned = 0;
        while (!on(boss::isFreed)) {
            if (RunSelfTest.ticks - began > 9000) throw new RunSelfTest.Failed("stuck in round " + on(() -> boss.round() + " " + boss.getEnemyState() + ", heading " + boss.heading() + ", buffer " + boss.buffer()));
            EnemyState state = on(boss::getEnemyState);
            int round = on(boss::round), buffer = on(boss::buffer), heading = on(boss::heading);
            if (round > 1 && shots.add("crew" + round)) check(on(boss::crew) > 0, "no Token came with round " + round);
            BlockPos lever = BlockPos.containing(middle).offset(ExpressEntity.lever(buffer));
            Vec3 beside = Vec3.atBottomCenterOf(lever).add(Vec3.atLowerCornerOf(ExpressEntity.lever(buffer)).multiply(1, 0, 1).normalize().scale(1.6)).add(0, -1, 0);
            if (state == EnemyState.STUNNED) {
                if (shots.add("down" + round)) {
                    PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
                    waitTicks(10);
                    quick("express_r" + round + "_down");
                }
                act(() -> Combat.api().damage(DamageEvent.of(me(), boss, KcIds.id("selftest"), DamageEvent.Kind.MELEE, 30).noCrit().hitStop(0)));
                waitTicks(8);
                continue;
            }
            if (round == 3 && on(boss::dents) == 1 && shots.add("dented")) {
                PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
                waitTicks(12);
                quick("express_r3_dented");
            }
            boolean runs = state == EnemyState.ATTACK && on(() -> boss.getDeltaMovement() != null) && on(() -> boss.position().subtract(middle).horizontalDistance() > 1);
            if (heading != buffer && !runs) {
                // A real click on the lever that faces the buffer.
                act(() -> run.teleport(me(), beside, 0));
                PlaygroundSelfTest.aimAt = () -> Vec3.atCenterOf(lever).add(0, -0.3, 0);
                waitTicks(6);
                RunSelfTest.clickUse = true;
                waitTicks(6);
                clicks++;
                if (on(boss::heading) == buffer) turned++;
                if (shots.add("lever")) quick("express_lever");
                continue;
            }
            if (state == EnemyState.TELEGRAPH && shots.add("warn" + round)) {
                PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
                waitTicks(25);
                quick("express_r" + round + "_warns");
            }
            act(() -> run.teleport(me(), beside, 0));
            waitTicks(2);
        }
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        log("  express: free after {} s, {} into the buffer, {} down another track, {} of {} clicks turned the table", (RunSelfTest.ticks - began) / 20, on(boss::buffered), on(boss::sheds), turned, clicks);
        check(on(boss::buffered) >= 4, "it ran into the buffer only " + on(boss::buffered) + " times: round 3 alone takes two");
        check(turned > 0, "no click on a lever turned the table");
        waitTicks(125);
        quick("express_4_freed");
        check(on(boss::crew) == 0, on(boss::crew) + " of its Tokens are still about after it was freed");
        long left = on(() -> BlockPos.betweenClosedStream(BlockPos.containing(middle).offset(-28, -1, -28), BlockPos.containing(middle).offset(28, 4, 28))
                .filter(at -> site.level.getBlockState(at).is(Blocks.LEVER) || site.level.getBlockState(at).is(Blocks.YELLOW_CONCRETE) || site.level.getBlockState(at).is(Blocks.GOLD_BLOCK) || site.level.getBlockState(at).is(Blocks.POLISHED_DEEPSLATE)).count());
        check(left == 0, left + " blocks of its rails, buffer or levers are left on the table");
        until("the run to be won", 1200, () -> RunManager.current() != run || run.outcome() != null);
        PlaygroundSelfTest.aimAt = null;
        act(RunManager::quit);
        waitTicks(20);
    }
}
