package com.killclaude.utility.thermalpaste;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.status.Status;
import com.killclaude.combat.status.Statuses;
import com.killclaude.utility.UtilityModule;
import com.killclaude.utility.logicbomb.UtilityBench;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Thermal Paste (docs/UTILITIES.md). */
@GameTestHolder(KillClaude.MODID)
public final class ThermalPasteGameTests {
    private ThermalPasteGameTests() {}

    private static final BlockPos AT = new BlockPos(-20, 102, -20);

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "thermal_paste_floor", timeoutTicks = 300)
    public static void thePuddleSpreadsSlowsAndBurns(GameTestHelper helper) {
        UtilityBench b = new UtilityBench(helper, AT);
        LivingEntity near = b.enemy(KcIds.TOKEN, b.at(0, 0, 4), false);
        LivingEntity far = b.enemy(KcIds.TOKEN, b.at(0, 0, 11), false);
        b.hold(new ItemStack(UtilityModule.THERMAL_PASTE.get(), 1));
        helper.startSequence()
                .thenExecuteAfter(5, () -> b.click(b.at(0, -0.5, 3), false))
                .thenExecuteAfter(60, () -> {
                    var puddles = b.level.getEntities(ThermalPasteItem.PASTE.get(), e -> e.distanceToSqr(near) < 100);
                    b.check(puddles.size() == 1 && puddles.get(0).radius() > ThermalPasteEntity.RADIUS - 0.1, "a full puddle: " + puddles);
                    b.check(b.player.getMainHandItem().isEmpty(), "used up");
                    b.check(near.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && Statuses.has(near, Status.BURN), "slowed and burning");
                    b.check(near.getHealth() <= 500 - ThermalPasteEntity.BURN_PER_SECOND, "hurt by it: " + near.getHealth());
                    b.check(far.getHealth() == 500 && !Statuses.has(far, Status.BURN), "not the one far off");
                    b.check(b.player.getHealth() == 1000 && !b.player.isOnFire(), "nor the thrower");
                })
                .thenExecuteAfter(ThermalPasteEntity.LIFE - 40, () -> {
                    b.check(b.level.getEntities(ThermalPasteItem.PASTE.get(), e -> e.distanceToSqr(near) < 100).isEmpty(), "it dries up");
                    b.done();
                });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "thermal_paste_wall", timeoutTicks = 200)
    public static void onAWallItRunsDownToTheFloor(GameTestHelper helper) {
        UtilityBench b = new UtilityBench(helper, AT);
        for (int x = -2; x <= 2; x++) for (int y = 1; y <= 4; y++) b.level.setBlock(AT.offset(x, y, 5), Blocks.STONE.defaultBlockState(), 3);
        b.hold(new ItemStack(UtilityModule.THERMAL_PASTE.get(), 2));
        helper.startSequence()
                .thenExecuteAfter(5, () -> b.click(b.at(0, 2, 4.5), false))
                .thenExecuteAfter(40, () -> {
                    var puddles = b.level.getEntities(ThermalPasteItem.PASTE.get(), e -> e.distanceToSqr(b.at(0, 0, 4)) < 100);
                    b.check(puddles.size() == 1 && puddles.get(0).radius() > 0 && Math.abs(puddles.get(0).getY() - b.at(0, 0, 0).y) < 0.2,
                            "a puddle under the wall: " + puddles);
                    for (int x = -2; x <= 2; x++) for (int y = 1; y <= 4; y++) b.level.setBlock(AT.offset(x, y, 5), Blocks.AIR.defaultBlockState(), 3);
                    b.done();
                });
    }
}
