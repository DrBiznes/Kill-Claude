package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.turtle.Crawl;
import com.killclaude.physics.turtle.Turtle;
import com.killclaude.physics.turtle.TurtlePlot;
import com.killclaude.physics.turtle.TurtleShape;
import com.killclaude.physics.turtle.TurtleTuning;
import com.killclaude.physics.yacht.Rut;
import com.killclaude.playground.Plot;
import com.killclaude.rooms.chest.ChestBlock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The sand turtle: its numbers without a world, then the real one on the playground's ground, with stand-ins on its back. A robot rides it: {@code TurtleScript}. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class TurtleGameTests {
    private TurtleGameTests() {}

    private static final double DT = 1 / 60.0;
    private static final String OWNER = "test/turtle";
    /** Far from where the other tests of bodies are. */
    private static final BlockPos AT = new BlockPos(608, 60, 608);

    /** Round and round: a rest at every stop, never faster than it may, and to a bell without stopping on the way. */
    @GameTest(template = "empty")
    public static void turtleCrawls(GameTestHelper helper) {
        Rut way = TurtlePlot.way(new Plot(BlockPos.ZERO, new TurtlePlot().ground()));
        Crawl crawl = new Crawl(way);
        double fastest = 0, moving = 0, gone = 0, rested = 0;
        List<Integer> stops = new ArrayList<>();
        for (double t = 0; t < 200 && stops.size() < 5; t += DT) {
            double from = crawl.along();
            crawl.step(DT);
            double step = way.ahead(from, crawl.along());
            check(helper, step < TurtleTuning.PEAK * DT * 1.01, "it jumps " + step + " blocks at " + from);
            gone += step;
            fastest = Math.max(fastest, crawl.speed());
            boolean rests = false;
            for (int i = 0; i < way.landings(); i++) {
                if (!crawl.restsAt(i)) continue;
                rests = true;
                if (stops.isEmpty() || stops.getLast() != i) stops.add(i);
            }
            if (rests) rested += DT;
            else moving += DT;
        }
        KillClaude.LOGGER.info("[turtle] way {} long; stops {}, {} blocks in {} s under way and {} s of rest: {} blocks a second, at most {}", way.length(), stops, gone, moving, rested, gone / moving, fastest);
        check(helper, stops.equals(List.of(0, 1, 0, 1, 0)), "it rests at " + stops);
        check(helper, gone / moving > 5 && gone / moving < 6.5, "it makes " + gone / moving + " blocks a second");
        // Out of its rest at the first stop, past the second, back to the first.
        check(helper, crawl.call(0) == Crawl.Answer.HERE, "it doesn't know it is at the first stop");
        for (double t = 0; t < 12; t += DT) crawl.step(DT);
        check(helper, crawl.call(0) == Crawl.Answer.COMES && crawl.call(1) == Crawl.Answer.BUSY && crawl.call(0) == Crawl.Answer.COMES, "it listens to the wrong bell");
        double t = 0;
        for (; t < 90 && !crawl.restsAt(0); t += DT) {
            crawl.step(DT);
            check(helper, !crawl.restsAt(1), "called to the first stop, it rests at the second");
        }
        check(helper, crawl.restsAt(0) && !crawl.called(), "it never came to the bell");
        KillClaude.LOGGER.info("[turtle] called from {} s past the first stop, it was back there after {} s", 12 - TurtleTuning.REST, t);
        helper.succeed();
    }

    /** The hill hides it and can be walked over; waking makes its bodies and leaves no sand hanging; a lap with four on its back; and all of it is gone again. */
    @GameTest(template = "empty", batch = "sable_turtle", timeoutTicks = 3000)
    public static void turtleWakesAndGoesRound(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3i size = new TurtlePlot().ground();
        Plot plot = new Plot(AT, size);
        load(level, true);
        // An earlier run that was cut short leaves its hill in this world.
        for (BlockPos p : BlockPos.betweenClosed(AT, AT.offset(size.getX() - 1, size.getY() - 1, size.getZ() - 1))) if (!level.getBlockState(p).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 18);
        TurtlePlot.land(level, plot);
        Rut way = TurtlePlot.way(plot);
        List<String> hits = Turtle.inTheWay(level, way);
        check(helper, hits.isEmpty(), "in its way: " + hits);
        Turtle turtle = TurtlePlot.lay(level, plot, OWNER, new Turtle.Keeper() {});
        hill(helper, level, turtle);
        check(helper, PhysicsRegistry.count(level, OWNER) == 0, "the hill has bodies");

        List<ArmorStand> riders = new ArrayList<>();
        for (int[] at : new int[][] {{-2, -3}, {2, -3}, {-2, -1}, {2, -1}}) {
            ArmorStand rider = new ArmorStand(level, turtle.bed().x + at[0], turtle.bed().y + Turtle.dune(at[0], at[1]), turtle.bed().z + at[1]);
            level.addFreshEntity(rider);
            riders.add(rider);
        }
        Vec3[] stood = new Vec3[riders.size()];
        double[] slid = new double[1], tilt = new double[1], fastest = new double[1];
        List<Integer> stops = new ArrayList<>();
        int[] ticks = new int[1];
        boolean[] done = new boolean[1];
        TestKit.eachTick(helper, () -> {
            if (done[0]) return;
            ticks[0]++;
            // And its bodies, which come back a while after their chunks do.
            SableBridge.removeStrays(level, Turtle.name(OWNER), java.util.Set.copyOf(PhysicsRegistry.bodies(level, OWNER)));
            if (ticks[0] < 40) return;
            // Twice, as two people might.
            if (ticks[0] < 42) turtle.wake(level);
            if (!turtle.crawls()) {
                check(helper, ticks[0] < 240, "it hasn't got up after 200 ticks");
                return;
            }
            if (stood[0] == null) {
                check(helper, PhysicsRegistry.count(level, OWNER) == 5, "a shell and four flippers, but there are " + PhysicsRegistry.count(level, OWNER) + " bodies");
                List<String> litter = turtle.litter(level);
                KillClaude.LOGGER.info("[turtle] up after {} ticks, out of place: {}", ticks[0], litter);
                check(helper, litter.isEmpty(), litter + " blocks of the hill are still there, or missing from the ground");
                check(helper, level.getBlockState(turtle.chest()).getBlock() instanceof ChestBlock, "its chest is " + level.getBlockState(turtle.chest()));
                for (int i = 0; i < stood.length; i++) stood[i] = turtle.on(level, riders.get(i).position());
                KillClaude.LOGGER.info("[turtle] stand-ins at {}", List.of(stood));
            }
            for (int i = 0; i < stood.length; i++) {
                Vec3 now = turtle.on(level, riders.get(i).position());
                slid[0] = Math.max(slid[0], now.subtract(stood[i]).horizontalDistance());
                check(helper, riders.get(i).isAlive() && now.y > TurtleShape.TOP - 0.6 && now.y < TurtleShape.TOP + 1.5, "stand-in " + i + " is at " + now + " after " + ticks[0] + " ticks, " + turtle.crawl().along() + " along");
            }
            tilt[0] = Math.max(tilt[0], SableBridge.tilt(level, turtle.body()));
            fastest[0] = Math.max(fastest[0], SableBridge.velocity(level, turtle.body()).horizontalDistance());
            for (int i = 0; i < way.landings(); i++) if (turtle.crawl().restsAt(i) && (stops.isEmpty() || stops.getLast() != i)) {
                stops.add(i);
                Vec3 off = turtle.point(level, Vec3.ZERO).subtract(way.at(way.landing(i)));
                KillClaude.LOGGER.info("[turtle] at stop {} after {} ticks, {} from its middle", i, ticks[0], off);
                check(helper, off.horizontalDistance() < 0.5, "at stop " + i + " it lies " + off + " off");
            }
            check(helper, ticks[0] < 2500, "no lap after 2500 ticks: " + stops);
            if (stops.size() < 3) return;
            done[0] = true;
            KillClaude.LOGGER.info("[turtle] a lap: stops {}, body at most {} blocks a second and {} degrees, stand-ins slid at most {}", stops, fastest[0], Math.toDegrees(tilt[0]), slid[0]);
            check(helper, slid[0] < 0.5, "a stand-in slid " + slid[0] + " blocks");
            // Back to a hill from the middle of a ride, then away with it.
            riders.forEach(ArmorStand::discard);
            Turtle again = TurtlePlot.lay(level, plot, OWNER, new Turtle.Keeper() {});
            int left = PhysicsRegistry.count(level, OWNER);
            hill(helper, level, again);
            again.remove(level);
            List<String> litter = again.litter(level);
            load(level, false);
            check(helper, left == 0 && litter.isEmpty(), left + " bodies and " + litter + " blocks are left behind");
            helper.succeed();
        });
    }

    /** Sand over all of it, a cross on top, and no step higher than one. */
    private static void hill(GameTestHelper helper, ServerLevel level, Turtle turtle) {
        BlockPos bed = BlockPos.containing(turtle.bed());
        int crosses = 0;
        for (int x = -14; x <= 14; x++) for (int z = -15; z <= 19; z++) {
            int high = Turtle.dune(x, z);
            check(helper, Math.abs(high - Turtle.dune(x + 1, z)) <= 1 && Math.abs(high - Turtle.dune(x, z + 1)) <= 1, "a step of more than one at " + x + " " + z);
            BlockPos top = bed.offset(x, high - 1, z);
            BlockState state = level.getBlockState(top);
            if (state.is(Blocks.RED_TERRACOTTA)) crosses++;
            boolean covered = state.is(Blocks.SAND) || state.is(Blocks.RED_TERRACOTTA) || state.is(Blocks.SANDSTONE);
            // At its foot there is only the ground, which may be a little lower.
            check(helper, covered || high <= 3, "the hill shows " + state + " at " + x + " " + z);
        }
        check(helper, crosses == 9, "the cross is " + crosses + " blocks");
        check(helper, level.getBlockState(BlockPos.containing(turtle.cross()).below()).is(Blocks.RED_TERRACOTTA), "the cross isn't where you are put");
    }

    /** The whole plot, for as long as it is needed: the test server ticks faster than chunks are made. */
    private static void load(ServerLevel level, boolean on) {
        Vec3i size = new TurtlePlot().ground();
        int x0 = AT.getX() >> 4, z0 = AT.getZ() >> 4, x1 = AT.getX() + size.getX() >> 4, z1 = AT.getZ() + size.getZ() >> 4;
        if (on) for (int x = x0 - 2; x <= x1 + 2; x++) for (int z = z0 - 2; z <= z1 + 2; z++) level.getChunk(x, z);
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) level.setChunkForced(x, z, on);
    }
}
