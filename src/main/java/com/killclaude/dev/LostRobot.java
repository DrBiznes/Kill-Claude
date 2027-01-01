package com.killclaude.dev;

import static com.killclaude.dev.RunSelfTest.act;
import static com.killclaude.dev.RunSelfTest.check;
import static com.killclaude.dev.RunSelfTest.click;
import static com.killclaude.dev.RunSelfTest.log;
import static com.killclaude.dev.RunSelfTest.me;
import static com.killclaude.dev.RunSelfTest.on;
import static com.killclaude.dev.RunSelfTest.stand;
import static com.killclaude.dev.RunSelfTest.until;
import static com.killclaude.dev.RunSelfTest.waitTicks;

import com.killclaude.meta.Profiles;
import com.killclaude.ranch.Built;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.Run;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.Lost;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

/** The robot that plays runs, on a lost Subagent: looks whether there is one when there has to be, helps it, and counts what came home. */
final class LostRobot {
    private LostRobot() {}

    private static Herd before = Herd.NONE;
    private static boolean helped;
    private static int timber;

    private static Herd herd() {
        return on(() -> Profiles.get(me(), Herd.PART));
    }

    private static int timber() {
        return on(() -> Profiles.get(me(), Built.PART).timber());
    }

    /** @param picture taken of it at its task, and when it has followed to the monument */
    static void help(Run run, java.util.function.Consumer<String> picture) {
        until("whether there is a lost one", 400, () -> Lost.state() != null);
        before = herd();
        timber = timber();
        helped = false;
        Lost.State lost = on(Lost::state);
        check(lost.spot() != null || before.without() < 3, "a lost one was owed and isn't there: " + before);
        if (lost.spot() == null) {
            log("  no lost one, {} layers without before this", before.without());
            return;
        }
        LiveSite hub = run.hub();
        act(() -> stand(hub, lost.spot().feet().offset(0, 0, 2)));
        until("the lost one at " + lost.spot().id(), 100, () -> Lost.state().body() != null);
        waitTicks(20);
        act(() -> me().interactOn(Lost.state().body(), InteractionHand.MAIN_HAND));
        waitTicks(20);
        picture.accept("lost_" + lost.task().name().toLowerCase(java.util.Locale.ROOT));
        // A quest is not played, only counted as won: its own tests play it.
        if (!on(() -> Lost.winQuest(me()))) switch (lost.task()) {
            case COUNT, CASTLE, FIRES -> lost.spot().round().forEach(flower -> {
                act(() -> click(hub, flower));
                waitTicks(5);
            });
            case ECHO -> {
                until("the lost one to have sung", 200, () -> !Lost.singing());
                on(Lost::tune).forEach(note -> {
                    act(() -> click(hub, lost.spot().round().get(note)));
                    waitTicks(5);
                });
            }
            case LETTER -> act(() -> {
                stand(hub, lost.spot().letterbox().offset(1, 0, 0));
                click(hub, lost.spot().letterbox().above());
            });
            case WAIT -> {}
        }
        until("the lost one to be helped with " + lost.task(), 300, () -> Lost.state().helped());
        helped = true;
        waitTicks(100);
        act(() -> stand(hub, hub.site.monument.get(1).offset(0, -1, 5)));
        Vec3 monument = hub.site.world(Vec3.atCenterOf(hub.site.monument.get(1)));
        until("the lost one to follow to the monument", 200, () -> Lost.state().body() != null && Lost.state().body().position().distanceTo(monument) < 12 && Lost.state().helped());
        picture.accept("lost_monument");
        log("  helped the lost one at {} with {}", lost.spot().id(), lost.task());
    }

    /** The pets as they are, without what every run counts for the one that came along. */
    private static java.util.List<Herd.One> same(Herd herd) {
        return herd.all().stream().map(one -> new Herd.One(one.kind(), one.skin(), one.paint(), one.wrapped(), one.hat(), one.scarf(), one.name(), 0, 0, one.back(), 0)).toList();
    }

    /** What that changed, once the layer is won or lost. */
    static void after(boolean won) {
        Herd now = herd();
        int paid = timber() - timber;
        // One for each wool, and two for the boss.
        check(paid > (won ? 2 : 0), "branches were finished, and there is " + paid + " timber for it");
        log("  {} timber from this layer", paid);
        log("  the herd: {}", now);
        if (helped && won) {
            check(now.all().size() == before.all().size() + 1 && now.all().getLast().wrapped() && now.without() == 0, "won with a lost one, and the ranch has " + now);
        } else {
            check(same(now).equals(same(before)), "the ranch changed from " + before + " to " + now);
            check(now.without() == (helped ? 3 : Math.min(3, before.without() + 1)), "layers without one: " + before.without() + ", then " + now.without());
        }
    }
}
