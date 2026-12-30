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
import com.killclaude.enemy.boss.StaplerEntity;
import com.killclaude.physics.page.Page;
import com.killclaude.physics.page.PageRoom;
import com.killclaude.physics.page.Puzzle;
import com.killclaude.rooms.content.fine_print.hidden.page_turner.Books;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.Vec3;

/**
 * A robot goes through The Page Turner: gradlew runRunSelfTest -Pboss=branch/page_turner. It solves the three puzzles by the solver's
 * steps, fights on the page, and turns the page while The Stapler is stuck in it. Pictures in build/room-review/boss/.
 */
final class PageTurnerRobot {
    private PageTurnerRobot() {}

    static void branch(MinecraftServer server) {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), "terraces", RunSelfTest.SEED, StartingSet.BLADE, "branch/page_turner"));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        waitTicks(60);
        Run run = RunManager.current();
        LiveSite live = on(() -> run.sites().stream().filter(s -> s.site.id.equals("page_turner")).findFirst().orElseThrow());

        solve(live, "one_leaf", new Vec3(15, 1, 9.5), new Vec3(18.5, 1, 6), 1);

        put(live, new Vec3(15, 1, -8), 90);
        Page page = page(live, "marginal");
        look(live, new Vec3(-4, 2, -16), "2_marginal");
        turn(live, page, new Vec3(7.5, 2.1, -14), -7.5);
        quick("page_2_marginal_over");
        until("the fight on the page", 100, () -> live.fighting("marginal"));
        slay("marginal gains", run, live, () -> live.isCleared("marginal"));

        solve(live, "long_way", new Vec3(15, 1, -30.5), new Vec3(18.5, 1, -34), 3);
        put(live, new Vec3(21.5, 1, -44.5), -90);
        look(live, new Vec3(32, 2, -46), "4_nook");
        solve(live, "two_parcels", new Vec3(15, 1, -54.5), new Vec3(-18.5, 1, -58), 5);

        // The boss: it bites after the robot, on the leaf, and then the robot turns the page from the rim.
        put(live, new Vec3(-13.5, 1, -74.5), -90);
        until("The Stapler", 400, () -> live.fighting("boss"));
        page = page(live, "boss");
        Page book = page;
        until("its first look round", 400, () -> RunSelfTest.enemies(live.level).stream().anyMatch(e -> e instanceof StaplerEntity s && !s.entering()));
        StaplerEntity stapler = on(() -> RunSelfTest.enemies(live.level).stream().filter(e -> e instanceof StaplerEntity).map(e -> (StaplerEntity) e).findFirst().orElse(null));
        check(stapler != null, "no Stapler in its book");
        if (stapler != null) {
            put(live, new Vec3(9.5, 2.1, -80.5), 90);
            PlaygroundSelfTest.aimAt = stapler::position;
            waitTicks(20);
            quick("page_6_boss");
            for (int i = 0; i < 400 && !on(stapler::stuck); i++) {
                act(() -> {
                    if (me().getHealth() < 12) me().setHealth(20);
                    // Always on the leaf, away from where it is now.
                    if (stapler.position().distanceTo(me().position()) < 3) live.run.teleport(me(), live.site.world(new Vec3(9.5, 2.1, me().getZ() - live.site.origin.getZ() > -83 ? -90.5 : -76.5)), 90);
                });
                waitTicks(2);
            }
            check(on(stapler::stuck), "it never got stuck in the leaf");
            quick("page_6_boss_stuck");
            double from = on(() -> stapler.getX() - live.site.origin.getX());
            put(live, new Vec3(15, 1, -72.5), 90);
            check(on(() -> book.turn(live.level)), "the page did not turn while it was stuck");
            waitTicks(34);
            quick("page_6_boss_flies");
            until("The Stapler on its back", 120, stapler::isDown);
            double to = on(() -> stapler.getX() - live.site.origin.getX());
            check(Math.abs(from + to) < 0.6, "it flew from " + from + " and came down at " + to);
            waitTicks(8);
            quick("page_6_boss_down");
            check(on(() -> !book.turn(live.level)) || on(() -> !book.lies()), "the page can be turned without a rest");
        }
        // In the later rounds it leaves staples and turns the page itself.
        round(live, run, stapler, 2);
        round(live, run, stapler, 3);
        slay("The Stapler", run, live, () -> live.isCleared("boss"));
        put(live, new Vec3(27.5, 1, -82.5), -90);
        look(live, new Vec3(36, 2, -83), "7_wool");
        act(RunManager::quit);
        waitTicks(20);
        PlaygroundSelfTest.aimAt = null;
        log("  page turner: every book read");
    }

    /** Loses it one round, then lets it do what it does in the next for a while, with the robot on the leaf. */
    private static void round(LiveSite live, Run run, StaplerEntity stapler, int round) {
        if (stapler == null) return;
        slay("round " + (round - 1), run, live, () -> stapler.round() == round);
        put(live, new Vec3(9.5, 2.1, -88.5), 90);
        Page book = page(live, "boss");
        boolean over = on(book::over), turned = false;
        for (int i = 0; i < 300; i++) {
            act(() -> me().setHealth(20));
            waitTicks(2);
            turned |= on(book::over) != over;
            if (i == 140) quick("page_6_boss_round_" + round);
        }
        check(turned == (round == 3), "in round " + round + " the page " + (turned ? "turned by itself" : "never turned by itself"));
        Vec3 at = on(() -> stapler.position().subtract(Vec3.atLowerCornerOf(live.site.origin)));
        check(Math.abs(at.x) < 15 && at.y < 25 && at.z < -68 && at.z > -98, "The Stapler left its book: " + at);
    }

    private static Page page(LiveSite live, String id) {
        until("the book " + id, 200, () -> Books.of(live).page(id) != null && Books.of(live).page(id).lies());
        return on(() -> Books.of(live).page(id));
    }

    /** The robot stands here, the page turns, and it comes down at this x. */
    private static void turn(LiveSite live, Page page, Vec3 at, double x) {
        put(live, at, 90);
        check(on(() -> page.turn(live.level)), "the page did not turn");
        waitTicks(5);
        until("the page to lie", 200, page::lies);
        double now = on(() -> me().getX() - live.site.origin.getX());
        check(Math.abs(now - x) < 1.2, "thrown from x " + at.x + " the robot came down at " + now);
    }

    private static void solve(LiveSite live, String id, Vec3 in, Vec3 out, int number) {
        put(live, in, 90);
        page(live, id);
        PageRoom room = on(() -> Books.of(live).room(id));
        until("the pop-ups", 100, room::still);
        waitTicks(30);
        look(live, new Vec3(-4, 1, in.z - 5), number + "_" + id);
        for (int i = 0; ; i++) {
            List<Puzzle.Step> way = on(() -> room.puzzle().solve(room.state(), room.spot(me().position())));
            check(way != null, id + ": no way on from step " + i);
            if (way == null || way.isEmpty()) break;
            if (i > 24) throw new RunSelfTest.Failed(id + " is still not solved after 24 steps");
            Puzzle.Step step = way.getFirst();
            if (step.kind() == Puzzle.Kind.SHOVE) {
                Vec3 at = on(() -> room.feet(new Puzzle.Spot(step.at().side(), step.at().out() - step.out(), step.at().along() - step.along())));
                act(() -> live.run.teleport(me(), at.add(0, 0.1, 0), 0));
                waitTicks(6);
                act(() -> room.shove(me(), step.at()));
            } else {
                Vec3 at = on(() -> room.feet(step.at()));
                act(() -> live.run.teleport(me(), at.add(0, 0.1, 0), 0));
                waitTicks(6);
                check(on(() -> room.page().turn(live.level)), id + ": the page did not turn at step " + i);
            }
            waitTicks(5);
            until(id + " to lie still", 200, room::still);
        }
        until("the golden door of " + id, 60, room::open);
        quick("page_" + number + "_" + id + "_open");
        check(on(room::off) < 0.3, id + ": a parcel is " + on(room::off) + " off its cell: " + on(room::where));
        put(live, out, 90);
        until("the robot to have left " + id, 60, () -> live.facts().has("page", id));
        log("  {} solved", id);
    }

    private static void put(LiveSite live, Vec3 local, float yaw) {
        act(() -> live.run.teleport(me(), live.site.world(local), yaw));
        waitTicks(6);
    }

    private static void look(LiveSite live, Vec3 local, String name) {
        PlaygroundSelfTest.aimAt = () -> live.site.world(local);
        waitTicks(25);
        quick("page_" + name);
    }
}
