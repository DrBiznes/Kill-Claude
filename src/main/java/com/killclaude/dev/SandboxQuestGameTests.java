package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.SiteStamper;
import com.killclaude.run.Run;
import com.killclaude.run.TestRun;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.quest.QuestContext;
import com.killclaude.subagent.quest.QuestRun;
import com.killclaude.subagent.quest.Quests;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.jetbrains.annotations.Nullable;

/** The Rocket and Black Hole quests in the real Sandbox, with a run in it. Loose things are sent on their way instead of walked into. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class SandboxQuestGameTests {
    private SandboxQuestGameTests() {}

    private static final class Bench implements QuestContext {
        final GameTestHelper helper;
        final ServerLevel level;
        final Site site = Levels.get("sandbox").join();
        final Site.Quest place;
        final TestRun run;
        final LiveSite hub;
        final ServerPlayer ann;
        final QuestRun quest;
        @Nullable Boolean won;

        Bench(GameTestHelper helper, SubagentKind kind) {
            this.helper = helper;
            level = helper.getLevel();
            place = site.quests.stream().filter(one -> one.id().equals(kind.id())).findFirst().orElseThrow();
            new SiteStamper(level, site).work(Long.MAX_VALUE / 2);
            force(true);
            try {
                run = TestRun.begin(level, "sandbox", site, Map.of(), Files.createTempDirectory("kc_quest").resolve("run.dat"));
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            hub = run.run.hub();
            hub.skip("ambush");
            ann = TestKit.fakePlayer(level);
            check(helper, run.join(ann), "nobody gets in");
            stand();
            quest = Quests.of(kind).start(this);
            quest.put();
        }

        /** Well out of the way of everything that moves. */
        void stand() {
            Vec3 at = site.world(Vec3.atBottomCenterOf(place.home()));
            ann.teleportTo(at.x, at.y, at.z);
        }

        void force(boolean on) {
            BlockPos home = site.world(place.home());
            for (int x = (home.getX() >> 4) - 3; x <= (home.getX() >> 4) + 3; x++) {
                for (int z = (home.getZ() >> 4) - 3; z <= (home.getZ() >> 4) + 3; z++) {
                    level.getChunk(x, z);
                    level.setChunkForced(x, z, on);
                }
            }
        }

        void tick() {
            hub.tick();
            stand();
            if (won == null) quest.tick(List.of(ann));
        }

        void end() {
            quest.close();
            run.end();
            force(false);
            TestKit.leave(ann);
        }

        @Nullable UUID body(String id) {
            return hub.bodyId(id);
        }

        /** Where a body is, in the level's coordinates. */
        @Nullable Vec3 at(String id) {
            UUID body = body(id);
            Vec3 at = body == null ? null : SableBridge.position(level, body);
            return at == null ? null : at.subtract(Vec3.atLowerCornerOf(site.origin));
        }

        void put(String id, Vec3 local, Vec3 speed) {
            SableBridge.place(level, body(id), SableBridge.toBody(level, body(id), SableBridge.position(level, body(id))), site.world(local), 0);
            SableBridge.addVelocity(level, body(id), speed.subtract(SableBridge.velocity(level, body(id))));
        }

        @Override
        public Run run() {
            return run.run;
        }

        @Override
        public LiveSite live() {
            return hub;
        }

        @Override
        public Site.Quest spot() {
            return place;
        }

        @Override
        public @Nullable Vec3 pet() {
            return null;
        }

        @Override
        public void say(Component line) {}

        @Override
        public void done(ServerPlayer who, boolean flourish) {
            won = flourish;
        }
    }

    /**
     * The seesaw stands up, its loose things lie on the deck and on it, and the iron pushed off the deck in the middle flies the
     * rocket onto the white ring. A shove into the sand does nothing, and the block comes back.
     */
    @GameTest(template = "empty", batch = "sandbox_quest_rocket", timeoutTicks = 1500)
    public static void rocketFlies(GameTestHelper helper) {
        Bench bench = new Bench(helper, SubagentKind.ROCKET);
        List<BlockPos> marks = bench.place.marks();
        Vec3 home = Vec3.atCenterOf(marks.get(1)), target = Vec3.atCenterOf(marks.get(3));
        int[] step = {0, 0};
        Vec3[] highest = {Vec3.ZERO};
        TestKit.eachTick(helper, () -> {
            if (step[0] > 4) return;
            bench.tick();
            step[1]++;
            Vec3 iron = bench.at("rocket_weight"), payload = bench.at("rocket_rocket");
            check(helper, step[1] < 500, "stuck at step " + step[0] + ": iron " + iron + ", rocket " + payload + ", plank " + bench.body("rocket_plank"));
            switch (step[0]) {
                case 0 -> {
                    // Everything settles.
                    if (step[1] < 80 || iron == null || payload == null) return;
                    check(helper, iron.distanceTo(home) < 0.6, "the iron does not rest on the deck: " + iron);
                    check(helper, bench.won == null, "it flew by itself");
                    KillClaude.LOGGER.info("[quest rocket] at rest: iron {}, rocket {}, plank tilted {}", iron, payload, SableBridge.tilt(bench.level, bench.body("rocket_plank")));
                    // Off the back of the deck, into the sand.
                    bench.put("rocket_weight", home.add(0, 0, 1), new Vec3(0, 0, 6));
                    step[0] = 1;
                    step[1] = 0;
                }
                case 1 -> {
                    if (step[1] < 20 || iron == null || iron.distanceTo(home) > 0.6) return;
                    check(helper, bench.won == null, "a shove into the sand launched it");
                    step[0] = 2;
                    step[1] = 0;
                }
                case 2 -> {
                    if (step[1] < 40) return;
                    // Along the deck to the middle stripe, and then north off it at a walker's pace.
                    bench.put("rocket_weight", new Vec3(marks.get(0).getX() + 0.5 - 2, home.y, marks.get(0).getZ() + 1.55), new Vec3(0, 0, -4));
                    step[0] = 3;
                    step[1] = 0;
                }
                case 3 -> {
                    if (payload != null && payload.y > highest[0].y) highest[0] = payload;
                    if (bench.won == null) return;
                    KillClaude.LOGGER.info("[quest rocket] landed: rocket {}, highest {}, flourish {}", payload, highest[0], bench.won);
                    check(helper, bench.won, "the middle stripe is no flourish");
                    check(helper, highest[0].y > home.y + 3, "it never flew: highest " + highest[0]);
                    check(helper, payload != null && Math.hypot(payload.x - target.x, payload.z - target.z) < 2.5, "it came down at " + payload + " and not at " + target);
                    step[0] = 4;
                    step[1] = 0;
                }
                default -> {
                    bench.end();
                    step[0] = 5;
                    helper.succeed();
                }
            }
        });
    }

    /** Six marbles come, the button brings a moved one back, a push over the edge is swallowed, and all six win it. */
    @GameTest(template = "empty", batch = "sandbox_quest_black_hole", timeoutTicks = 1500)
    public static void blackHoleSwallows(GameTestHelper helper) {
        Bench bench = new Bench(helper, SubagentKind.BLACK_HOLE);
        List<BlockPos> marks = bench.place.marks();
        BlockPos pit = marks.getFirst();
        Vec3 edge = new Vec3(pit.getX() - 2.7, pit.getY() + 1.5, pit.getZ() + 0.5);
        int[] step = {0, 0, 0};
        TestKit.eachTick(helper, () -> {
            if (step[0] > 3) return;
            bench.tick();
            step[1]++;
            check(helper, step[1] < 300, "stuck at step " + step[0] + ", marble " + step[2] + " at " + bench.at("black_hole_" + step[2]));
            Vec3 first = bench.at("black_hole_0"), start = Vec3.atCenterOf(marks.get(1));
            switch (step[0]) {
                case 0 -> {
                    if (step[1] < 60) return;
                    for (int i = 0; i < 6; i++) {
                        Vec3 at = bench.at("black_hole_" + i);
                        check(helper, at != null && at.distanceTo(Vec3.atCenterOf(marks.get(i + 1))) < 0.6, "marble " + i + " is not at its place: " + at);
                    }
                    bench.put("black_hole_0", start.add(2, 0, 0), Vec3.ZERO);
                    step[0] = 1;
                    step[1] = 0;
                }
                case 1 -> {
                    if (step[1] == 10) bench.hub.use(bench.ann, bench.site.world(marks.get(7)));
                    if (step[1] < 30 || first == null || first.distanceTo(start) > 0.6) return;
                    step[0] = 2;
                    step[1] = 0;
                }
                case 2 -> {
                    // One after the other: put at the rim, and sent over it.
                    Vec3 at = bench.at("black_hole_" + step[2]);
                    if (step[1] == 5 && at != null) bench.put("black_hole_" + step[2], edge, new Vec3(3, 0, 0));
                    if (step[1] > 10 && at == null) {
                        KillClaude.LOGGER.info("[quest black hole] marble {} swallowed after {} ticks", step[2], step[1]);
                        step[1] = 0;
                        if (++step[2] == 6) step[0] = 3;
                    }
                }
                default -> {
                    if (bench.won == null) return;
                    check(helper, !bench.won, "one was put back, and it is a flourish all the same");
                    bench.end();
                    step[0] = 4;
                    helper.succeed();
                }
            }
        });
    }
}
