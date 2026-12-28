package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.combat.Move;
import com.killclaude.rooms.content.sandbox.Sandbox;
import com.killclaude.rooms.level.LevelChecks;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Reachable;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sand.SandModule;
import com.killclaude.rooms.sand.SinkSandBlock;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Sandbox's ground, before its buildings are there. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class SandboxGameTests {
    private SandboxGameTests() {}

    /** What a Leap and a double jump cross, from edge to edge (COMBAT §2.5), with a little to spare. */
    private static final double LEAP = 19;

    /** Every builder gets a plot that is flat, empty and at the end of a way anyone can walk, also without the bridge. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void sandboxPlotsAreReady(GameTestHelper helper) {
        Site bare = Levels.sculpt("sandbox, bare", () -> Sandbox.build(true)).join();
        List<String> problems = LevelChecks.run(bare);
        helper.assertTrue(bare.plots.size() == Sandbox.PLOTS.size(), "the plots are not checked");
        helper.assertTrue(problems.isEmpty(), String.join("; ", problems));
        helper.succeed();
    }

    /** Sand that comes up takes whoever is in it along, and lets them down on top. */
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void sinkingSandLifts(GameTestHelper helper) {
        BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1));
        for (int y = 0; y < 2; y++) helper.getLevel().setBlock(at.above(y), SandModule.SAND.get().defaultBlockState().setValue(SinkSandBlock.PARTS, y == 0 ? 4 : 2), 3);
        ItemEntity thing = new ItemEntity(helper.getLevel(), at.getX() + 0.5, at.getY() + 0.1, at.getZ() + 0.5, new ItemStack(Items.BRICK), 0, 0, 0);
        helper.getLevel().addFreshEntity(thing);
        SinkSandBlock.raise(helper.getLevel(), at, thing);
        helper.runAtTickTime(20, () -> {
            double up = thing.getY() - at.getY();
            thing.discard();
            helper.assertTrue(Math.abs(up - 1.5) < 0.1, "it lies at " + up + " and not on the sand at 1.5");
            helper.succeed();
        });
    }

    /** No secret can be had by speed alone, and each lets you out again without a move (docs/ROOMS_AND_PUZZLES.md §2d). */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void sandboxSecretsTakeAMove(GameTestHelper helper) {
        secretsTakeAMove(helper, Sandbox.build());
    }

    /** For every main area with secrets. It opens the lids of {@code site}, so give it one of its own. */
    public static void secretsTakeAMove(GameTestHelper helper, Site site) {
        BlockPos start = BlockPos.containing(site.arrivals.get("in").pos());
        Reachable fast = new Reachable(site, Reachable.FASTEST, true).flood(start);
        List<BlockPos> ground = fast.all();
        List<String> problems = new ArrayList<>();
        for (Site.Secret secret : site.secrets) {
            BlockPos at = secret.pos();
            if (!fast.standable(at.getX(), at.getY(), at.getZ())) problems.add(secret.id() + " has no room for a chest");
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, 0, -1), at.offset(1, 0, 1))) {
                if (!fast.reached(p)) continue;
                problems.add(secret.id() + " is reached by jumping " + fast.bigJumps(p));
                break;
            }
            if (secret.move() != Move.LEAP) continue;
            // From ground that is no lower, to the edge of the needle's top.
            double gap = ground.stream().filter(p -> p.getY() >= at.getY() && !(Math.abs(p.getX() - at.getX()) <= 3 && Math.abs(p.getZ() - at.getZ()) <= 3)).mapToDouble(p -> Math.hypot(p.getX() - at.getX(), p.getZ() - at.getZ()) - 3).min().orElse(99);
            KillClaude.LOGGER.info("[secrets] {}: {} is {} blocks from the nearest ground as high", site.id, secret.id(), gap);
            if (gap > LEAP) problems.add(secret.id() + " is " + gap + " away, too far for a Leap");
        }
        for (Move way : Move.values()) if (site.secrets.stream().filter(s -> s.move() == way).count() < 2) problems.add("fewer than two secrets for " + way);
        // With the lids gone, as they are once somebody is inside.
        helper.assertTrue(site.lids.size() == site.secrets.stream().filter(s -> s.move() == Move.SLAM).count(), "a secret for a Slam has no lid");
        for (Site.Lid lid : site.lids) for (BlockPos p : lid.cells()) site.sculpt.set(p.getX(), p.getY(), p.getZ(), Sculpt.AIR);
        for (Site.Secret secret : site.secrets) {
            if (!new Reachable(site).flood(secret.pos()).reached(start)) problems.add("there is no way back from " + secret.id());
        }
        helper.assertTrue(problems.isEmpty(), String.join("; ", problems));
        helper.succeed();
    }

    /** Straight from the way in to the castle's hall there is never more than one block to step up. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void sandboxMainPathIsAWalk(GameTestHelper helper) {
        Site site = Levels.get("sandbox").join();
        Reachable feet = new Reachable(site);
        BlockPos at = BlockPos.containing(site.arrivals.get("in").pos());
        for (int z = at.getZ() - 1; z >= 12; z--) {
            BlockPos next = null;
            for (int y = at.getY() + 1; y >= at.getY() - 3 && next == null; y--) if (feet.standable(at.getX(), y, z)) next = new BlockPos(at.getX(), y, z);
            helper.assertTrue(next != null, "the way to the castle stops at " + at.toShortString());
            at = next;
        }
        helper.succeed();
    }
}
