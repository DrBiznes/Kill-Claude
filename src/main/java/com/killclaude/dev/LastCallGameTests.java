package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.PlayerPianoEntity;
import com.killclaude.layout.Layers;
import com.killclaude.physics.GrabController;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.content.frontier.hidden.last_call.LastCall;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.SiteStamper;
import com.killclaude.rooms.style.HeldPlates;
import com.killclaude.run.TestRun;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Last Call's stockroom and what The Player Piano's room does in its last round, in the real level with a run in it. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class LastCallGameTests {
    private LastCallGameTests() {}

    /**
     * The stockroom: a chair is too light, a keg on the locker's plate opens the locker and nothing else, a keg carried low goes up
     * onto a plate, the locker shuts when its keg is moved on, but on nobody, and two kegs on the plates before the shutter lift it.
     * The button puts them back and it comes down; whoever went through has it open for good. The last room: two kegs on the pedals open
     * the piano's top, its stamp throws one off, and the shutter over it is there only in round 3 and only while a pedal is bare.
     */
    @GameTest(template = "empty", batch = "last_call", timeoutTicks = 8000)
    public static void lastCallShutterAndPedals(GameTestHelper helper) {
        Course course = new Course(helper);
        TestKit.eachTick(helper, course::tick);
    }

    private static final class Course {
        private static final BlockPos LOCKER = new BlockPos(-6, 2, 147), LEFT = new BlockPos(-6, 2, 158), RIGHT = new BlockPos(6, 2, 158), FLOOR = new BlockPos(0, 1, 151);
        private static final BlockPos PEDAL_LEFT = new BlockPos(-9, 2, 218), PEDAL_RIGHT = new BlockPos(9, 2, 218), LID = new BlockPos(0, 7, 224);

        private final GameTestHelper helper;
        private final ServerLevel level;
        private final Site site = Levels.get(LastCall.ID).join();
        private final ServerPlayer ann;
        private final TestRun run;
        private final LiveSite live;
        private PlayerPianoEntity.Room room;
        private PlayerPianoEntity piano;
        private int step, ticks;

        Course(GameTestHelper helper) {
            this.helper = helper;
            level = helper.getLevel();
            Path save;
            try {
                save = Files.createTempDirectory("kc_last_call").resolve("run.dat");
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            load(true);
            new SiteStamper(level, site).work(Long.MAX_VALUE / 2);
            run = TestRun.begin(level, Layers.ofMap("frontier").id(), site, Map.of(), save);
            live = run.run.hub();
            ann = TestKit.fakePlayer(level);
            check(helper, run.join(ann), "nobody gets in");
        }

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

        private void stand(double x, double y, double z) {
            Vec3 at = site.world(new Vec3(x, y, z));
            ann.teleportTo(at.x, at.y, at.z);
            ann.setHealth(ann.getMaxHealth());
        }

        private void put(String body, BlockPos at) {
            check(helper, live.putBody(body, site.world(at)), body + " can't be put at " + at.toShortString());
        }

        private boolean all(String prefix, int count) {
            for (int i = 0; i < count; i++) if (live.bodyId(prefix + i) == null) return false;
            return true;
        }

        /** How high a body is, in the level's own coordinates. */
        private double height(String body) {
            UUID id = live.bodyId(body);
            Vec3 at = id == null ? null : SableBridge.position(level, id);
            return at == null ? -99 : at.y - site.origin.getY();
        }

        private boolean lidThere() {
            return level.getBlockState(site.world(LID)).is(Blocks.WAXED_COPPER_GRATE);
        }

        private void look(Vec3 at) {
            ann.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, at);
        }

        /** Where throws are made from, and what of the piano is looked at: {x, z}, and up from its foot. */
        private static final double[][] FROM = {{0.5, 217.5}, {-4.5, 217.5}, {6.5, 215.5}, {0.5, 212.5}, {-7.5, 210.5}, {8.5, 209.5}, {0.5, 204.5}, {-5.5, 202.5}};
        private static final double[] AT = {3, 5.5, 6.8, 8};
        private int thrown, hits;
        private boolean struck;

        /** Kegs thrown with Tool Use from all over the floor, at its middle, its lid, its top and over it. */
        private void throwIt() {
            double[] from = FROM[thrown % FROM.length];
            Vec3 at = site.world(site.bosses.get("piano").at()).add(0, AT[thrown / FROM.length], 0);
            stand(from[0], 1, from[1]);
            if (ticks == 1) put("piano_4", BlockPos.containing(from[0], 1, from[1] + 2));
            look(ticks < 12 ? SableBridge.position(level, live.bodyId("piano_4")) : at);
            if (ticks == 10) check(helper, GrabController.grab(ann), "no grip on the keg");
            if (ticks == 26) {
                room.struck(piano.top());
                check(helper, GrabController.launch(ann), "nothing to throw");
            }
            if (ticks > 26 && room.struck(piano.top())) struck = true;
            if (ticks < 55) return;
            if (struck) hits++;
            else KillClaude.LOGGER.info("[last call] a throw from {}, {} at {} up missed", from[0], from[1], AT[thrown / FROM.length]);
            struck = false;
            thrown++;
            ticks = 0;
            if (thrown < FROM.length * AT.length) return;
            KillClaude.LOGGER.info("[last call] {} of {} throws at the piano went in", hits, thrown);
            check(helper, hits == thrown, "only " + hits + " of " + thrown + " throws at the piano went in");
            live.resetBodies("piano_");
            live.memory().put("piano_lid_of", piano.getUUID());
            LastCall.watchLid(live, piano);
            step = 14;
        }

        void tick() {
            if (step == 15) return;
            live.tick();
            ticks++;
            check(helper, ticks < 400, "stuck at step " + step);
            switch (step) {
                case 0 -> {
                    stand(0.5, 1, 143.5);
                    if (!all("stock_", 2) || live.bodyId("stock_chair_0") == null || ticks < 20) return;
                    check(helper, !open("stock_out") && !open("locker"), "a shutter is up before anybody touched a keg");
                    stand(5.5, 1, 147.5);
                    look(SableBridge.position(level, live.bodyId("stock_1")));
                    check(helper, !GrabController.grab(ann), "Tool Use takes the keg through the locker's bars");
                    put("stock_chair_0", LOCKER);
                    next();
                }
                case 1 -> {
                    if (ticks < 40) return;
                    check(helper, !HeldPlates.down(live, "locker_plate") && !open("locker"), "a chair holds a brass plate down");
                    put("stock_chair_0", FLOOR);
                    put("stock_0", new BlockPos(-2, 1, 147));
                    next();
                }
                // Carried low: the look ends on the plate's rim, so the keg starts below its edge.
                case 2 -> {
                    stand(ticks < 10 ? 0.5 : -1.2, 1, 147.5);
                    look(ticks < 10 ? SableBridge.position(level, live.bodyId("stock_0")) : site.world(new Vec3(-4, 1.6, 147.5)));
                    if (ticks == 8) check(helper, GrabController.grab(ann), "no grip on the keg");
                    if (ticks < 50) return;
                    double y = height("stock_0");
                    KillClaude.LOGGER.info("[last call] a keg held low against a plate's side is {} high", y);
                    check(helper, y > 2.4, "a keg held low stays caught on the plate's side, " + y + " high");
                    GrabController.release(ann);
                    put("stock_0", LOCKER);
                    next();
                }
                case 3 -> {
                    if (!open("locker") || ticks < 20) return;
                    check(helper, !open("stock_out"), "the locker's plate lifts the bar's shutter");
                    stand(10.5, 1, 146.5);
                    put("stock_0", LEFT);
                    next();
                }
                // Somebody is in the locker, and it stays open for them.
                case 4 -> {
                    if (ticks < 40) {
                        stand(10.5, 1, 146.5);
                        return;
                    }
                    if (ticks == 40) check(helper, open("locker") && !HeldPlates.down(live, "locker_plate"), "the locker shut on somebody");
                    stand(0.5, 1, 143.5);
                    if (open("locker")) return;
                    check(helper, !open("stock_out"), "one keg of two lifts the shutter");
                    put("stock_1", RIGHT);
                    step = 40;
                    ticks = 0;
                }
                case 40 -> {
                    if (!open("stock_out")) return;
                    live.resetBodies("stock_");
                    step = 41;
                    ticks = 0;
                }
                case 41 -> {
                    if (open("stock_out") || !all("stock_", 2) || ticks < 20) return;
                    check(helper, !HeldPlates.down(live, "treadle_0") && !HeldPlates.down(live, "treadle_1") && !open("locker"), "the kegs are back and a plate is still down");
                    put("stock_0", LEFT);
                    put("stock_1", RIGHT);
                    step = 5;
                    ticks = 0;
                }
                case 5 -> {
                    if (!open("stock_out")) return;
                    stand(0.5, 1, 168.5);
                    if (!live.facts().has(HeldPlates.FACT, "treadle_0") || !live.facts().has(HeldPlates.FACT, "treadle_1")) return;
                    live.resetBodies("stock_");
                    next();
                }
                case 6 -> {
                    check(helper, open("stock_out"), "the shutter came down behind somebody who went through, at tick " + ticks);
                    if (ticks < 40) return;
                    next();
                }
                case 7 -> {
                    stand(0.5, 1, 205.5);
                    if (!all("piano_", 6) || ticks < 20) return;
                    room = LastCall.room(live);
                    check(helper, !room.open() && !LastCall.lidShut(live) && !lidThere(), "bare pedals: open " + room.open() + ", shutter " + lidThere());
                    put("piano_0", PEDAL_LEFT);
                    next();
                }
                case 8 -> {
                    stand(0.5, 1, 205.5);
                    if (!HeldPlates.down(live, "pedal_0") || ticks < 30) return;
                    check(helper, !room.open(), "one keg of two opens its top");
                    put("piano_1", PEDAL_RIGHT);
                    next();
                }
                case 9 -> {
                    stand(0.5, 1, 205.5);
                    if (!room.open()) return;
                    room.stamp(0);
                    next();
                }
                case 10 -> {
                    stand(0.5, 1, 205.5);
                    if (HeldPlates.down(live, "pedal_0")) return;
                    check(helper, HeldPlates.down(live, "pedal_1") && !room.open(), "its stamp threw both kegs off, or left its top open");
                    // The bare one is passed over.
                    room.stamp(0);
                    next();
                }
                case 11 -> {
                    stand(0.5, 1, 205.5);
                    if (HeldPlates.down(live, "pedal_1")) return;
                    // Round 3, and nothing on the pedals: the shutter comes down once it is up on its stage.
                    Vec3 at = site.world(site.bosses.get("piano").at());
                    piano = EnemyEntities.PLAYER_PIANO.get().create(level);
                    piano.moveTo(at.x, at.y, at.z, 180, 0);
                    piano.prepare(1, 3);
                    piano.withoutBarrage();
                    piano.setRoom(room);
                    level.addFreshEntity(piano);
                    live.memory().put("piano_lid_of", piano.getUUID());
                    LastCall.watchLid(live, piano);
                    next();
                }
                case 12 -> {
                    stand(0.5, 1, 205.5);
                    if (!LastCall.lidShut(live)) return;
                    check(helper, lidThere() && !piano.entering(), "the shutter is down in the room's mind and not over the piano");
                    put("piano_2", PEDAL_LEFT);
                    put("piano_3", PEDAL_RIGHT);
                    next();
                }
                case 13 -> {
                    stand(0.5, 1, 205.5);
                    if (LastCall.lidShut(live)) return;
                    check(helper, !lidThere() && room.open(), "two kegs on the pedals and the shutter is still there");
                    // It fights on, and stamps. For the throws its shutter is left where it is, up.
                    live.memory().remove("piano_lid_of");
                    step = 50;
                    ticks = 0;
                }
                case 50 -> throwIt();
                case 14 -> {
                    stand(0.5, 1, 205.5);
                    if (!piano.isRemoved()) {
                        // Down again with the kegs gone, and gone itself with the piano.
                        if (LastCall.lidShut(live) && lidThere()) piano.discard();
                        return;
                    }
                    if (LastCall.lidShut(live) || lidThere()) return;
                    run.end();
                    check(helper, !open("stock_out"), "the run left the shutter up behind it");
                    TestKit.leave(ann);
                    load(false);
                    step = 15;
                    helper.succeed();
                }
                default -> {}
            }
        }
    }
}
