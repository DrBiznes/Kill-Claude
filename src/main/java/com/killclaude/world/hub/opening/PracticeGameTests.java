package com.killclaude.world.hub.opening;

import com.killclaude.KillClaude;
import com.killclaude.dev.TestKit;
import com.killclaude.rooms.chest.ChestUsePayload;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class PracticeGameTests {
    private PracticeGameTests() {}

    @GameTest(template = "empty")
    public static void practiceChestIsPersonal(GameTestHelper helper) {
        var level = helper.getLevel();
        var first = TestKit.fakePlayer(level);
        var second = TestKit.fakePlayer(level);
        var stranger = TestKit.fakePlayer(level);
        level.setBlockAndUpdate(Practice.POS, Blocks.AIR.defaultBlockState());
        try {
            Practice.beginHere(first);
            Practice.beginHere(second);
            var chest = Practice.chest;
            var spot = Practice.SPOT;
            helper.assertTrue(chest != null, "the practice chest did not appear");
            chest.use(stranger, spot);
            helper.assertTrue(chest.left(spot, stranger.getUUID()).isEmpty(), "an uninvited player opened it");
            chest.use(first, spot);
            helper.assertTrue(chest.left(spot, second.getUUID()).isEmpty(), "the second learner saw the first person's loot");
            chest.use(second, spot);
            for (var learner : java.util.List.of(first, second)) {
                helper.assertTrue(chest.left(spot, learner.getUUID()).getFirst().getCount() == 2, "a learner did not get two items");
                chest.take(learner, spot, ChestUsePayload.ALL);
                helper.assertTrue(learner.getInventory().items.stream().anyMatch(s -> s.getCount() == 2 && Practice.isPractice(s)), "the practice items did not stack");
            }
            Practice.stop(first);
            helper.assertTrue(first.getInventory().items.stream().noneMatch(Practice::isPractice), "the gate left a practice item");
            helper.assertTrue(!level.getBlockState(Practice.POS).isAir(), "one learner removed the other learner's chest");
            Practice.stop(second);
            helper.assertTrue(level.getBlockState(Practice.POS).isAir(), "the last learner left the chest behind");
        } finally {
            Practice.stop(first);
            Practice.stop(second);
            TestKit.leave(first);
            TestKit.leave(second);
            TestKit.leave(stranger);
        }
        helper.succeed();
    }
}
