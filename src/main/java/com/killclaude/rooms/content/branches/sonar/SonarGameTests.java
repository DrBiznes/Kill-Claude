package com.killclaude.rooms.content.branches.sonar;

import com.killclaude.KillClaude;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What makes Sonar's rooms puzzles, by their numbers. That they can be done on foot is the robot's work ({@code SonarRobot}). */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class SonarGameTests {
    private SonarGameTests() {}

    /** Blocks per tick. */
    private static final double WALK = 0.2158, RUN = 0.2806;

    @GameTest(template = "empty")
    public static void sonarTunesHaveOneAnswer(GameTestHelper helper) {
        int both = SonarTune.solutions().size();
        helper.assertTrue(both == 1, both + " arrangements play both tunes");
        helper.assertFalse(SonarTune.plays(0, SonarTune.start()) || SonarTune.plays(1, SonarTune.start()), "a tune is right from the start");
        helper.succeed();
    }

    /** Who walks gets over the first half, and to the bell halfway and on from there. Without that bell not even a runner gets across. */
    @GameTest(template = "empty")
    public static void sonarBridgeNeedsTheBellHalfway(GameTestHelper helper) {
        List<Vec3> first = SonarBridge.walk(false), second = SonarBridge.walk(true);
        helper.assertTrue(late(SonarBridge.START, first, WALK) < 0, "nobody can walk the first half");
        helper.assertTrue(late(SonarBridge.ISLAND, second.subList(0, 4), WALK) < 0, "nobody can walk to the bell halfway");
        helper.assertTrue(late(SonarBridge.HALFWAY, second.subList(4, second.size()), WALK) < 0, "nobody can walk on from the bell halfway");
        helper.assertTrue(late(SonarBridge.ISLAND, second, RUN) > 0, "the bell halfway isn't needed");
        helper.succeed();
    }

    /** How many ticks after a tile has gone somebody gets to it, for the worst of them. */
    private static double late(BlockPos bell, List<Vec3> way, double speed) {
        Vec3 at = new Vec3(bell.getX() + 0.5, 1, bell.getZ() + 0.5);
        double walked = 0, worst = -999;
        for (Vec3 tile : way) {
            walked += at.distanceTo(tile);
            at = tile;
            worst = Math.max(worst, walked / speed - Vec3.atCenterOf(bell).distanceTo(tile.subtract(0, 0.5, 0)) / Sonar.BRIDGE_SPEED - SonarWave.LIT);
        }
        return worst;
    }

    /** The way over the copy goes from tile to tile, and read as a picture that isn't mirrored it leads into the water. */
    @GameTest(template = "empty")
    public static void sonarCopyIsMirrored(GameTestHelper helper) {
        List<Vec3> way = SonarCopy.walk();
        for (int i = 1; i < way.size(); i++) helper.assertTrue(way.get(i).distanceTo(way.get(i - 1)) < 2.1, "a gap before tile " + i);
        boolean wrong = false;
        for (int row = 0; row < SonarCopy.ROWS; row++) for (int column = 0; column < SonarCopy.COLUMNS; column++) {
            wrong |= SonarCopy.holds(row, column) && !SonarCopy.holds(row, SonarCopy.COLUMNS - 1 - column);
        }
        helper.assertTrue(wrong, "the picture is its own mirror image");
        helper.succeed();
    }
}
