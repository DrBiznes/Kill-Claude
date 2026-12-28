package com.killclaude.rooms.content.branches.wreck;

import com.killclaude.KillClaude;
import com.killclaude.rooms.level.LevelChecks;
import com.killclaude.rooms.level.Site;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Wreck: its level, its three copies and the ball in the galley. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class WreckGameTests {
    private WreckGameTests() {}

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void wreckChecksPass(GameTestHelper helper) {
        Site site = Wreck.build();
        site.sculpt.connect();
        List<String> problems = LevelChecks.run(site);
        helper.assertTrue(problems.isEmpty(), String.join("; ", problems));
        List<String> unguarded = LevelChecks.unguarded(site);
        helper.assertTrue(unguarded.isEmpty(), String.join("; ", unguarded));
        helper.succeed();
    }

    /** A place in the ship is the same place after any rolls, and the block numbers agree with it. */
    @GameTest(template = "empty")
    public static void wreckCopiesAgree(GameTestHelper helper) {
        for (Side from : Side.values()) for (Side to : Side.values()) for (int u = -Hull.WIDE; u <= Hull.WIDE; u += 3) for (int v = -Hull.HIGH; v <= Hull.HIGH; v += 2) {
            Vec3 at = new Vec3(from.x(u, v) + 0.5, from.y(u, v) + 0.5, 30), there = from.to(to, at);
            helper.assertTrue(there.distanceTo(new Vec3(to.x(u, v) + 0.5, to.y(u, v) + 0.5, 30)) < 1.0e-6, from + " to " + to + " goes wrong at " + u + ", " + v);
            helper.assertTrue(to.to(from, there).distanceTo(at) < 1.0e-6, "no way back from " + to + " to " + from);
        }
        helper.succeed();
    }

    /** The ball takes a few rolls, and nothing anybody does leaves it without a way home. */
    @GameTest(template = "empty")
    public static void wreckBallAlwaysHasAWay(GameTestHelper helper) {
        BallMaze first = new BallMaze();
        first.fresh(Side.KEEL);
        int least = first.solution(Side.KEEL).size();
        helper.assertTrue(least >= 7 && least <= 9, "the ball takes " + least + " rolls");
        record Rolls(List<Integer> ways) {}
        Set<String> seen = new HashSet<>();
        ArrayDeque<Rolls> queue = new ArrayDeque<>(List.of(new Rolls(List.of())));
        while (!queue.isEmpty()) {
            Rolls rolls = queue.poll();
            BallMaze maze = new BallMaze();
            maze.fresh(Side.KEEL);
            Side side = Side.KEEL;
            boolean home = false;
            for (int way : rolls.ways) {
                side = side.after(way);
                BallMaze.Run run = maze.lean(side);
                home = run.home();
                if (run.lost()) maze.fresh(side);
            }
            if (home || !seen.add(maze.ball() + "/" + side)) continue;
            int left = maze.solution(side).size();
            helper.assertTrue(left <= 12, "from " + maze.ball() + " on " + side + " it still takes " + left + " rolls");
            for (int way : new int[] {-1, 1}) {
                if (side.after(way) == null) continue;
                List<Integer> more = new java.util.ArrayList<>(rolls.ways);
                more.add(way);
                queue.add(new Rolls(more));
            }
        }
        helper.succeed();
    }
}
