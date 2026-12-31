package com.killclaude.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.physics.SableBridge;
import com.killclaude.utility.UtilityModule;
import com.killclaude.utility.launchpad.Prop;
import com.killclaude.utility.pushtoprod.Racks;
import java.util.UUID;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Push to Prod (docs/UTILITIES.md). */
@GameTestHolder(KillClaude.MODID)
public final class PushToProdGameTests {
    private PushToProdGameTests() {}

    private static final BlockPos AT = new BlockPos(0, 112, -10);

    /** A warning with no harm in it, then the hit, then a loose rack that presses no plate, leaves no block and goes. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "utility_push_to_prod", timeoutTicks = 260)
    public static void rackCrashesAndGoes(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        s.sheetNoCrit();
        s.cannotDie();
        helper.onEachTick(s::tick);
        LivingEntity target = s.enemy(KcIds.id("spinner"), new Vec3(0, 1, 8));
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        target.setHealth(1000);
        ItemStack stack = new ItemStack(UtilityModule.PUSH_TO_PROD.get(), 2);
        UUID[] body = new UUID[1];
        helper.runAtTickTime(5, () -> {
            s.player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            s.player.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
            UtilityModule.PUSH_TO_PROD.get().press(s.player, stack, false);
            s.check(Racks.count(s.player) == 1 && stack.getCount() == 1, "no rack was marked, " + stack.getCount() + " left");
        });
        helper.runAtTickTime(5 + Racks.WARNING - 4, () -> s.near(target.getHealth(), 1000, "hurt during the warning"));
        helper.runAtTickTime(5 + Racks.WARNING + Racks.FALL + 4, () -> {
            s.near(1000 - target.getHealth(), Racks.DAMAGE, "the crash");
            s.check(Racks.bodies(s.player).size() == 1, "no body");
            body[0] = Racks.bodies(s.player).getFirst();
            s.check(SableBridge.exists(s.level, body[0]) && SableBridge.pressesNothing(body[0]), "the body is missing or holds down plates");
            s.near(SableBridge.mass(s.level, body[0]), Racks.MASS, "its mass");
            s.check(BlockPos.betweenClosedStream(s.base.offset(-3, 1, 5), s.base.offset(3, 6, 11)).allMatch(p -> s.level.getBlockState(p).isAir()), "blocks left in the world");
            target.discard();
            SableBridge.addVelocity(s.level, body[0], new Vec3(5, 2, 0));
        });
        double[] x = new double[1];
        helper.runAtTickTime(5 + Racks.WARNING + Racks.FALL + 5, () -> x[0] = SableBridge.position(s.level, body[0]).x);
        helper.runAtTickTime(5 + Racks.WARNING + Racks.FALL + 25, () -> s.check(SableBridge.position(s.level, body[0]).x > x[0] + 0.5, "it could not be pushed"));
        helper.runAtTickTime(5 + Racks.WARNING + Racks.FALL + Racks.STAYS + 6, () -> {
            s.check(Racks.count(s.player) == 0 && !SableBridge.exists(s.level, body[0]), "the rack never went");
            s.done();
        });
    }

    /** No room under a low ceiling; under a higher one it starts below it; and it all goes with its owner. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "utility_push_to_prod_room", timeoutTicks = 160)
    public static void rackNeedsRoom(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        helper.onEachTick(s::tick);
        Vec3 spot = Vec3.atLowerCornerOf(s.base).add(0.5, 1, 6.5);
        ItemStack stack = new ItemStack(UtilityModule.PUSH_TO_PROD.get(), 2);
        ceiling(s, 3);
        helper.runAtTickTime(5, () -> {
            s.player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            s.player.lookAt(EntityAnchorArgument.Anchor.EYES, spot);
            UtilityModule.PUSH_TO_PROD.get().press(s.player, stack, false);
            s.check(Racks.count(s.player) == 0 && stack.getCount() == 2, "marked with no room to fall");
            ceiling(s, -1);
            ceiling(s, 5);
        });
        helper.runAtTickTime(25, () -> {
            UtilityModule.PUSH_TO_PROD.get().press(s.player, stack, false);
            s.check(Racks.count(s.player) == 1, "no rack under a ceiling four blocks up");
            var props = s.level.getEntitiesOfClass(Display.class, new AABB(s.base).inflate(20), e -> e.getTags().contains(Prop.TAG));
            s.check(props.size() == 4 && props.stream().allMatch(p -> p.getY() < s.base.getY() + 5), "it does not hang under the ceiling");
        });
        UUID[] body = new UUID[1];
        helper.runAtTickTime(25 + Racks.WARNING + Racks.FALL + 4, () -> {
            s.check(Racks.bodies(s.player).size() == 1, "no body under the ceiling");
            body[0] = Racks.bodies(s.player).getFirst();
            helper.getLevel().getServer().getPlayerList().remove(s.player);
        });
        helper.runAtTickTime(25 + Racks.WARNING + Racks.FALL + 8, () -> {
            s.check(Racks.count(s.player) == 0 && !SableBridge.exists(s.level, body[0]), "the rack outlived its owner");
            ceiling(s, -1);
            s.done();
        });
    }

    /** Stone this many blocks over the floor around the spot; -1 takes both back. */
    private static void ceiling(Stage s, int up) {
        for (int x = -3; x <= 3; x++) {
            for (int z = 3; z <= 10; z++) {
                if (up < 0) {
                    for (int y : new int[] {3, 5}) s.level.setBlock(s.base.offset(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                } else {
                    s.level.setBlock(s.base.offset(x, up, z), Blocks.STONE.defaultBlockState(), 3);
                }
            }
        }
    }
}
