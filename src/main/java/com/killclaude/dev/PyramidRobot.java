package com.killclaude.dev;

import static com.killclaude.dev.RunSelfTest.act;
import static com.killclaude.dev.RunSelfTest.check;
import static com.killclaude.dev.RunSelfTest.click;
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
import com.killclaude.enemy.boss.SphinxEntity;
import com.killclaude.rooms.content.sandbox.built.pyramid.KeyMaze;
import com.killclaude.rooms.content.sandbox.built.pyramid.Keys;
import com.killclaude.rooms.content.sandbox.built.pyramid.Pyramid;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A robot plays The Buried Pyramid: gradlew runRunSelfTest -Pboss=branch/pyramid. It digs out the door, carries the keys through all rooms by the
 * shortest way, wins both fights, and shuts the Sphinx into its tunnels. Whole runs do it too, without the pictures and up to the boss.
 */
final class PyramidRobot {
    private PyramidRobot() {}

    private static final int F = 65, U = 51;
    /** Where it stands in each room. */
    private static final Map<String, Vec3> ROOMS = Map.of("one", new Vec3(64.5, U, -70), "between", new Vec3(63.5, U, -57), "gallery", new Vec3(71, U, -42), "second", new Vec3(72.5, U, -35.4),
            "a", new Vec3(89.5, U, -44), "b", new Vec3(89.5, U, -57), "c", new Vec3(76, U, -56.5), "d", new Vec3(102.5, U, -44), "e", new Vec3(102.5, U, -57));

    static void branch(MinecraftServer server) {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), "sandbox.hourglass.pyramid", RunSelfTest.SEED, StartingSet.BLADE, "branch/pyramid"));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        waitTicks(60);
        Run run = RunManager.current();
        LiveSite live = run.hub();
        puzzles(run, live, true);
        put(live, new Vec3(83.5, F, -60));
        until("the Sphinx", 400, () -> live.fighting("pyr_chamber"));
        for (int round = 1; round <= 3; round++) round(live, round);
        until("the end of the fight", 500, () -> live.isCleared("pyr_chamber"));
        waitTicks(60);
        put(live, new Vec3(98, F, -49.5));
        look(live, new Vec3(106, F + 1.5, -49.5), true, "9_wool");
        walk(live, new Vec3(103.8, F, -49.5));
        act(RunManager::quit);
        waitTicks(20);
        PlaygroundSelfTest.aimAt = null;
    }

    static void puzzles(Run run, LiveSite live, boolean pictures) {
        MinecraftServer server = live.level.getServer();
        float fast = on(() -> server.tickRateManager().tickrate());
        act(() -> server.tickRateManager().setTickRate(20));
        put(live, new Vec3(48, F, -49.5));
        look(live, new Vec3(57, F + 3, -49.5), pictures, "0_door");
        pull(live, "pyr_dig_1");
        waitTicks(5);
        walk(live, new Vec3(61.5, F, -49.5));
        walk(live, new Vec3(59.5, F, -54));
        walk(live, new Vec3(59.5, U, -72));
        check(on(() -> me().getY() - live.site.origin.getY()) < U + 0.6, "the stairs do not reach the rooms");

        List<KeyMaze.Step> way = KeyMaze.solution();
        String at = "one";
        int turns = 0;
        for (KeyMaze.Step step : way) {
            if (step.gate() != null) {
                Keys keys = on(() -> Keys.of(live));
                boolean before = on(() -> keys.isOpen(step.gate()));
                turn(live, step.gate());
                turns++;
                check(on(() -> keys.isOpen(step.gate())) != before, step.gate() + " did not turn");
                continue;
            }
            if (step.room().equals(at)) {
                // The key that lies here.
                Vec3 to = Vec3.atBottomCenterOf(Pyramid.STANDS.get(List.of("one", "second", "c").indexOf(at))), side = ROOMS.get(at).subtract(to).multiply(1, 0, 1);
                int pocket = on(() -> Keys.of(live).pocket());
                put(live, to.add(side.normalize().scale(1.2)));
                until("a key in " + at, 40, () -> Keys.of(live).pocket() == pocket + 1);
                put(live, ROOMS.get(at));
                continue;
            }
            boolean second = step.room().equals("gallery") && at.equals("between");
            if (at.equals("between") || at.equals("one") && step.room().equals("between")) {
                if (at.equals("one")) put(live, new Vec3(64.5, U, -67));
                if (second) walk(live, new Vec3(63.5, U, -47));
                walk(live, ROOMS.get(step.room()));
            } else put(live, ROOMS.get(step.room()));
            if (second && !on(() -> live.isCleared("pyr_gallery"))) {
                until("the gallery", 200, () -> live.fighting("pyr_gallery"));
                look(live, new Vec3(61, U + 1, -36), pictures, "1_gallery");
                slay("pyr_gallery", run, live, () -> live.isCleared("pyr_gallery"));
            }
            if (pictures && !at.equals(step.room()) && "acde".contains(step.room())) look(live, new Vec3(89.5, U + 2, -50.5), turns < 9, "2_room_" + step.room());
            at = step.room();
        }
        check(on(() -> Keys.of(live).pocket()) == 3, "not all keys came along: " + on(() -> Keys.of(live).pocket()));
        for (int i = 0; i < 3; i++) {
            act(() -> click(live, new BlockPos(100, U + 1, -63)));
            waitTicks(10);
        }
        until("the great gate", 40, () -> live.facts().has(Pyramid.ID, "great"));
        check(on(() -> Keys.of(live).pocket()) == 3, "the great gate kept a key");
        walk(live, new Vec3(102.5, U, -67));
        put(live, new Vec3(95.5, U, -73));
        until("the cellar", 200, () -> live.fighting("pyr_cellar"));
        turn(live, "pyr_trap_west");
        turn(live, "pyr_trap_east");
        look(live, new Vec3(90, U, -73), pictures, "3_cellar");
        slay("pyr_cellar", run, live, () -> live.isCleared("pyr_cellar"));
        turn(live, "pyr_trap_west");
        turn(live, "pyr_trap_east");
        waitTicks(12);
        put(live, new Vec3(86, U, -72.5));
        walk(live, new Vec3(67, F, -72.5));
        check(on(() -> me().getY() - live.site.origin.getY()) > F - 0.6, "the stairs do not reach the pyramid");
        act(() -> server.tickRateManager().setTickRate(fast));
        PlaygroundSelfTest.aimAt = null;
        log("  the pyramid: {} turns of a key", turns);
    }

    /** Opens a tunnel, waits until the cat is in it, and takes the key out. */
    private static void round(LiveSite live, int round) {
        until("round " + round, 400, () -> boss(live) != null && boss(live).round() == round && boss(live).getEnemyState() == EnemyState.MOVE);
        PlaygroundSelfTest.aimAt = () -> boss(live) == null ? me().getEyePosition() : boss(live).position().add(0, 1.4, 0);
        put(live, new Vec3(72, F, -47));
        quick("pyr_4_round" + round);
        int tries = 0;
        while (!on(() -> boss(live).isDown()) && tries++ < 6) {
            turn(live, "pyr_tunnel_0");
            if (round == 3) turn(live, "pyr_tunnel_1");
            for (int t = 0; t < 700 && on(() -> boss(live).inside() < 0 && !boss(live).isDown()); t++) {
                act(() -> me().setHealth(me().getMaxHealth()));
                if (t == 50) quick("pyr_5_fight" + round);
                waitTicks(1);
            }
            check(on(() -> boss(live).inside() >= 0), "round " + round + ": it never went in");
            quick("pyr_6_inside" + round);
            turn(live, "pyr_tunnel_0");
            if (round == 3) turn(live, "pyr_tunnel_1");
            for (int t = 0; t < 60 && !on(() -> boss(live).isDown()); t++) waitTicks(1);
        }
        check(on(() -> boss(live).isDown()), "round " + round + ": the gate never caught it");
        waitTicks(14);
        put(live, new Vec3(82, F, -56));
        waitTicks(14);
        quick("pyr_7_caught" + round);
        act(() -> Combat.api().damage(DamageEvent.of(me(), boss(live), KcIds.id("selftest"), DamageEvent.Kind.MELEE, 5000).noCrit().hitStop(0)));
        waitTicks(20);
        log("  the sphinx: round {} done after {} tries", round, tries);
    }

    private static @Nullable SphinxEntity boss(LiveSite live) {
        for (Entity e : live.level.getAllEntities()) if (e instanceof SphinxEntity boss && boss.isAlive()) return boss;
        return null;
    }

    private static void turn(LiveSite live, String gate) {
        act(() -> click(live, Pyramid.lock(gate)));
        waitTicks(9);
    }

    private static void pull(LiveSite live, String id) {
        BlockPos at = live.site.interacts.stream().filter(i -> i.id().equals(id)).map(Site.Interact::pos).findFirst().orElseThrow();
        act(() -> click(live, at));
    }

    private static void put(LiveSite live, Vec3 at) {
        act(() -> live.run.teleport(me(), live.site.world(at), 0));
        waitTicks(6);
    }

    private static void walk(LiveSite live, Vec3 at) {
        Vec3 to = live.site.world(at);
        PlaygroundSelfTest.aimAt = () -> new Vec3(to.x, me().getEyeY(), to.z);
        waitTicks(4);
        PlaygroundSelfTest.holdForward = true;
        try {
            until("a walk to " + at, 300, () -> me().position().subtract(to).horizontalDistance() < 1.2);
        } finally {
            PlaygroundSelfTest.holdForward = false;
        }
    }

    private static void look(LiveSite live, Vec3 at, boolean pictures, String name) {
        Vec3 to = live.site.world(at);
        PlaygroundSelfTest.aimAt = () -> to;
        if (!pictures) return;
        waitTicks(14);
        quick("pyr_" + name);
    }
}
