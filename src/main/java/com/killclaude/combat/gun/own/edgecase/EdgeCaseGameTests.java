package com.killclaude.combat.gun.own.edgecase;

import static com.killclaude.combat.gun.own.GunTests.hold;
import static com.killclaude.combat.gun.own.edgecase.EdgeCaseTuning.*;
import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.own.Charge;
import com.killclaude.combat.gun.own.GunTests;
import com.killclaude.dev.GunRange;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.jetbrains.annotations.Nullable;

/** What Edge Case does. That its damage stays what it was is {@code gun_balance_edge_case}'s to say, and that all its files are there {@code own_gun_edge_case}'s. */
@GameTestHolder(KillClaude.MODID)
public final class EdgeCaseGameTests {
    private EdgeCaseGameTests() {}

    /** Every gun's tests run by themselves, so no other gun's shots are about. */
    private static final String BATCH = "gun_edge_case";

    /** These are the first tests at their spot: its chunks may still be loading, and a shot would hang in the air. The numbers are ticks between two steps. */
    private static void whenItTicks(GameTestHelper helper, GunRange range, Runnable fire, int after, Runnable then) {
        whenItTicks(helper, range, fire, after, then, 0, null);
    }

    private static void whenItTicks(GameTestHelper helper, GunRange range, Runnable fire, int after, Runnable then, int later, @Nullable Runnable last) {
        if (helper.getTick() < 5 || !range.level().isPositionEntityTicking(range.base())) {
            helper.runAfterDelay(1, () -> whenItTicks(helper, range, fire, after, then, later, last));
            return;
        }
        fire.run();
        helper.runAfterDelay(after, then);
        if (last != null) helper.runAfterDelay(after + later, last);
    }

    /** Edge Case: a shot at a wall comes back for the enemy behind the shooter, stronger. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void bankShotFindsEnemy(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 94, -10), -4);
        BlockPos wall = range.base().offset(0, 1, 4);
        BlockPos.betweenClosed(wall.offset(-2, 0, 0), wall.offset(2, 3, 0)).forEach(p -> range.level().setBlock(p, Blocks.STONE.defaultBlockState(), 3));
        // One that a failed run left behind is saved with the test world, and the die would hop to it.
        range.level().getEntitiesOfClass(IronGolem.class, range.player().getBoundingBox().inflate(12, 5, 12), g -> g != range.target()).forEach(IronGolem::discard);
        hold(range, EdgeCase.GUN);
        whenItTicks(helper, range, () -> {
            range.reset();
            check(helper, ArtificeBridge.fireForTest(range.player(), new Vec3(0.2, 0, 1).normalize()), "did not fire");
        }, 10, () -> {
            KillClaude.LOGGER.info("[weapons] edge_case off a wall: {}", range.dealt());
            check(helper, range.dealt() >= 14, "dealt " + range.dealt());
            BlockPos.betweenClosed(wall.offset(-2, 0, 0), wall.offset(2, 3, 0)).forEach(p -> range.level().removeBlock(p, false));
            range.done(helper);
        });
    }

    /** The sixth die shuts the web: the one on most lines takes the knot, the other less, and the lines are gone. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void webSnapsShut(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 110, -10), 4);
        BlockPos.betweenClosed(range.base().offset(-6, 1, 1), range.base().offset(6, 5, 10)).forEach(at -> range.level().removeBlock(at, false));
        IronGolem beside = GunRange.golem(range, 4, 5);
        Charge.set(hold(range, EdgeCase.GUN), WEB_EVERY - 1);
        float[] shot = new float[2];
        whenItTicks(helper, range, () -> {
            range.reset();
            check(helper, range.fire(), "did not fire");
        }, WEB_WAIT - 1, () -> {
            shot[0] = range.dealt();
            shot[1] = GunTests.hurt(beside);
            check(helper, EdgeCase.lines(range.player()) >= 2, "it drew " + EdgeCase.lines(range.player()) + " lines");
        }, WEB_SHUT + 7, () -> {
            float web = range.dealt() - shot[0], other = GunTests.hurt(beside) - shot[1];
            KillClaude.LOGGER.info("[weapons] edge_case web: {} {}, then {} {}", shot[0], shot[1], web, other);
            check(helper, shot[0] > 0 && GunRange.near(shot[1], shot[0], DIE_HOPS * HOP_PART), "the hops did " + shot[1] + " after " + shot[0]);
            // Which of the two has more lines is up to the walls.
            check(helper, GunRange.near(Math.max(web, other), shot[0], WEB_KNOT) && GunRange.near(Math.min(web, other), shot[0], WEB_EACH), "the web did " + web + " and " + other);
            check(helper, EdgeCase.lines(range.player()) == 0, "lines are left");
            beside.discard();
            range.done(helper);
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void edgeCaseSays(GameTestHelper helper) {
        GunTests.says(helper, EdgeCase.GUN, BANK_PER_BOUNCE * 100, WEB_EVERY);
    }
}
