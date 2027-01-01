package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;
import static com.killclaude.dev.TestKit.leave;

import com.killclaude.KillClaude;
import com.killclaude.layout.Layers;
import com.killclaude.meta.Profiles;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.SiteStamper;
import com.killclaude.run.Run;
import com.killclaude.run.TestRun;
import com.killclaude.subagent.RanchBook;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.Wanted;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.jetbrains.annotations.Nullable;

/** The Sprout's quest in the real Terraces, and the wanted board's choice (docs/SUBAGENTS.md §4). */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class SproutQuestGameTests {
    private SproutQuestGameTests() {}

    @GameTest(template = "empty", batch = "quest_sprout", timeoutTicks = 3000)
    public static void sproutSluices(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Site site = Levels.get("terraces").join();
        Site.Quest spot = site.quests.stream().filter(one -> one.id().equals("sprout")).findFirst().orElseThrow();
        List<BlockPos> marks = spot.marks();
        BlockPos middle = site.world(spot.home());
        for (int x = (middle.getX() >> 4) - 3; x <= (middle.getX() >> 4) + 2; x++) {
            for (int z = (middle.getZ() >> 4) - 3; z <= (middle.getZ() >> 4) + 2; z++) {
                level.getChunk(x, z);
                level.setChunkForced(x, z, true);
            }
        }
        new SiteStamper(level, site).work(Long.MAX_VALUE / 2);
        Path save;
        try {
            save = Files.createTempDirectory("kc_sprout").resolve("run.dat");
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        TestRun run = TestRun.begin(level, Layers.ofMap("terraces").id(), site, Map.of(), save);
        LiveSite live = run.run.hub();
        ServerPlayer ann = TestKit.fakePlayer(level);
        check(helper, run.join(ann), "nobody gets in");
        int[] done = {0, 0};
        QuestContext context = new QuestContext() {
            public Run run() {
                return run.run;
            }

            public LiveSite live() {
                return live;
            }

            public Site.Quest spot() {
                return spot;
            }

            public @Nullable Vec3 pet() {
                return null;
            }

            public void say(Component line) {}

            public void done(ServerPlayer who, boolean flourish) {
                done[0]++;
                if (flourish) done[1]++;
            }
        };
        QuestRun slow = Quests.of(SubagentKind.SPROUT).start(context);
        slow.put();
        java.util.function.IntConsumer lever = i -> check(helper, live.use(ann, site.world(marks.get(i))), "lever " + i + " does nothing");
        java.util.function.IntSupplier water = () -> {
            int count = 0;
            for (BlockPos at : BlockPos.betweenClosed(middle.offset(-6, -2, -17), middle.offset(0, 8, 2))) if (level.getBlockState(at).is(Blocks.WATER)) count++;
            return count;
        };
        int cistern = water.getAsInt();
        check(helper, cistern == 4, "the cistern holds " + cistern);
        // From the bottom: nothing flows.
        lever.accept(2);
        check(helper, water.getAsInt() == cistern, "water below a shut sluice");
        lever.accept(0);
        check(helper, water.getAsInt() == cistern + 3 && done[0] == 0, "first trough: " + water.getAsInt());
        lever.accept(0);
        check(helper, water.getAsInt() == cistern, "shut again, and it still holds " + water.getAsInt());
        lever.accept(0);
        // Long enough for loose water to have run, and the flourish to be gone.
        helper.runAfterDelay(950, () -> {
            check(helper, water.getAsInt() == cistern + 3, "the water moved: " + water.getAsInt());
            lever.accept(1);
            check(helper, done[0] == 1 && done[1] == 0, "slow: done " + done[0] + ", flourish " + done[1]);
            check(helper, water.getAsInt() == cistern + 9, "all open: " + water.getAsInt());
            check(helper, level.getBlockState(site.world(marks.get(12))).is(Blocks.PINK_TULIP) || level.getBlockState(site.world(marks.get(12))).is(Blocks.PINK_PETALS), "no bloom");
        });
        helper.runAfterDelay(1100, () -> {
            check(helper, water.getAsInt() == cistern + 9, "leaked: " + water.getAsInt());
            slow.close();
            for (int i = 0; i < 12; i++) live.set(marks.get(i < 6 ? i : 6 + i % 6), site.authored(marks.get(i < 6 ? i : 6 + i % 6)));
            for (int i = 6; i < 12; i += 2) for (BlockPos cell : BlockPos.betweenClosed(marks.get(i), marks.get(i + 1))) live.set(cell.immutable(), Blocks.AIR.defaultBlockState());
            QuestRun quick = Quests.of(SubagentKind.SPROUT).start(context);
            quick.put();
            for (int i = 0; i < 3; i++) lever.accept(i);
            check(helper, done[0] == 2 && done[1] == 1, "quick: done " + done[0] + ", flourish " + done[1]);
            quick.close();
            run.end();
            leave(ann);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = "quest_sprout", timeoutTicks = 100)
    public static void wantedIsKept(GameTestHelper helper) {
        ServerPlayer ann = TestKit.fakePlayer(helper.getLevel());
        helper.runAfterDelay(5, () -> {
            RanchBook.want(ann, "sprout");
            check(helper, Profiles.get(ann, Wanted.PART).kind().equals("sprout"), "not kept");
            RanchBook.want(ann, "nonsense");
            check(helper, Profiles.get(ann, Wanted.PART).kind().equals("sprout"), "a kind there isn't was taken");
            RanchBook.want(ann, "fork");
            check(helper, Profiles.get(ann, Wanted.PART).kind().equals("fork"), "the Fork can't be asked for");
            RanchBook.want(ann, "search");
            check(helper, Profiles.get(ann, Wanted.PART).kind().equals("search"), "not changed");
            RanchBook.want(ann, "search");
            check(helper, Profiles.get(ann, Wanted.PART).kind().isEmpty(), "the same again keeps it");
            leave(ann);
            helper.succeed();
        });
    }
}
