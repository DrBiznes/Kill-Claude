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
import com.killclaude.rooms.content.fine_print.built.paper_dragon.Breath;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.Vec3;

/**
 * A robot goes up The Paper Dragon: gradlew runRunSelfTest -Pboss=branch/paper_dragon. It stands in the gust and behind a fold, rides a
 * fold up to each bellows, and fights where there is a fight. Pictures in build/room-review/boss/.
 */
final class DragonRobot {
    private DragonRobot() {}

    static void branch(MinecraftServer server) {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), "terraces", RunSelfTest.SEED, StartingSet.BLADE, "branch/paper_dragon"));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        waitTicks(60);
        Run run = RunManager.current();
        LiveSite live = on(() -> run.sites().stream().filter(s -> s.site.id.equals("paper_dragon")).findFirst().orElseThrow());
        Breath breath = on(() -> Breath.of(live));

        // The tail: in the open the gust hurts and throws back, behind a fold it does neither.
        put(live, new Vec3(-12.5, 1, 28.5), -90);
        look(live, new Vec3(10, 2, 28.5), "1_tail_in");
        phase(breath, Breath.IN + 5);
        quick("dragon_1_tail_warned");
        phase(breath, Breath.IN + Breath.HELD + 12);
        quick("dragon_1_tail_out");
        // A new breath: this one may have hit the robot already, and it hits once.
        phase(breath, 20);
        put(live, new Vec3(6.5, 1, 30.5), -90);
        // The robot is healed every tick, or it would never see the gust hurt.
        RunSelfTest.immortal = false;
        act(() -> me().setHealth(20));
        float before = on(() -> me().getHealth());
        float open = lowest(breath, Breath.CYCLE - 30);
        check(open < before, "the gust did nothing to somebody in the open: " + before + " to " + open);
        check(on(() -> me().getX() - live.site.origin.getX()) < 5.5, "the gust did not throw the robot back");
        // Behind the first fold, clear of its gap.
        phase(breath, 20);
        put(live, new Vec3(-10.5, 1, 26.5), -90);
        float safe = on(() -> me().getHealth());
        check(lowest(breath, Breath.CYCLE - 30) >= safe, "the gust reached the robot behind a fold");
        RunSelfTest.immortal = true;
        quick("dragon_1_tail_sheltered");

        // The ribs.
        phase(breath, 10);
        put(live, new Vec3(28.5, 1, 14.5), 180);
        look(live, new Vec3(30, 3, -10), "2_ribs");
        phase(breath, Breath.IN + Breath.HELD + 14);
        quick("dragon_2_ribs_out");
        slay("the ribs", run, live, () -> live.isCleared("ribs"));

        // The heart: on each crease as it rises, and up onto its bellows.
        phase(breath, 10);
        put(live, new Vec3(12.5, 1, -29.5), 90);
        look(live, new Vec3(0, 8, -35), "3_heart");
        bellows(live, breath, "heart_1", new Vec3(7.5, 1, -45.5), new Vec3(7.5, 5, -46.5), 0);
        quick("dragon_3_bellows");
        bellows(live, breath, "heart_2", new Vec3(0.5, 1, -24.5), new Vec3(0.5, 5, -22.5), 0);
        bellows(live, breath, "heart_3", new Vec3(-6.5, 1, -45.5), new Vec3(-6.5, 5, -46.5), 2);
        until("the heart's door", 100, () -> live.facts().has("bellows", "heart_3"));
        waitTicks(30);
        look(live, new Vec3(0, 8, -35), "3_heart_lit");

        // The belly.
        phase(breath, 10);
        put(live, new Vec3(-27.5, 1, -14.5), 0);
        look(live, new Vec3(-30, 3, 10), "4_belly");
        phase(breath, Breath.IN + Breath.HELD + 14);
        quick("dragon_4_belly_out");
        slay("the belly", run, live, () -> live.isCleared("belly"));

        put(live, new Vec3(-27.5, 1, 30.5), -135);
        look(live, new Vec3(-20, 2, 20), "5_last_rib");
        put(live, new Vec3(-12.5, 1, 12.5), -135);
        look(live, new Vec3(0, 5, -14), "6_court");
        // The boss: behind the fold before its nose, its own breath comes back at it.
        put(live, new Vec3(0.5, 1, -6.5), 180);
        until("The Paper Dragon", 300, () -> live.fighting("boss"));
        PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(0.5, 4, -14));
        com.killclaude.enemy.boss.PaperDragonEntity dragon = on(() -> RunSelfTest.enemies(live.level).stream()
                .filter(e -> e instanceof com.killclaude.enemy.boss.PaperDragonEntity).map(e -> (com.killclaude.enemy.boss.PaperDragonEntity) e).findFirst().orElse(null));
        check(dragon != null, "no Paper Dragon in its court");
        if (dragon != null) {
            put(live, new Vec3(-10.5, 1, 4.5), -150);
            PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(0.5, 4, -16));
            waitTicks(20);
            quick("dragon_6_boss");
            put(live, new Vec3(0.5, 1, -6.5), 180);
            PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(0.5, 3, -14));
            boolean shot = false;
            for (int i = 0; i < 450 && !on(dragon::isDown); i++) {
                act(() -> {
                    if (me().getHealth() < 12) me().setHealth(20);
                });
                if (!shot && on(dragon::breathing)) {
                    // Its snaps have pushed the robot about.
                    put(live, new Vec3(0.5, 1, -6.5), 180);
                    waitTicks(22);
                    quick("dragon_6_boss_breath");
                    shot = true;
                }
                waitTicks(2);
            }
            check(on(dragon::isDown), "the robot stood behind the fold and the breath never came back");
            put(live, new Vec3(-8.5, 1, -4.5), -120);
            PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(0.5, 4, -15));
            waitTicks(12);
            quick("dragon_6_boss_open");
            // All of it, from the far side, with its head turned.
            put(live, new Vec3(12.5, 1, 9.5), 150);
            PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(0.5, 6, -18));
            waitTicks(130);
            quick("dragon_6_boss_whole");
        }
        slay("The Paper Dragon", run, live, () -> live.isCleared("boss"));
        put(live, new Vec3(12.5, 1, 12.5), -45);
        look(live, new Vec3(17.5, 2, 17.5), "7_wool");
        act(RunManager::quit);
        waitTicks(20);
        PlaygroundSelfTest.aimAt = null;
        log("  paper dragon: up the whole dragon");
    }

    /** Stands on a crease until it has carried the robot up, then steps onto the bellows beside it. */
    private static void bellows(LiveSite live, Breath breath, String id, Vec3 crease, Vec3 ledge, int when) {
        phase(breath, Breath.IN - 10);
        if (when != 0) while (Math.floorMod(on(breath::count), 2) != when - 1) {
            waitTicks(20);
            phase(breath, Breath.IN - 10);
        }
        put(live, crease, 0);
        phase(breath, Breath.IN + Breath.HELD + 8);
        double up = on(() -> me().getY() - live.site.origin.getY());
        check(up > 3.9, id + ": the fold did not carry the robot up, it is at " + up);
        put(live, ledge, 0);
        until(id, 60, () -> live.facts().has("bellows", id));
        phase(breath, 5);
    }

    /** The least health the robot has on the way to that moment of the breath: it heals fast. */
    private static float lowest(Breath breath, int at) {
        float[] least = {on(() -> me().getHealth())};
        until("the breath to get to " + at, Breath.CYCLE + 20, () -> {
            least[0] = Math.min(least[0], me().getHealth());
            return breath.phase() == at;
        });
        return least[0];
    }

    private static void phase(Breath breath, int at) {
        until("the breath to get to " + at, Breath.CYCLE + 20, () -> breath.phase() == at);
    }

    private static void put(LiveSite live, Vec3 local, float yaw) {
        act(() -> live.run.teleport(me(), live.site.world(local), yaw));
        waitTicks(6);
    }

    private static void look(LiveSite live, Vec3 local, String name) {
        PlaygroundSelfTest.aimAt = () -> live.site.world(local);
        waitTicks(25);
        quick("dragon_" + name);
    }
}
