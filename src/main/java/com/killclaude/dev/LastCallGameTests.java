package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.PlayerPianoEntity;
import com.killclaude.layout.Layers;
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
     * The stockroom: a chair is too light, one keg on one plate is not enough, two lift the shutter, the button puts the kegs back
     * on their racks and it comes down, and whoever went through has it open for good. The last room: two kegs on the pedals open
     * the piano's top, its stamp throws one off, and the shutter over it is there only in round 3 and only while a pedal is bare.
     */
    @GameTest(template = "empty", batch = "last_call", timeoutTicks = 4000)
    public static void lastCallShutterAndPedals(GameTestHelper helper) {
        Course course = new Course(helper);
        TestKit.eachTick(helper, course::tick);
    }

    private static final class Course {
        private static final BlockPos LEFT = new BlockPos(-7, 2, 154), RIGHT = new BlockPos(7, 2, 154), FLOOR = new BlockPos(0, 1, 151);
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

        void tick() {
            if (step > 14) return;
            live.tick();
            ticks++;
            check(helper, ticks < 400, "stuck at step " + step);
            switch (step) {
                case 0 -> {
                    stand(0.5, 1, 145.5);
                    if (!all("stock_", 5) || live.bodyId("stock_chair_0") == null || ticks < 20) return;
                    check(helper, !open("stock_out"), "the shutter is up before anybody touched a keg");
                    check(helper, height("stock_1") > 4 && height("stock_4") > 4 && height("stock_0") < 3, "the kegs aren't on their racks: " + height("stock_1") + ", " + height("stock_0"));
                    put("stock_chair_0", LEFT);
                    next();
                }
                case 1 -> {
                    if (ticks < 40) return;
                    check(helper, !HeldPlates.down(live, "treadle_0") && !open("stock_out"), "a chair holds a brass plate down");
                    put("stock_chair_0", FLOOR);
                    put("stock_0", LEFT);
                    next();
                }
                case 2 -> {
                    if (!HeldPlates.down(live, "treadle_0") || ticks < 30) return;
                    check(helper, !open("stock_out"), "one keg of two lifts the shutter");
                    put("stock_1", RIGHT);
                    next();
                }
                case 3 -> {
                    if (!open("stock_out")) return;
                    live.resetBodies("stock_");
                    next();
                }
                case 4 -> {
                    if (open("stock_out") || !all("stock_", 5) || ticks < 20) return;
                    check(helper, !HeldPlates.down(live, "treadle_0") && !HeldPlates.down(live, "treadle_1"), "the kegs are back and a plate is still down");
                    check(helper, height("stock_1") > 4 && height("stock_0") < 3, "the button didn't put the kegs back on their racks");
                    put("stock_3", LEFT);
                    put("stock_4", RIGHT);
                    next();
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
                    live.resetBodies("piano_");
                    next();
                }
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
