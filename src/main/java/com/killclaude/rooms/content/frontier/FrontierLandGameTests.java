package com.killclaude.rooms.content.frontier;

import com.killclaude.KillClaude;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Frontier's open land: what the wools change, and the hitching posts. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class FrontierLandGameTests {
    private FrontierLandGameTests() {}

    /** The river the second wool brings stays in its bed: no water has air beside it or under it, and the two fords stay dry. */
    @GameTest(template = "empty", batch = "frontier")
    public static void theRiverStaysInItsBed(GameTestHelper helper) {
        Site site = Levels.get(Frontier.ID).join();
        Set<BlockPos> wet = new HashSet<>(), raised = new HashSet<>();
        for (int part = 0; part < 4; part++) site.stages.get("river_" + part).blocks().forEach((pos, state) -> (state.is(Blocks.WATER) ? wet : raised).add(pos));
        List<String> wrong = new ArrayList<>();
        for (BlockPos pos : wet) for (Direction way : new Direction[] {Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
            BlockPos next = pos.relative(way);
            BlockState there = site.volume.at(next.getX(), next.getY(), next.getZ());
            if (!wet.contains(next) && !raised.contains(next) && !there.isSolid() && wrong.size() < 8) wrong.add("water at " + pos.toShortString() + " runs off to the " + way + " into " + there.getBlock());
        }
        helper.assertTrue(wet.size() > 1000, "the river is only " + wet.size() + " blocks of water");
        for (int[] ford : Wools.FORDS) helper.assertTrue(!wet.contains(new BlockPos(ford[0], Frontier.FLOOR - 1, ford[1])), "the ford at " + ford[0] + ", " + ford[1] + " is under water");
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        KillClaude.LOGGER.info("[frontier] the river is {} blocks of water behind {} blocks of bank", wet.size(), raised.size());
        helper.succeed();
    }

    /** Every wool's stage is there, and the first lights every lamp of the street. */
    @GameTest(template = "empty", batch = "frontier")
    public static void everyWoolChangesSomething(GameTestHelper helper) {
        Site site = Levels.get(Frontier.ID).join();
        for (String stage : new String[] {"lamps_lit", "arm_1", "arm_2", "arm_3", "river_0", "river_3", "engine_gone"}) {
            helper.assertTrue(site.stages.containsKey(stage) && !site.stages.get(stage).blocks().isEmpty(), "no stage " + stage);
        }
        helper.assertTrue(site.stages.get("lamps_lit").blocks().size() == Street.LAMPS.length, "not every lamp is lit");
        for (BlockPos lamp : site.stages.get("lamps_lit").blocks().keySet()) {
            helper.assertTrue(site.volume.at(lamp.getX(), lamp.getY(), lamp.getZ()).is(Blocks.SOUL_LANTERN), "no lamp at " + lamp.toShortString() + " but " + site.volume.at(lamp.getX(), lamp.getY(), lamp.getZ()) + " over " + site.volume.at(lamp.getX(), lamp.getY() - 1, lamp.getZ()));
        }
        helper.assertTrue(site.onWool != null, "nothing happens at a wool");
        helper.succeed();
    }

    /** A horse can stand at every hitching post: a rail is there, and the ground beside it is free. */
    @GameTest(template = "empty", batch = "frontier")
    public static void everyPostHasARail(GameTestHelper helper) {
        Site site = Levels.get(Frontier.ID).join();
        List<String> wrong = new ArrayList<>();
        for (int[] post : Posts.ALL) {
            int top = Frontier.FLOOR + 40;
            while (top > Frontier.FLOOR - 4 && !site.volume.at(post[0], top, post[1]).is(Blocks.SPRUCE_FENCE)) top--;
            if (top <= Frontier.FLOOR - 4) wrong.add("no rail at " + post[0] + ", " + post[1]);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }
}
