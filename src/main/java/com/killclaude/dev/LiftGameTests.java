package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.lift.Lift;
import com.killclaude.rooms.lift.LiftPath;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The sums behind the chairlifts. Whether a level has room for them is {@code LevelGameTests.levelsAreSound}; riding is {@code RunSelfTest}. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class LiftGameTests {
    private LiftGameTests() {}

    private static final String BATCH = "levels";

    /** Chairs never jump, never touch each other, and each comes past both places to get off in one round. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void chairsKeepTheirDistance(GameTestHelper helper) {
        int seen = 0;
        for (String id : Levels.ids()) {
            Site site = Levels.get(id).join();
            for (Lift lift : site.lifts) {
                seen++;
                LiftPath path = new LiftPath(lift);
                // A day in, where rounding would show.
                double start = 24000 * 1000.0;
                int stops = 0;
                for (int t = 0; t < path.period(); t++) {
                    double now = path.chairAt(0, start + t), next = path.chairAt(0, start + t + 1);
                    if (path.leaves(now, next)) stops++;
                    helper.assertTrue(path.at(now).distanceTo(path.at(next)) < LiftPath.FAST * 1.2, lift.id() + ": a chair jumps at " + path.at(now));
                    helper.assertTrue(path.at(now).distanceTo(path.at(path.chairAt(1, start + t))) > 2.4, lift.id() + ": two chairs touch at " + path.at(now));
                }
                helper.assertTrue(stops == 2, lift.id() + " puts riders down " + stops + " times a round");
                helper.assertTrue(path.points().stream().allMatch(path.bounds::contains), lift.id() + " leaves its bounds");
                KillClaude.LOGGER.info("[levels] lift {} of {}: {} blocks round, {} ticks, {} chairs", lift.id(), id, Math.round(path.length), path.period(), path.chairs);
            }
        }
        helper.assertTrue(seen > 0, "no level has a chairlift");
        helper.succeed();
    }

    /** What goes to the clients comes back the same. */
    @GameTest(template = "empty", batch = BATCH)
    public static void aLiftSurvivesTheTrip(GameTestHelper helper) {
        Lift lift = Lift.between("test", new Vec3(0.5, 60, 0.5), new Vec3(4.5, 80, -50.5), new Vec3(2.5, 74, -20.5));
        helper.assertTrue(Lift.load(lift.save()).equals(lift), "a lift changes on its way to a client");
        LiftPath path = new LiftPath(lift);
        helper.assertTrue(path.boarding(false).distanceTo(lift.low().subtract(0, Lift.ROPE, 0)) < 3 && path.landing(true).distanceTo(lift.high().subtract(0, Lift.ROPE, 0)) < 5, "the stations are elsewhere");
        helper.succeed();
    }
}
