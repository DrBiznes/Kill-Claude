package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.physics.page.Puzzle;
import com.killclaude.physics.page.Turning;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The numbers of a turning page, without a world. A robot rides the real one: {@code PageScript}. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class PageGameTests {
    private PageGameTests() {}

    /** How far a point is from the leaf when that stands at an angle. */
    private static double off(double x, double y, double angle) {
        double out = x * Math.cos(angle) + y * Math.sin(angle), over = -x * Math.sin(angle) + y * Math.cos(angle);
        return Math.hypot(Math.max(0, Math.max(out - Turning.OUTER, Turning.INNER - out)), Math.max(0, Math.abs(over) - Turning.HALF_THICK));
    }

    /** The leaf passes under everything it has thrown, wherever that stood, also when the leaf is seen a little late. */
    @GameTest(template = "empty")
    public static void pageThrowsClear(GameTestHelper helper) {
        for (double from = Turning.INNER + 0.4; from < Turning.OUTER; from += 0.5) {
            for (double ticks = 1; ticks < Turning.TICKS - 2; ticks += 0.25) {
                double round = Turning.round(ticks), angle = Turning.angle((ticks - Turning.AHEAD) / 20);
                double thing = off(from * Math.cos(round) - Math.sin(round), from * Math.sin(round) + Math.cos(round) + Turning.lift(ticks, 2), angle);
                if (thing < 0.95) helper.fail("a crate from " + from + " is " + thing + " from the leaf after " + ticks + " ticks");
                for (int late = 0; late <= 6; late += 2) {
                    double seen = Turning.angle((ticks - Turning.AHEAD - late) / 20), least = 9;
                    // Somebody goes the same way across, without the turn.
                    double x = from * Math.cos(round), y = Turning.HALF_THICK + Turning.lift(ticks, 0) - 6 * Math.sin(round);
                    for (double up = 0; up <= 1.8; up += 0.9) least = Math.min(least, off(x, y + up, seen));
                    if (ticks > 2 && least < 0.4) helper.fail("somebody from " + from + " is " + least + " from the leaf after " + ticks + " ticks, seen " + late + " late");
                }
            }
        }
        if (Turning.angle(Turning.LIFT + Turning.OVER) != Math.PI || (Turning.LIFT + Turning.OVER) * 20 + Turning.AHEAD > Turning.TICKS) helper.fail("the leaf isn't down before they are");
        helper.succeed();
    }

    /** Every page room can be solved, in as many steps as the script beside the brief says. */
    @GameTest(template = "empty")
    public static void pageRoomsSolve(GameTestHelper helper) {
        int[] steps = {6, 12, 12};
        for (int i = 0; i < Puzzle.ALL.size(); i++) {
            var way = Puzzle.ALL.get(i).solve();
            if (way == null || way.size() != steps[i]) helper.fail(Puzzle.ALL.get(i).name() + " takes " + (way == null ? "for ever" : way.size() + " steps"));
        }
        helper.succeed();
    }
}
