package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.rooms.content.frontier.Frontier;
import com.killclaude.rooms.content.frontier.FrontierHorse;
import com.killclaude.rooms.content.frontier.FrontierModule;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.run.TestRun;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.quest.DeliveryQuest;
import com.killclaude.subagent.quest.QuestContext;
import com.killclaude.subagent.quest.QuestRun;
import com.killclaude.subagent.quest.Quests;
import com.killclaude.subagent.quest.SawbladeQuest;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.jetbrains.annotations.Nullable;

/** The Delivery and Sawblade quests (docs/SUBAGENTS.md §4), played by moving a made-up player about. Nobody rides or walks. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class QuestFrontierGameTests {
    private QuestFrontierGameTests() {}

    /** Both quests have their places, the arches are open above their marks, and the logs' way to the cart is empty. */
    @GameTest(template = "empty", batch = "quest_frontier_places")
    public static void frontierQuestPlaces(GameTestHelper helper) {
        Site site = Levels.get(Frontier.ID).join();
        Site.Quest parcel = quest(site, "delivery"), logs = quest(site, "sawblade");
        check(helper, parcel.marks().size() == 4 && logs.marks().size() == SawbladeQuest.LANES, "wrong number of marks");
        for (int i = 1; i <= 2; i++) {
            BlockPos at = parcel.marks().get(i);
            for (int up = 0; up < 4; up++) check(helper, solid(site, at.above(up)) == false, "arch " + i + " is shut at " + at.above(up).toShortString());
        }
        for (BlockPos wedge : logs.marks()) {
            for (int dz = 1; dz <= SawbladeQuest.CART; dz++) {
                for (int x = 0; x <= 1; x++) for (int up = 0; up < SawbladeQuest.HIGHEST; up++) {
                    BlockPos at = wedge.offset(x, up, dz);
                    check(helper, !solid(site, at), "something in the logs' way at " + at.toShortString());
                }
                check(helper, solid(site, wedge.offset(0, -1, dz)), "no ground under the logs' way at " + wedge.toShortString());
            }
        }
        for (int load = 0; load < 3; load++) for (long seed = 0; seed < 20; seed++) {
            int[] high = SawbladeQuest.heights(seed, load);
            check(helper, java.util.Arrays.stream(high).filter(h -> h > 0).distinct().count() == load + 3, "load " + load + " has two piles of a height");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "quest_frontier_sawblade", timeoutTicks = 1200)
    public static void frontierSawblade(GameTestHelper helper) {
        Play play = new Play(helper, SubagentKind.SAWBLADE);
        Site.Quest spot = play.spot;
        boolean[] wronged = {false};
        int[] load = {0};
        helper.onEachTick(() -> {
            play.tick();
            if (play.won != null) return;
            if (helper.getTick() % 40 != 0) return;
            // The first pull is the wrong one: the highest pile of the first load.
            int best = -1;
            int[] high = SawbladeQuest.heights(play.run.run.seed(), load[0]);
            for (int lane = 0; lane < SawbladeQuest.LANES; lane++) {
                if (high[lane] == 0 || !play.live.level.getBlockState(play.world(spot.marks().get(lane))).is(SawbladeQuest.WEDGE.getBlock())) continue;
                if (best < 0 || (wronged[0] ? high[lane] < high[best] : high[lane] > high[best])) best = lane;
            }
            if (best < 0) return;
            wronged[0] = true;
            boolean last = true;
            for (int lane = 0; lane < SawbladeQuest.LANES; lane++) {
                if (lane != best && high[lane] > 0 && play.live.level.getBlockState(play.world(spot.marks().get(lane))).is(SawbladeQuest.WEDGE.getBlock())) last = false;
            }
            play.live.use(play.player, play.world(spot.marks().get(best)));
            if (last) load[0]++;
        });
        helper.succeedWhen(() -> {
            check(helper, play.won != null, "not won yet, on load " + load[0]);
            check(helper, !play.won, "a wrong wedge and still a flourish");
            check(helper, load[0] == 3, "won after " + load[0] + " loads");
            play.end();
        });
    }

    @GameTest(template = "empty", batch = "quest_frontier_delivery", timeoutTicks = DeliveryQuest.COLD + 400)
    public static void frontierDelivery(GameTestHelper helper) {
        Play play = new Play(helper, SubagentKind.DELIVERY);
        Site.Quest spot = play.spot;
        BlockPos parcel = play.world(spot.marks().get(0));
        FrontierHorse horse = FrontierModule.HORSE.get().create(play.live.level);
        int[] step = {0, 0};
        helper.onEachTick(() -> {
            play.tick();
            int t = ++step[1];
            ServerPlayer player = play.player;
            switch (step[0]) {
                // Taken on foot and never brought: it goes cold and is back.
                case 0 -> {
                    play.live.use(player, parcel);
                    check(helper, !play.live.level.getBlockState(parcel).is(Blocks.DRIED_KELP_BLOCK), "the parcel was not taken");
                    step[0] = 1;
                    step[1] = 0;
                }
                case 1 -> {
                    // Under an arch on foot counts for nothing.
                    if (t == 5) play.move(spot.marks().get(1));
                    if (t <= DeliveryQuest.COLD + 2) return;
                    check(helper, play.won == null && play.live.level.getBlockState(parcel).is(Blocks.DRIED_KELP_BLOCK), "the parcel did not go cold");
                    play.live.use(player, parcel);
                    Vec3 at = player.position();
                    horse.moveTo(at.x, at.y, at.z, 0, 0);
                    play.live.level.addFreshEntity(horse);
                    check(helper, player.startRiding(horse, true), "cannot mount");
                    step[0] = 2;
                    step[1] = 0;
                }
                case 2 -> {
                    // The camp before the arches is nothing.
                    if (t == 5) play.ride(horse, spot.marks().get(3));
                    if (t == 10) play.ride(horse, spot.marks().get(1));
                    if (t == 15) play.ride(horse, spot.marks().get(3));
                    if (t == 20) check(helper, play.won == null, "handed over with one arch");
                    if (t == 25) play.ride(horse, spot.marks().get(2));
                    if (t == 30) play.ride(horse, spot.marks().get(3));
                    if (t == 35) step[0] = 3;
                }
                default -> {}
            }
        });
        helper.succeedWhen(() -> {
            check(helper, step[0] == 3, "step " + step[0]);
            check(helper, Boolean.TRUE.equals(play.won), "delivered at once, and no flourish: " + play.won);
            player(play).stopRiding();
            horse.discard();
            play.end();
        });
    }

    private static ServerPlayer player(Play play) {
        return play.player;
    }

    private static boolean solid(Site site, BlockPos at) {
        return !site.volume.at(at.getX(), at.getY(), at.getZ()).getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
    }

    private static Site.Quest quest(Site site, String id) {
        return site.quests.stream().filter(one -> one.id().equals(id)).findFirst().orElseThrow();
    }

    /** A quest on the real level of The Frontier, without its land stamped and without a lost one. */
    private static final class Play implements QuestContext {
        final TestRun run;
        final LiveSite live;
        final Site.Quest spot;
        final ServerPlayer player;
        final QuestRun played;
        /** Null until it is won; then whether with a flourish. */
        @Nullable Boolean won;

        Play(GameTestHelper helper, SubagentKind kind) {
            Site site = Levels.get(Frontier.ID).join();
            try {
                run = TestRun.begin(helper.getLevel(), Frontier.ID, site, java.util.Map.of(), Files.createTempDirectory("kc_quest").resolve("run.dat"));
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            live = run.run.hub();
            spot = quest(site, kind.id());
            for (BlockPos mark : spot.marks()) chunks(mark, true);
            player = TestKit.fakePlayer(helper.getLevel());
            move(spot.home());
            played = Quests.of(kind).start(this);
            played.put();
        }

        private void chunks(BlockPos local, boolean on) {
            BlockPos at = world(local);
            live.level.setChunkForced(at.getX() >> 4, at.getZ() >> 4, on);
            live.level.getChunk(at);
        }

        BlockPos world(BlockPos local) {
            return live.site.world(local);
        }

        void move(BlockPos local) {
            Vec3 at = Vec3.atBottomCenterOf(world(local));
            player.moveTo(at.x, at.y, at.z);
        }

        void ride(FrontierHorse horse, BlockPos local) {
            Vec3 at = Vec3.atBottomCenterOf(world(local));
            horse.moveTo(at.x, at.y, at.z);
            player.moveTo(at.x, at.y + 1, at.z);
        }

        void tick() {
            live.tick();
            if (won == null) played.tick(List.of(player));
        }

        void end() {
            played.close();
            for (BlockPos mark : spot.marks()) chunks(mark, false);
            TestKit.leave(player);
            run.end();
        }

        @Override
        public Run run() {
            return run.run;
        }

        @Override
        public LiveSite live() {
            return live;
        }

        @Override
        public Site.Quest spot() {
            return spot;
        }

        @Override
        public @Nullable Vec3 pet() {
            return null;
        }

        @Override
        public void say(Component line) {}

        @Override
        public void done(ServerPlayer who, boolean flourish) {
            if (won == null) won = flourish;
        }
    }
}
