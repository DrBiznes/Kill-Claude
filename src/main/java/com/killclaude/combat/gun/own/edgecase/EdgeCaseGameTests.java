package com.killclaude.combat.gun.own.edgecase;

import static com.killclaude.combat.gun.own.GunTests.hold;
import static com.killclaude.combat.gun.own.edgecase.EdgeCaseTuning.*;
import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.own.GunTests;
import com.killclaude.dev.GunRange;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What Edge Case does. That its damage stays what it was is {@code gun_balance_edge_case}'s to say, and that all its files are there {@code own_gun_edge_case}'s. */
@GameTestHolder(KillClaude.MODID)
public final class EdgeCaseGameTests {
    private EdgeCaseGameTests() {}

    /** Every gun's tests run by themselves, so no other gun's shots are about. */
    private static final String BATCH = "gun_edge_case";

    /** Edge Case: a shot at a wall comes back for the enemy behind the shooter, stronger. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void bankShotFindsEnemy(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 94, -10), -4);
        BlockPos wall = range.base().offset(0, 1, 4);
        BlockPos.betweenClosed(wall.offset(-2, 0, 0), wall.offset(2, 3, 0)).forEach(p -> range.level().setBlock(p, Blocks.STONE.defaultBlockState(), 3));
        hold(range, EdgeCase.GUN);
        helper.runAtTickTime(5, () -> {
            range.reset();
            check(helper, ArtificeBridge.fireForTest(range.player(), new Vec3(0.2, 0, 1).normalize()), "did not fire");
        });
        helper.runAtTickTime(15, () -> {
            KillClaude.LOGGER.info("[weapons] edge_case off a wall: {}", range.dealt());
            check(helper, range.dealt() >= 14, "dealt " + range.dealt());
            BlockPos.betweenClosed(wall.offset(-2, 0, 0), wall.offset(2, 3, 0)).forEach(p -> range.level().removeBlock(p, false));
            range.done(helper);
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void edgeCaseSays(GameTestHelper helper) {
        GunTests.says(helper, EdgeCase.GUN, BANK_PER_BOUNCE * 100);
    }
}
