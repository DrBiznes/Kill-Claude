package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.SiteStamper;
import com.killclaude.run.Run;
import com.killclaude.run.TestRun;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.quest.Quest;
import com.killclaude.subagent.quest.QuestContext;
import com.killclaude.subagent.quest.QuestRun;
import com.killclaude.subagent.quest.Quests;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Dragon and Storm quests (docs/SUBAGENTS.md §4) on the real Cold Storage with a run in it. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class ColdQuestGameTests {
    private ColdQuestGameTests() {}

    /**
     * The wind has the flame in the open and not behind a wall, four beacons win it, and a flame that never went out is the flourish.
     * Then the Storm: three rods, a fall that sets back and costs the flourish.
     */
    @GameTest(template = "empty", batch = "coldquest", timeoutTicks = 6000)
    public static void coldQuestsCanBeDone(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Site site = Levels.get("cold_storage").join();
        new SiteStamper(level, site).work(Long.MAX_VALUE / 2);
        Path save;
        try {
            save = Files.createTempDirectory("kc_coldquest").resolve("run.dat");
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        TestRun run = TestRun.begin(level, "cold_storage", site, Map.of(), save);
        ServerPlayer ann = TestKit.fakePlayer(level);
        check(helper, run.join(ann), "nobody gets in");
        force(level, site, true);
        dragon(helper, run.run.hub(), ann);
        storm(helper, run.run.hub(), ann);
        force(level, site, false);
        run.end();
        TestKit.leave(ann);
        helper.succeed();
    }

    private static void force(ServerLevel level, Site site, boolean on) {
        for (int x = -90 >> 4; x <= 90 >> 4; x++) for (int z = -100 >> 4; z <= 130 >> 4; z++) level.setChunkForced((site.origin.getX() >> 4) + x, (site.origin.getZ() >> 4) + z, on);
    }

    /** A quest with nobody's pet, which writes down how it was won. */
    private static final class Ask implements QuestContext {
        final LiveSite live;
        final Site.Quest spot;
        final List<Boolean> won = new ArrayList<>();
        final Quest quest;
        final QuestRun played;

        Ask(LiveSite live, SubagentKind kind) {
            this.live = live;
            quest = Quests.of(kind);
            spot = live.site.quests.stream().filter(at -> at.id().equals(kind.id())).findFirst().orElseThrow();
            played = quest.start(this);
            played.put();
        }

        @Override
        public Run run() {
            return live.run;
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
        public Vec3 pet() {
            return null;
        }

        @Override
        public void say(Component line) {}

        @Override
        public void done(ServerPlayer who, boolean flourish) {
            won.add(flourish);
            played.close();
        }

        void ticks(ServerPlayer player, int ticks) {
            for (int i = 0; i < ticks; i++) played.tick(List.of(player));
        }
    }

    private static void stand(ServerPlayer player, LiveSite live, Vec3 local) {
        Vec3 at = live.site.world(local);
        player.teleportTo(at.x, at.y, at.z);
        player.setOnGround(true);
    }

    private static boolean flame(LiveSite live) {
        for (var entity : live.level.getAllEntities()) if (entity != null && !entity.isRemoved() && entity.getTags().contains("kc_dragon_flame")) return true;
        return false;
    }

    private static boolean lit(LiveSite live, BlockPos local) {
        var state = live.level.getBlockState(live.site.world(local));
        return state.is(Blocks.CAMPFIRE) && state.getValue(CampfireBlock.LIT);
    }

    /** Where to stand at a fire: a step south of it, on the boards behind its wall. */
    private static Vec3 lee(BlockPos fire) {
        return Vec3.atBottomCenterOf(fire.south().below());
    }

    private static void dragon(GameTestHelper helper, LiveSite live, ServerPlayer ann) {
        Ask ask = new Ask(live, SubagentKind.DRAGON);
        List<BlockPos> marks = ask.spot.marks();
        check(helper, marks.size() == 5 && lit(live, marks.get(0)) && !lit(live, marks.get(1)), "the fires are not laid");
        stand(ann, live, lee(marks.get(0)));
        check(helper, live.use(ann, live.site.world(marks.get(0))), "the stove has no click");
        check(helper, flame(live), "no flame is carried");
        // Behind the stove's wall: long past two gusts.
        ask.ticks(ann, 500);
        check(helper, flame(live), "the wall does not keep the flame");
        // In the open, north of the last wall.
        Vec3 open = lee(marks.get(3)).add(8, 0, 0);
        stand(ann, live, open);
        ask.ticks(ann, 400);
        check(helper, !flame(live), "the wind does not have the flame in the open");
        // Back by a fire that burns, it is had again, and the four are lit.
        stand(ann, live, lee(marks.get(0)));
        ask.ticks(ann, 60);
        check(helper, flame(live), "it is not had again");
        for (int i = 1; i < marks.size(); i++) {
            stand(ann, live, lee(marks.get(i)));
            ask.ticks(ann, 2);
            check(helper, lit(live, marks.get(i)), "beacon " + i + " is not lit");
        }
        check(helper, ask.won.equals(List.of(false)), "won " + ask.won + ", and the flame went out once");
        check(helper, !flame(live), "the flame stays after it is won");
        // Once more, without ever going out.
        for (int i = 1; i < marks.size(); i++) live.set(marks.get(i), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        Ask clean = new Ask(live, SubagentKind.DRAGON);
        stand(ann, live, lee(marks.get(0)));
        live.use(ann, live.site.world(marks.get(0)));
        for (int i = 1; i < marks.size(); i++) {
            stand(ann, live, lee(marks.get(i)));
            clean.ticks(ann, 200);
        }
        check(helper, clean.won.equals(List.of(true)), "no flourish for a flame that never went out: " + clean.won);
    }

    private static void storm(GameTestHelper helper, LiveSite live, ServerPlayer ann) {
        Ask ask = new Ask(live, SubagentKind.STORM);
        List<BlockPos> sockets = ask.spot.marks();
        check(helper, sockets.size() == 3, "not three masts");
        for (BlockPos socket : sockets) climbs(helper, live, socket);
        Vec3 boards = Vec3.atBottomCenterOf(ask.spot.home());
        stand(ann, live, boards);
        ask.ticks(ann, 2);
        // Up in the air over the deck, and down again.
        stand(ann, live, boards.add(0, 20, 0));
        ann.setOnGround(false);
        ask.ticks(ann, 1);
        stand(ann, live, boards.add(0, 12, 0));
        ann.setOnGround(false);
        ask.ticks(ann, 1);
        check(helper, ann.position().distanceTo(live.site.world(boards)) < 1, "a fall is not caught: " + ann.position().subtract(live.site.world(boards)));
        for (BlockPos socket : sockets) {
            check(helper, live.use(ann, live.site.world(socket)), "a socket has no click");
            check(helper, live.level.getBlockState(live.site.world(socket.above())).is(Blocks.LIGHTNING_ROD), "no rod is raised");
        }
        check(helper, ann.hasEffect(MobEffects.SLOW_FALLING), "no way down");
        check(helper, ask.won.equals(List.of(false)), "won " + ask.won + " after a fall");
        ann.removeAllEffects();
        for (BlockPos socket : sockets) live.set(socket.above(), Blocks.AIR.defaultBlockState());
        Ask clean = new Ask(live, SubagentKind.STORM);
        stand(ann, live, boards);
        clean.ticks(ann, 2);
        for (BlockPos socket : sockets) live.use(ann, live.site.world(socket));
        check(helper, clean.won.equals(List.of(true)), "no flourish without a fall: " + clean.won);
    }

    /** Down from the mast head: every ladder of the three has its rungs without a gap, and wood behind each. */
    private static void climbs(GameTestHelper helper, LiveSite live, BlockPos socket) {
        int ladders = 0;
        for (BlockPos at : BlockPos.betweenClosed(socket.offset(0, -60, -16), socket.offset(0, 2, 0))) {
            var state = live.level.getBlockState(live.site.world(at));
            if (!(state.getBlock() instanceof LadderBlock)) continue;
            ladders++;
            check(helper, state.canSurvive(live.level, live.site.world(at)), "a rung at " + at.toShortString() + " hangs on nothing");
        }
        check(helper, ladders > 20, "only " + ladders + " rungs under " + socket.toShortString());
    }
}
