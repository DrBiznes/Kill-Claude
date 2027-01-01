package com.killclaude.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.utility.UtilityModule;
import com.killclaude.utility.launchpad.LaunchPads;
import com.killclaude.utility.launchpad.Prop;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Launch Pad (docs/UTILITIES.md). */
@GameTestHolder(KillClaude.MODID)
public final class LaunchPadGameTests {
    private LaunchPadGameTests() {}

    private static final BlockPos AT = new BlockPos(0, 112, -10);

    /** Thrown, it lands, flings a light enemy and a player but no heavy one, the player's landing is free, and it goes by itself. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "utility_launch_pad", timeoutTicks = 400)
    public static void launchPadFlings(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        s.cannotDie();
        helper.onEachTick(s::tick);
        Vec3 spot = Vec3.atLowerCornerOf(s.base).add(0.5, 1, 4.5);
        ItemStack stack = new ItemStack(UtilityModule.LAUNCH_PAD.get(), 3);
        s.player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        s.player.lookAt(EntityAnchorArgument.Anchor.EYES, spot);
        UtilityModule.LAUNCH_PAD.get().press(s.player, stack, false);
        s.check(LaunchPads.count(s.player) == 1 && stack.getCount() == 2, "the throw made " + LaunchPads.count(s.player) + " pads, left " + stack.getCount());
        LivingEntity[] enemies = new LivingEntity[2];
        double[] y = new double[2];
        helper.runAtTickTime(LaunchPads.FLIGHT + 4, () -> {
            enemies[0] = s.enemy(KcIds.id("token"), new Vec3(0.3, 1, 4));
            enemies[1] = s.enemy(KcIds.id("spinner"), new Vec3(-0.3, 1, 4.3));
            for (int i = 0; i < 2; i++) y[i] = enemies[i].getY();
        });
        helper.runAtTickTime(LaunchPads.FLIGHT + 7, () -> {
            s.check(enemies[0].getDeltaMovement().y > 0.3 || enemies[0].getY() > y[0] + 0.5, "the light one was not flung: " + enemies[0].getDeltaMovement());
            s.check(enemies[1].getDeltaMovement().y < 0.2 && enemies[1].getY() < y[1] + 0.5, "the heavy one was flung");
            enemies[0].discard();
            enemies[1].discard();
            s.player.teleportTo(spot.x, spot.y, spot.z);
        });
        helper.runAtTickTime(LaunchPads.FLIGHT + 9, () -> {
            s.check(LaunchPads.soft(s.player), "the player was not flung");
            s.check(CommonHooks.onLivingFall(s.player, 12, 1)[1] == 0, "a fall from the pad hurts");
            s.check(!LaunchPads.soft(s.player) || s.player.position().distanceTo(spot) < 1.5, "the free landing was not used up");
            s.player.teleportTo(spot.x, spot.y, spot.z - 6);
        });
        helper.runAtTickTime(LaunchPads.FLIGHT + LaunchPads.LIFE + 6, () -> {
            s.check(LaunchPads.count(s.player) == 0, "the pad never went");
            s.check(s.level.getEntitiesOfClass(Display.class, new AABB(s.base).inflate(20), e -> e.getTags().contains(Prop.TAG)).isEmpty(), "its block is still there");
            s.done();
        });
    }

    /** Outside a fight it cannot be thrown, at the sky it has no floor, and it goes when its owner does. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "utility_launch_pad_gate", timeoutTicks = 100)
    public static void launchPadOnlyWhereItMay(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        // A cooldown only runs out on a player who ticks.
        helper.onEachTick(s::tick);
        Vec3 spot = Vec3.atLowerCornerOf(s.base).add(0.5, 1, 4.5);
        s.check(!LaunchPads.allowed(helper.getLevel(), spot), "allowed in a world with no fight and no test floor");
        var run = helper.getLevel().getServer().getLevel(KcIds.RUN);
        s.check(run == null || !LaunchPads.allowed(run, spot), "allowed in the run's world with no run");
        ItemStack stack = new ItemStack(UtilityModule.LAUNCH_PAD.get(), 2);
        s.player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        // Open sky over the thrower: what the arena's stand-in has up there is not part of this.
        BlockPos.betweenClosed(s.base.offset(-1, 1, -1), s.base.offset(1, 16, 1)).forEach(p -> s.level.setBlock(p, Blocks.AIR.defaultBlockState(), 3));
        s.player.setXRot(-90);
        UtilityModule.LAUNCH_PAD.get().press(s.player, stack, false);
        s.check(stack.getCount() == 2 && LaunchPads.count(s.player) == 0, "thrown at the sky, it used one up");
        helper.runAtTickTime(20, () -> {
            s.player.lookAt(EntityAnchorArgument.Anchor.EYES, spot);
            UtilityModule.LAUNCH_PAD.get().press(s.player, stack, false);
            s.check(LaunchPads.count(s.player) == 1, "no pad on a test floor");
            helper.getLevel().getServer().getPlayerList().remove(s.player);
        });
        helper.runAtTickTime(24, () -> {
            s.check(LaunchPads.count(s.player) == 0, "the pad outlived its owner");
            s.done();
        });
    }
}
