package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.layout.Layers;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.SiteStamper;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.HeldPlates;
import com.killclaude.run.TestRun;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Plates that a crate has to stay on ({@link HeldPlates}), in the real Load Test with a run in it. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class HeldPlateGameTests {
    private HeldPlateGameTests() {}

    /** A crate on the plate opens the door, off it shuts again, going through keeps it open, and the exam wants three at once: {@link Course}. */
    @GameTest(template = "empty", batch = "held_plates", timeoutTicks = 4000)
    public static void heldPlatesInLoadTest(GameTestHelper helper) {
        Course course = new Course(helper);
        TestKit.eachTick(helper, course::tick);
    }

    /** One step after the other, each as soon as the last is done. */
    private static final class Course {
        private static final BlockPos PLATE = new BlockPos(0, 1, 35), BESIDE = new BlockPos(6, 1, 30);
        private static final BlockPos FLOOR = new BlockPos(-12, 4, 152), LOW = new BlockPos(13, 2, 153), HIGH = new BlockPos(-11, 9, 176);

        private final GameTestHelper helper;
        private final ServerLevel level;
        private final Site site = Levels.get("load_test").join();
        private final ServerPlayer ann;
        private TestRun run;
        private LiveSite live;
        private int step, ticks, shutAfter;

        Course(GameTestHelper helper) {
            this.helper = helper;
            level = helper.getLevel();
            Path save;
            try {
                save = Files.createTempDirectory("kc_held").resolve("run.dat");
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            load(true);
            new SiteStamper(level, site).work(Long.MAX_VALUE / 2);
            run = TestRun.begin(level, Layers.ofMap("terraces").id(), site, Map.of(), save);
            live = run.run.hub();
            ann = TestKit.fakePlayer(level);
            check(helper, run.join(ann), "nobody gets in");
        }

        /** The whole level, for as long as it is needed: the test server ticks faster than chunks are made. */
        private void load(boolean on) {
            int[] b = site.volume.bounds();
            int x0 = site.origin.getX() + b[0] >> 4, z0 = site.origin.getZ() + b[2] >> 4, x1 = site.origin.getX() + b[3] >> 4, z1 = site.origin.getZ() + b[5] >> 4;
            if (on) for (int x = x0 - 2; x <= x1 + 2; x++) for (int z = z0 - 2; z <= z1 + 2; z++) level.getChunk(x, z);
            for (int x = x0 - 1; x <= x1 + 1; x++) for (int z = z0 - 1; z <= z1 + 1; z++) level.setChunkForced(x, z, on);
        }

        private void next() {
            step++;
            ticks = 0;
        }

        private boolean open(String door) {
            return level.getBlockState(site.world(site.doors.get(door).cells().getFirst())).isAir();
        }

        private boolean lit(String plate, BlockPos at) {
            return level.getBlockState(site.world(at.below())) == site.stages.get(plate + "_lit").blocks().get(at.below());
        }

        private void stand(double x, double y, double z) {
            Vec3 at = site.world(new Vec3(x, y, z));
            ann.teleportTo(at.x, at.y, at.z);
        }

        private void put(String crate, BlockPos at) {
            check(helper, live.putBody(crate, site.world(at)), crate + " can't be put at " + at.toShortString());
        }

        void tick() {
            if (step > 12) return;
            live.tick();
            ticks++;
            check(helper, ticks < 400, "stuck at step " + step);
            switch (step) {
                case 0 -> tooLight();
                case 1 -> opens();
                case 2 -> jostled();
                case 3 -> shuts();
                case 4 -> reset();
                case 5 -> through();
                case 6 -> stays();
                case 7 -> comesBack();
                case 8 -> two();
                case 9 -> three();
                case 10 -> oneOff();
                case 11 -> over();
                case 12 -> slides();
                default -> {}
            }
        }

        /** A player on the plate is not a crate. */
        private void tooLight() {
            if (live.bodyId("p1_a") == null) return;
            stand(0.5, 1, 35.5);
            if (ticks < 60) return;
            check(helper, !open("plate_out") && !lit("plate", PLATE) && !HeldPlates.down(live, "plate"), "a player holds the plate down");
            stand(0.5, 1, 24.5);
            step = 12;
            ticks = 0;
        }

        /** Sent sliding at the plate from in front of it, as fast as a walk, the crate stays on it. */
        private void slides() {
            if (ticks == 1) put("p1_a", PLATE.north(4));
            if (ticks == 10) check(helper, SableBridge.applyImpulse(level, live.bodyId("p1_a"), new Vec3(0, 0, 4.3 * Halls.CRATE_MASS)), "no crate to send");
            if (ticks < 80) return;
            Vec3 way = SableBridge.position(level, live.bodyId("p1_a")).subtract(site.world(Vec3.atBottomCenterOf(PLATE)));
            KillClaude.LOGGER.info("[held plates] a sliding crate came to rest {} along from the plate's middle", way.z);
            check(helper, Math.abs(way.x) < 1.1 && Math.abs(way.z) < 1.1, "the plate did not catch the crate: it is " + way.z + " from its middle");
            step = 1;
            ticks = 0;
        }

        private void opens() {
            if (!open("plate_out")) return;
            KillClaude.LOGGER.info("[held plates] the door is open {} ticks after the crate came onto the plate", ticks);
            check(helper, lit("plate", PLATE) && HeldPlates.down(live, "plate"), "the door is open and the plate isn't lit");
            check(helper, !live.facts().has(HeldPlates.FACT, "plate"), "the plate is down for good with nobody through the door");
            next();
        }

        /** Off and on again within the release time: the door never moves. */
        private void jostled() {
            if (ticks == 1) put("p1_a", BESIDE);
            if (ticks == 4) put("p1_a", PLATE);
            check(helper, open("plate_out") && lit("plate", PLATE), "a crate that was off for three ticks shut the door, at tick " + ticks);
            if (ticks < 40) return;
            put("p1_a", BESIDE);
            next();
        }

        private void shuts() {
            if (open("plate_out")) {
                check(helper, ticks < 40, "the door is still open two seconds after the crate left");
                return;
            }
            KillClaude.LOGGER.info("[held plates] the door is shut {} ticks after the crate left the plate", ticks);
            check(helper, ticks > HeldPlates.RELEASE, "the door shut " + ticks + " ticks after the crate left, sooner than the release time");
            check(helper, !lit("plate", PLATE) && !HeldPlates.down(live, "plate"), "the door is shut and the plate is still lit");
            put("p1_a", PLATE);
            next();
        }

        /** The button on the wall takes the crate off the plate like anything else. */
        private void reset() {
            if (shutAfter == 0) {
                if (!open("plate_out")) return;
                live.resetBodies("p1_");
                shutAfter = ticks;
                return;
            }
            if (open("plate_out")) return;
            check(helper, !lit("plate", PLATE), "the crates are back where they started and the plate is still lit");
            put("p1_b", PLATE);
            next();
        }

        private void through() {
            if (!open("plate_out")) return;
            // In the doorway.
            stand(0.5, 1, 44.5);
            if (!live.facts().has(HeldPlates.FACT, "plate")) return;
            put("p1_b", BESIDE);
            next();
        }

        /** Somebody went through: the crate may go, the door stays. */
        private void stays() {
            check(helper, open("plate_out") && lit("plate", PLATE) && HeldPlates.down(live, "plate"), "the door shut behind somebody who went through, at tick " + ticks);
            if (ticks < 60) return;
            // Away from every fight, and near the exam's crates.
            stand(0.5, 4, 142.5);
            run = run.again();
            live = run.run.hub();
            check(helper, open("plate_out") && lit("plate", PLATE), "a run that was left has forgotten its open door");
            check(helper, !open("ferry_out") && !open("exam_out"), "a run that was left has doors open that nobody went through");
            check(helper, run.join(ann), "nobody gets back in");
            stand(0.5, 4, 142.5);
            next();
        }

        private void comesBack() {
            stand(0.5, 4, 142.5);
            if (live.bodyId("p4_a") == null || live.bodyId("p4_b") == null || live.bodyId("p4_c") == null) return;
            put("p4_a", FLOOR);
            put("p4_b", LOW);
            next();
        }

        private void two() {
            stand(0.5, 4, 142.5);
            if (ticks < 60) return;
            check(helper, HeldPlates.down(live, "plate_floor") && HeldPlates.down(live, "plate_low") && lit("plate_low", LOW), "the two plates with a crate on them aren't down");
            check(helper, !open("exam_out"), "two plates of three open the exam's door");
            put("p4_c", HIGH);
            next();
        }

        private void three() {
            stand(0.5, 4, 142.5);
            if (!open("exam_out")) return;
            put("p4_a", new BlockPos(-12, 4, 147));
            next();
        }

        private void oneOff() {
            stand(0.5, 4, 142.5);
            if (open("exam_out")) return;
            check(helper, !lit("plate_floor", FLOOR) && lit("plate_high", HIGH), "the wrong plate went out");
            check(helper, !live.facts().has(HeldPlates.FACT, "plate_high"), "the exam's plates are down for good with nobody through the door");
            next();
        }

        private void over() {
            run.end();
            check(helper, !open("plate_out") && !lit("plate", PLATE), "the run left its door open behind it");
            TestKit.leave(ann);
            load(false);
            step = 13;
            helper.succeed();
        }
    }
}
