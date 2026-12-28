package com.killclaude.rooms.content.frontier;

import com.killclaude.KillClaude;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Frontier's land and its games, as far as they can be checked without anybody riding. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class FrontierGameTests {
    private FrontierGameTests() {}

    /** Every heat's line lies on ground a horse can take: nothing in the way but the fences meant to be jumped, and never a step of more than one block. */
    @GameTest(template = "empty", batch = "frontier")
    public static void everyHeatCanBeRidden(GameTestHelper helper) {
        Site site = Levels.get(Frontier.ID).join();
        List<String> wrong = new ArrayList<>();
        for (int heat = 1; heat <= 3; heat++) {
            Course course = Course.heat(heat);
            int last = Integer.MIN_VALUE, fences = 0;
            boolean onFence = false;
            for (double s = 0; s <= course.length(); s += 0.5) {
                double[] at = course.at(s);
                int x = (int) Math.floor(at[0]), z = (int) Math.floor(at[1]), y = Frontier.FLOOR + 4;
                while (y > Frontier.FLOOR - 6 && site.volume.at(x, y, z).getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, net.minecraft.core.BlockPos.ZERO).isEmpty()) y--;
                BlockState top = site.volume.at(x, y, z);
                boolean fence = top.getBlock() instanceof FenceBlock;
                if (fence && !onFence) fences++;
                onFence = fence;
                if (fence) y--;
                if (last != Integer.MIN_VALUE && Math.abs(y - last) > 1 && wrong.size() < 12) wrong.add("heat " + heat + ": a step of " + (y - last) + " at " + x + ", " + z);
                for (int up = fence ? 2 : 1; up <= 3; up++) {
                    if (!site.volume.at(x, y + up, z).getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, net.minecraft.core.BlockPos.ZERO).isEmpty() && wrong.size() < 12) {
                        wrong.add("heat " + heat + ": " + site.volume.at(x, y + up, z).getBlock() + " in the way at " + x + ", " + (y + up) + ", " + z);
                    }
                }
                if (top.is(Blocks.CACTUS) && wrong.size() < 12) wrong.add("heat " + heat + ": a cactus at " + x + ", " + z);
                last = y;
            }
            KillClaude.LOGGER.info("[frontier] heat {}: {} blocks, {} fences on the line, about {} s at a gallop", heat, Math.round(course.length()), fences, Math.round(course.length() / 11.9));
            int want = heat == 2 ? 8 : 0;
            if (fences != want) wrong.add("heat " + heat + " has " + fences + " fences on its line, not " + want);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Somebody who rides the line is counted along it, and somebody who cuts across the infield gains nothing by it. */
    @GameTest(template = "empty", batch = "frontier")
    public static void aShortCutGainsNothing(GameTestHelper helper) {
        Course course = Course.twiceRound();
        double along = 0;
        for (double s = 0; s <= course.length(); s += 0.7) {
            double[] at = course.at(s);
            along = course.follow(along, at[0] + at[3] * 3, at[1] - at[2] * 3);
        }
        helper.assertTrue(along > course.length() - 1, "riding the whole line, three blocks off its middle, only counted " + along + " of " + course.length());
        // From the line straight across the infield to the far straight, and back to the line.
        double cut = 0;
        for (int z = (int) (Ranch.MID_Z + Ranch.BEND); z >= Ranch.MID_Z - Ranch.BEND; z--) cut = course.follow(cut, Ranch.LINE_X, z);
        for (int z = (int) (Ranch.MID_Z - Ranch.BEND); z <= Ranch.MID_Z + Ranch.BEND; z++) cut = course.follow(cut, Ranch.LINE_X, z);
        helper.assertTrue(cut < 8, "crossing the infield and back counted as " + cut + " blocks of the course");
        helper.succeed();
    }

    /** Odds-On's pace is beatable by a gallop with carrots and not by one without, on every heat. */
    @GameTest(template = "empty", batch = "frontier")
    public static void oddsOnIsCloseToAGallop(GameTestHelper helper) {
        for (int heat = 1; heat <= 3; heat++) {
            Course course = Course.heat(heat);
            double along = 0;
            int ticks = 0, burn = 0, rest = 30;
            while (along < course.length()) {
                Course.Stretch kind = course.kind(along);
                if (burn > 0) burn--;
                else if (rest > 0) rest--;
                if (kind == Course.Stretch.ROCKET && burn == 0 && rest == 0) {
                    burn = Derby.BURN;
                    rest = Derby.REST;
                }
                if (kind != Course.Stretch.ROCKET) burn = 0;
                along += (burn > 0 ? Derby.ROCKET : kind == Course.Stretch.SLOW ? Derby.SLOW : Derby.PACE) / 20;
                ticks++;
            }
            double gallop = course.length() / (FrontierHorse.TROT + FrontierHorse.GALLOP) / 43.17 * 20;
            // Six carrots and what grows back: a burst for about a third of the time.
            double carrots = course.length() / ((FrontierHorse.TROT + FrontierHorse.GALLOP + FrontierHorse.BURST / 3) * 43.17) * 20;
            KillClaude.LOGGER.info("[frontier] heat {}: Odds-On {} s, a plain gallop {} s, with carrots {} s", heat, ticks / 20.0, Math.round(gallop) / 20.0, Math.round(carrots) / 20.0);
            helper.assertTrue(ticks < gallop, "heat " + heat + ": a gallop without carrots beats him");
            helper.assertTrue(ticks > carrots, "heat " + heat + ": carrots are not enough to beat him");
        }
        helper.succeed();
    }
}
