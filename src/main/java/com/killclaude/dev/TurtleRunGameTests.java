package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.turtle.Crawl;
import com.killclaude.physics.turtle.Turtle;
import com.killclaude.physics.turtle.TurtleShape;
import com.killclaude.physics.yacht.Rut;
import com.killclaude.rooms.chest.ChestBlock;
import com.killclaude.rooms.chest.Chests;
import com.killclaude.rooms.content.sandbox.Sandbox;
import com.killclaude.rooms.content.sandbox.Seat;
import com.killclaude.rooms.content.sandbox.TurtleRun;
import com.killclaude.rooms.content.sandbox.TurtleWay;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Reachable;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.SiteStamper;
import com.killclaude.run.Locator;
import com.killclaude.run.TestRun;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The sand turtle in The Sandbox: the real level with a run in it, but for its branches. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class TurtleRunGameTests {
    private TurtleRunGameTests() {}

    private static final String BRANCH = "load_test";

    /** Its way can be crawled: level and straight at its bed, gentle slopes, and no bend that its own length doesn't fit into. */
    @GameTest(template = "empty")
    public static void turtleWayCanBeCrawled(GameTestHelper helper) {
        Rut way = TurtleWay.WAY;
        double steep = 0, bend = 0, uneven = 0;
        for (double s = 0; s < way.length(); s += 0.5) {
            steep = Math.max(steep, Math.abs(way.slope(s)));
            bend = Math.max(bend, Math.abs(way.bend(s)));
        }
        double bed = way.landing(TurtleWay.BED);
        for (int i = 0; i < way.landings(); i++) for (double off = -12; off <= 12; off += 0.5) uneven = Math.max(uneven, Math.abs(way.at(way.landing(i) + off).y - way.at(way.landing(i)).y));
        KillClaude.LOGGER.info("[turtle] in The Sandbox: {} long, stops at {}, steepest {}, tightest bend {} blocks", way.length(), java.util.stream.IntStream.range(0, way.landings()).mapToObj(way::landing).toList(), steep, 1 / bend);
        check(helper, TurtleWay.BED == 0 && bed == 0, "its way doesn't start at its bed");
        check(helper, steep < 0.2, "its way is too steep: " + steep);
        check(helper, 1 / bend > 22, "a bend has a radius of only " + 1 / bend);
        check(helper, uneven < 0.3, "a stop is " + uneven + " uneven");
        helper.succeed();
    }

    /**
     * The seat is for those the turtle brings: with no ride nobody jumps onto it from the sand. It lies on a dune, with sand under all of
     * it. The zipline from its tower passes well over the turtle's back.
     */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void turtleIsTheWayToTheSeat(GameTestHelper helper) {
        Site site = Levels.get("sandbox").join();
        BlockPos start = BlockPos.containing(site.arrivals.get("in").pos());
        Reachable without = new Reachable(site, Reachable.FASTEST, false).flood(start);
        // Over the frame's top there is a way, by the giant grass at the east boards: a climb for whoever looks for one. Nothing else.
        for (BlockPos at : BlockPos.betweenClosed(new BlockPos(100, Seat.TOP + 1, -146), new BlockPos(146, Seat.TOP + 1, -100))) {
            if (!Seat.holds(at.getX(), at.getZ()) || !without.reached(at)) continue;
            String way = without.bigJumps(at);
            KillClaude.LOGGER.info("[turtle] onto the seat without it: {}", way);
            check(helper, way.contains(", 83, "), "somebody gets on the seat at " + at.toShortString() + " without the turtle, and not over the frame, by " + way);
            break;
        }
        // The dune it lies on stays three under its top all round: a plain jump or two is not enough, and the board has sand under all of it.
        List<String> high = new java.util.ArrayList<>(), bare = new java.util.ArrayList<>();
        for (int x = 90; x <= Sandbox.FRAME; x++) for (int z = -Sandbox.FRAME; z <= -90; z++) {
            int top = site.sculpt.top(x, z, Seat.TOP - 1, 40);
            if (!Seat.holds(x, z)) {
                if (Seat.depth(x, z) > -4 && top > Seat.TOP - 3) high.add(x + "," + top + "," + z);
            } else if (top < Sandbox.BEACH + 9) {
                bare.add(x + "," + top + "," + z);
            }
        }
        check(helper, high.isEmpty(), high.size() + " places are high enough to get up from: " + high.stream().limit(8).toList());
        check(helper, bare.isEmpty(), "the seat has nothing under it in " + bare.size() + " places: " + bare.stream().limit(8).toList());
        // The line, over the turtle's way.
        double lowest = 100;
        for (Site.Zip zip : site.zips) {
            if (zip.handle().getY() < Seat.TOP + 8 || zip.handle().getX() < 100) continue;
            for (double d = zip.t0(); d <= zip.t1(); d += 0.002) {
                Vec3 feet = zip.feet(d);
                for (double s = 0; s < TurtleWay.WAY.length(); s += 0.5) {
                    Vec3 on = TurtleWay.WAY.at(s);
                    if (Math.hypot(feet.x - on.x, feet.z - on.z) <= 9.5) lowest = Math.min(lowest, feet.y - on.y);
                }
            }
        }
        KillClaude.LOGGER.info("[turtle] the line from the seat passes {} over the sand at the lowest, by the feet", lowest);
        // Its back is 5.2 up, and somebody standing on it 7.
        check(helper, lowest > 6 && lowest < 100, "whoever rides the line comes " + lowest + " over the sand by the turtle");
        helper.succeed();
    }

    /** From the hill to the end of the run, with a save in the middle: {@link Course}. */
    @GameTest(template = "empty", batch = "sandbox_turtle", timeoutTicks = 9000)
    public static void turtleInARun(GameTestHelper helper) {
        Course course = new Course(helper);
        TestKit.eachTick(helper, course::tick);
    }

    /** One step after the other, each as soon as the last is done. */
    private static final class Course {
        private final GameTestHelper helper;
        private final ServerLevel level;
        private final Site site = Levels.get("sandbox").join();
        private final Rut way = TurtleWay.WAY.moved(Vec3.atLowerCornerOf(site.origin));
        private final Path save;
        private final ServerPlayer ann, ben;
        private TestRun run;
        private LiveSite hub;
        private int step, ticks;
        private String found;

        Course(GameTestHelper helper) {
            this.helper = helper;
            level = helper.getLevel();
            try {
                save = Files.createTempDirectory("kc_turtle").resolve("run.dat");
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            new SiteStamper(level, site).work(Long.MAX_VALUE / 2);
            load(true);
            run = TestRun.begin(level, "sandbox", site, Map.of("door_north", BRANCH), save);
            hub = run.run.hub();
            hub.skip("ambush");
            ann = TestKit.fakePlayer(level);
            ben = TestKit.fakePlayer(level);
            check(helper, run.join(ann) && run.join(ben), "nobody gets in");
        }

        /** All along its way, for as long as it is needed: the test server ticks faster than chunks are made. */
        private void load(boolean on) {
            Vec3 min = way.at(0), max = min;
            for (double s = 0; s < way.length(); s += 4) {
                Vec3 at = way.at(s);
                min = new Vec3(Math.min(min.x, at.x), 0, Math.min(min.z, at.z));
                max = new Vec3(Math.max(max.x, at.x), 0, Math.max(max.z, at.z));
            }
            int x0 = (int) min.x - 40 >> 4, z0 = (int) min.z - 40 >> 4, x1 = (int) max.x + 40 >> 4, z1 = (int) max.z + 40 >> 4;
            if (on) for (int x = x0 - 2; x <= x1 + 2; x++) for (int z = z0 - 2; z <= z1 + 2; z++) level.getChunk(x, z);
            for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) level.setChunkForced(x, z, on);
        }

        private int bodies() {
            return PhysicsRegistry.count(level, TurtleRun.OWNER);
        }

        private Turtle turtle() {
            return TurtleRun.turtle(hub);
        }

        private Chests.Spot chest() {
            return hub.loot().chests().spot("big_chest");
        }

        private List<Locator.Mark> marks() {
            return run.run.goals(ann).stream().filter(m -> m.kind() == Locator.Kind.CHEST).toList();
        }

        private void next() {
            step++;
            ticks = 0;
        }

        /** The level with nothing where the board in the corner is. */
        private BlockGetter withoutSeat(ServerLevel level) {
            return new BlockGetter() {
                @Override
                public BlockEntity getBlockEntity(BlockPos pos) {
                    return level.getBlockEntity(pos);
                }

                @Override
                public BlockState getBlockState(BlockPos pos) {
                    BlockPos own = pos.subtract(site.origin);
                    return Seat.holds(own.getX(), own.getZ()) && own.getY() >= Seat.TOP - 2 ? Blocks.AIR.defaultBlockState() : level.getBlockState(pos);
                }

                @Override
                public FluidState getFluidState(BlockPos pos) {
                    return getBlockState(pos).getFluidState();
                }

                @Override
                public int getHeight() {
                    return level.getHeight();
                }

                @Override
                public int getMinBuildHeight() {
                    return level.getMinBuildHeight();
                }
            };
        }

        /** Whether its bed is as it was built, with the hill on it. */
        private List<String> changed() {
            BlockPos bed = BlockPos.containing(TurtleWay.WAY.at(0));
            return new SiteStamper(level, site).differences().entrySet().stream().filter(e -> e.getKey().closerThan(bed, 24)).map(e -> e.getKey().toShortString() + " " + e.getValue() + " for " + site.authored(e.getKey())).limit(8).toList();
        }

        void tick() {
            if (step > 8) return;
            hub.tick();
            ticks++;
            // A whole lap at its mean of some 5.5 blocks a second with four rests is under 2,300 ticks.
            check(helper, ticks < 3200, "stuck at step " + step + ", the turtle is " + (turtle() == null ? "gone" : "at " + turtle().crawl().along()));
            switch (step) {
                case 0 -> asleep();
                case 1 -> wakes();
                case 2 -> rides();
                case 3 -> comesBack();
                case 4 -> left();
                case 5 -> again();
                case 6 -> finale();
                case 7 -> over();
                default -> {}
            }
        }

        private void asleep() {
            if (ticks < 20) return;
            check(helper, turtle() != null && turtle().sleeps() && bodies() == 0, "it isn't a hill at the start");
            check(helper, hub.loot().bigChest() == null && chest() == null && marks().isEmpty(), "the big chest can be found before the first wool");
            check(helper, level.getBlockState(site.world(site.bigChest).below()).is(Blocks.RED_TERRACOTTA), "there is no cross where the chest is");
            check(helper, changed().isEmpty(), "the hill isn't as it was built: " + changed());
            run.hold(BRANCH);
            run.run.placeWool(hub, 0, ann);
            check(helper, run.run.woolsPlaced() == 1, "the wool isn't in");
            check(helper, !turtle().sleeps() && !turtle().crawls(), "the first wool doesn't wake it");
            next();
        }

        private void wakes() {
            if (!turtle().crawls()) return;
            KillClaude.LOGGER.info("[turtle] in a run: up {} ticks after the wool", ticks);
            check(helper, bodies() == 5, bodies() + " bodies");
            check(helper, turtle().litter(level).isEmpty(), "of the hill is left: " + turtle().litter(level));
            // The board in the corner stands close beside it on purpose: that is asked of its whole body instead.
            List<String> hits = Turtle.inTheWay(withoutSeat(level), way);
            check(helper, hits.isEmpty(), "in its way: " + hits);
            double seat = way.landing(TurtleWay.SEAT);
            List<String> brushes = Turtle.brushes(level, way, seat - 50, seat + 50);
            check(helper, brushes.isEmpty(), "it touches by the seat: " + brushes);
            check(helper, chest() != null && chest().pos().equals(turtle().chest()) && level.getBlockState(chest().pos()).getBlock() instanceof ChestBlock, "the big chest isn't on its back");
            check(helper, level.getBlockState(chest().pos()).getValue(ChestBlock.FACING) == chest().facing(), "the chest faces another way than it opens");
            Vec3 there = turtle().point(level, Vec3.atLowerCornerOf(TurtleShape.CHEST).add(0, 0.5, 0));
            check(helper, hub.loot().bigChest().distanceTo(there) < 0.1, "the chest is at " + hub.loot().bigChest() + " and not at " + there);
            check(helper, marks().size() == 1 && marks().getFirst().pos().distanceTo(there) < 0.1, "the locator leads to " + marks());
            hub.loot().chests().use(ben, chest());
            check(helper, run.run.bigChestOpen(), "the big chest doesn't open");
            for (ServerPlayer player : List.of(ann, ben)) check(helper, !hub.loot().chests().left(chest(), player.getUUID()).isEmpty(), "the big chest has nothing for one of them");
            found = hub.loot().chests().left(chest(), ann.getUUID()).toString();
            next();
        }

        /** Nobody's own game moves them here, so they are put on its back again and again. */
        private void rides() {
            check(helper, turtle() != null && bodies() == 5, "it is gone " + ticks + " ticks after it got up, with " + hub.playersHere().size() + " players here and " + bodies() + " bodies left");
            for (int i = 0; i < 2; i++) {
                Vec3 at = turtle().point(level, TurtleShape.STAND.add(i * 2 - 1, 0.1, 0));
                (i == 0 ? ann : ben).teleportTo(at.x, at.y, at.z);
            }
            if (ticks < 200) return;
            check(helper, hub.facts().players("turtle", "rode").size() == 2, "the run doesn't know who rode it");
            // Out of the middle of a round.
            check(helper, turtle().crawl().along() > 5, "it doesn't crawl");
            for (ServerPlayer player : List.of(ann, ben)) player.teleportTo(site.world(site.arrivals.get("in").pos()).x, site.world(site.arrivals.get("in").pos()).y, site.world(site.arrivals.get("in").pos()).z);
            run = run.again();
            hub = run.run.hub();
            check(helper, bodies() == 0 && turtle() == null, "the first run left its turtle behind");
            check(helper, run.run.bigChestOpen() && chest() != null, "the saved run has forgotten its big chest");
            check(helper, run.join(ann) && run.join(ben), "nobody gets back in");
            next();
        }

        private void comesBack() {
            if (turtle() == null) return;
            KillClaude.LOGGER.info("[turtle] in a run opened again: there after {} ticks", ticks);
            check(helper, turtle().crawls() && turtle().crawl().restsAt(TurtleWay.BED) && bodies() == 5, "it isn't awake at its bed");
            check(helper, turtle().litter(level).isEmpty(), "of the hill is left: " + turtle().litter(level));
            check(helper, chest().pos().equals(turtle().chest()), "the chest isn't on its back again");
            check(helper, found.equals(hub.loot().chests().left(chest(), ann.getUUID()).toString()), "what was left in the chest is another thing now");
            run.leave(ann);
            run.leave(ben);
            next();
        }

        /** Everybody is in a branch, or gone. */
        private void left() {
            if (turtle() != null) return;
            check(helper, bodies() == 0 && chest() != null, "it is only half gone");
            check(helper, run.join(ann) && run.join(ben), "nobody gets in a third time");
            next();
        }

        private void again() {
            if (turtle() == null || turtle().crawl().along() < 20) return;
            site.onExamStart.accept(hub);
            check(helper, turtle().crawl().call(1) == Crawl.Answer.STAYS, "a bell still calls it in the finale");
            next();
        }

        private void finale() {
            if (!turtle().crawl().restsAt(TurtleWay.BED)) return;
            KillClaude.LOGGER.info("[turtle] in the finale: at its bed after {} ticks", ticks);
            next();
        }

        private void over() {
            if (ticks < 200) return;
            check(helper, turtle().crawl().restsAt(TurtleWay.BED), "it has left its bed in the finale");
            run.end();
            int strays = SableBridge.removeStrays(level, Turtle.name(TurtleRun.OWNER), List.of());
            check(helper, bodies() == 0 && strays == 0 && turtle() == null, "the run left " + bodies() + " bodies and " + strays + " strays behind");
            check(helper, changed().isEmpty(), "the hill isn't back: " + changed());
            TestKit.leave(ann);
            TestKit.leave(ben);
            load(false);
            step = 9;
            helper.succeed();
        }
    }
}
