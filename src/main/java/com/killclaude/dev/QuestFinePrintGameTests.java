package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.rooms.content.fine_print.InkBlotEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Levels;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.jetbrains.annotations.Nullable;

/** The Parry and Search quests of The Fine Print (docs/SUBAGENTS.md §4), played on the real level with a stand-in for the lost one. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class QuestFinePrintGameTests {
    private QuestFinePrintGameTests() {}

    private static final String BATCH = "quest_fine_print";

    /** Stands in for the lost one: says nothing, and remembers that the quest was won. */
    private static final class Stage implements QuestContext {
        final TestRun run;
        final Site.Quest spot;
        final ServerPlayer player;
        final QuestRun quest;
        int wins;
        boolean flourish;

        Stage(GameTestHelper helper, SubagentKind kind) {
            ServerLevel level = helper.getLevel();
            Site site = Levels.get("fine_print").join();
            spot = site.quests.stream().filter(one -> one.id().equals(kind.id())).findFirst().orElseThrow();
            List<BlockPos> used = new ArrayList<>(spot.marks());
            used.add(spot.home());
            for (BlockPos p : used) {
                BlockPos at = site.world(p);
                for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) level.setChunkForced((at.getX() >> 4) + x, (at.getZ() >> 4) + z, true);
            }
            new SiteStamper(level, site).work(Long.MAX_VALUE / 2);
            Path save;
            try {
                save = Files.createTempDirectory("kc_quest").resolve("run.dat");
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            run = TestRun.begin(level, "fine_print", site, Map.of(), save);
            player = TestKit.fakePlayer(level);
            check(helper, run.join(player), "nobody gets in");
            quest = Quests.of(kind).start(this);
            quest.put();
        }

        Vec3 feet(int mark) {
            return live().site.world(Vec3.atBottomCenterOf(spot.marks().get(mark)));
        }

        void stand(Vec3 at) {
            player.teleportTo(at.x, at.y, at.z);
        }

        @Override
        public Run run() {
            return run.run;
        }

        @Override
        public LiveSite live() {
            return run.run.hub();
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
            if (wins++ == 0) this.flourish = flourish;
            quest.close();
        }

        void end() {
            quest.close();
            TestKit.leave(player);
            run.end();
        }
    }

    private static @Nullable InkBlotEntity blot(Stage s) {
        Vec3 mat = s.feet(1);
        List<InkBlotEntity> found = s.player.serverLevel().getEntitiesOfClass(InkBlotEntity.class, new AABB(mat, mat).inflate(24, 10, 12), e -> !e.isRemoved());
        return found.isEmpty() ? null : found.getFirst();
    }

    /** Ticks the quest until {@code until} says so, at most so often. */
    private static boolean play(Stage s, int most, java.util.function.BooleanSupplier until) {
        for (int i = 0; i < most; i++) {
            if (until.getAsBoolean()) return true;
            s.quest.tick(List.of(s.player));
        }
        return until.getAsBoolean();
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void parryCleanIsTheFlourish(GameTestHelper helper) {
        parry(helper, false);
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void parryAfterAMissIsWonPlain(GameTestHelper helper) {
        parry(helper, true);
    }

    private static void parry(GameTestHelper helper, boolean missFirst) {
        Stage s = new Stage(helper, SubagentKind.PARRY);
        Vec3 mat = s.feet(1);
        s.stand(mat);
        s.player.setYRot(90);
        // The entities of far chunks are there a few ticks after they are asked for.
        helper.runAfterDelay(40, () -> {
            if (missFirst) {
                check(helper, play(s, 100, () -> blot(s) != null), "nothing is flung");
                check(helper, play(s, 100, () -> blot(s) == null), "the blot never lands");
                check(helper, s.wins == 0, "won by being hit");
            }
            for (int i = 0; i < 5; i++) {
                check(helper, play(s, 100, () -> blot(s) != null), "no blot " + i);
                InkBlotEntity blot = blot(s);
                // It comes within a swing of somebody on the mat.
                check(helper, play(s, 100, () -> blot.distanceTo(s.player) < 2.8), "it never comes near");
                check(helper, KitTargeting.isValidTarget(s.player, blot), "no weapon aims at it");
                check(helper, KitTargeting.cone(s.player, 4, 120).contains(blot), "a swing does not reach it, " + blot.position().subtract(s.player.position()));
                // A bare hand.
                s.player.resetAttackStrengthTicker();
                s.player.attack(blot);
                check(helper, blot.struck() == s.player, "a hand does not count");
                check(helper, play(s, 100, () -> blot.isRemoved() || s.wins > 0), "it never goes");
            }
            check(helper, s.wins == 1, "five blots and " + s.wins + " wins");
            check(helper, s.flourish != missFirst, "flourish is " + s.flourish);
            check(helper, blot(s) == null, "a blot is left");
            s.end();
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void searchFindsThreePagesAndCleansUp(GameTestHelper helper) {
        Stage s = new Stage(helper, SubagentKind.SEARCH);
        LiveSite live = s.live();
        ServerLevel level = helper.getLevel();
        for (int i = 0; i < 6; i++) {
            BlockPos at = live.site.world(s.spot.marks().get(i));
            boolean page = i % 2 == 1;
            check(helper, level.getBlockState(at).is(page ? Blocks.WHITE_CARPET : Blocks.LECTERN), "mark " + i + " holds " + level.getBlockState(at));
            check(helper, i == 5 || !level.getBlockState(live.site.world(s.spot.marks().get(i + 1))).is(Blocks.WHITE_CARPET) || page, "the next page is out before the note is read");
            check(helper, live.use(s.player, at), "a click on mark " + i + " does nothing");
            if (!page) check(helper, live.use(s.player, at), "a note cannot be read twice");
        }
        check(helper, s.wins == 1 && s.flourish, s.wins + " wins, flourish " + s.flourish);
        for (BlockPos p : s.spot.marks()) check(helper, level.getBlockState(live.site.world(p)) == live.site.authored(p), "something is left at " + p.toShortString());
        s.end();
        helper.succeed();
    }

    /** Slow is won too, without the flourish. Walking up does as well as a click. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void searchSlowHasNoFlourish(GameTestHelper helper) {
        Stage s = new Stage(helper, SubagentKind.SEARCH);
        LiveSite live = s.live();
        live.use(s.player, live.site.world(s.spot.marks().get(0)));
        for (int i = 0; i < 2500; i++) s.quest.tick(List.of());
        for (int i = 1; i < 6 && s.wins == 0; i++) {
            s.stand(s.feet(i));
            s.quest.tick(List.of(s.player));
        }
        check(helper, s.wins == 1 && !s.flourish, s.wins + " wins, flourish " + s.flourish);
        s.end();
        helper.succeed();
    }
}
