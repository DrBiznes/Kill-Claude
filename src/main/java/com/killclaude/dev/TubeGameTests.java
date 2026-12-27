package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.world.tube.TubeNet;
import com.killclaude.world.tube.TubePath;
import com.killclaude.world.tube.TubePlot;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The sums behind the mail tubes, for every way through every network. Riding is {@code TubeScript}. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class TubeGameTests {
    private TubeGameTests() {}

    private static final String BATCH = "levels";

    private static List<TubeNet> nets() {
        return List.of(TubePlot.LOCAL);
    }

    /** Every stop leads to every other, without a jump, from one pad to the next, in a time nobody gets bored in. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void tubesLeadEverywhere(GameTestHelper helper) {
        for (TubeNet net : nets()) {
            int stops = net.stops().size(), longest = 0;
            for (int from = 0; from < stops; from++) for (int to : net.addresses(from)) {
                String way = net.id() + " " + net.stops().get(from).id() + " to " + net.stops().get(to).id();
                List<Integer> route = net.route(from, to);
                helper.assertTrue(route.size() > 1 && route.get(0) == from && route.get(route.size() - 1) == to, way + ": no way there");
                TubePath path = TubePath.ride(net, route);
                helper.assertTrue(path.at(0).distanceTo(net.stops().get(from).feet()) < 1.5 && path.at(path.length).distanceTo(net.stops().get(to).feet()) < 1.5, way + ": it starts or ends elsewhere");
                for (int t = 0; t < path.ticks(); t++) {
                    double gone = path.at(path.after(t)).distanceTo(path.at(path.after(t + 1)));
                    helper.assertTrue(gone <= TubePath.FAST * 1.05, way + ": jumps " + gone + " blocks at tick " + t);
                    helper.assertTrue(Math.abs(path.when(path.after(t)) - t) < 0.01, way + ": the clock doesn't turn back at tick " + t);
                }
                longest = Math.max(longest, path.ticks());
            }
            KillClaude.LOGGER.info("[levels] tubes {}: {} stops, the longest ride takes {} ticks", net.id(), stops, longest);
            helper.assertTrue(longest < 20 * 20, net.id() + ": a ride of " + longest + " ticks");
        }
        helper.succeed();
    }

    /** Getting out early changes where you end, never where you are. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void gettingOutEarlyDoesNotJump(GameTestHelper helper) {
        for (TubeNet net : nets()) {
            for (int from = 0; from < net.stops().size(); from++) for (int to : net.addresses(from)) {
                List<Integer> route = net.route(from, to);
                TubePath path = TubePath.ride(net, route);
                for (double at : IntStream.range(0, (int) path.length).asDoubleStream().toArray()) {
                    int next = path.nextStop(at);
                    if (next == route.size() - 1) continue;
                    TubePath shorter = TubePath.ride(net, route.subList(0, next + 1));
                    Vec3 there = shorter.at(shorter.after(shorter.when(at)));
                    helper.assertTrue(there.distanceTo(path.at(at)) < 0.05, net.id() + ": a rider jumps " + there.distanceTo(path.at(at)) + " blocks when getting out");
                }
            }
        }
        helper.succeed();
    }
}
