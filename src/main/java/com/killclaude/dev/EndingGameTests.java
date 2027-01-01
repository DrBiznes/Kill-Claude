package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.rooms.content.parked.ending.EndingModule;
import com.killclaude.rooms.content.parked.ending.arm.FirmBlock;
import com.killclaude.rooms.content.parked.ending.arm.FirmRamp;
import com.killclaude.rooms.content.parked.ending.drive.GuardianRideEntity;
import com.killclaude.rooms.content.parked.ending.drive.Machine;
import com.killclaude.rooms.content.parked.ending.drive.Smash;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The parts the end of the game is built from (docs/FINALE.md §3 and §4). */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class EndingGameTests {
    private EndingGameTests() {}

    private static final String BATCH = "ending";

    /** Whichever way the arm points, nobody has to jump on it, there are no holes in it, and it goes all the way up. */
    @GameTest(template = "empty", batch = BATCH)
    public static void theArmCanBeWalked(GameTestHelper helper) {
        for (int yaw = 0; yaw < 360; yaw += 7) {
            Vec3 top = new Vec3(0.5, 72, 0.5), foot = top.add(Vec3.directionFromRotation(0, yaw).scale(24)).subtract(0, 12, 0);
            FirmRamp ramp = new FirmRamp(foot, top, 4);
            Map<BlockPos, BlockState> blocks = ramp.blocks();
            Map<Long, Double> tops = new java.util.HashMap<>();
            blocks.forEach((at, state) -> tops.put(BlockPos.asLong(at.getX(), 0, at.getZ()), at.getY() + state.getValue(FirmBlock.HEIGHT) / 8.0));
            helper.assertTrue(tops.size() == blocks.size(), "two on top of each other at yaw " + yaw);
            double highest = 0;
            for (Map.Entry<Long, Double> one : tops.entrySet()) {
                highest = Math.max(highest, one.getValue());
                for (Direction way : Direction.Plane.HORIZONTAL) {
                    Double next = tops.get(BlockPos.offset(one.getKey(), way));
                    helper.assertTrue(next == null || Math.abs(next - one.getValue()) <= 0.6, "a step of " + (next == null ? 0 : next - one.getValue()) + " at yaw " + yaw);
                }
            }
            helper.assertTrue(highest > 71.5, "it ends at " + highest + " at yaw " + yaw);
            for (double along = 0; along <= 24; along += 0.25) {
                Vec3 at = foot.lerp(top, along / 24);
                helper.assertTrue(tops.containsKey(BlockPos.asLong(BlockPos.containing(at).getX(), 0, BlockPos.containing(at).getZ())), "a hole at yaw " + yaw);
            }
        }
        helper.succeed();
    }

    /** A punch goes through what Grok built and through nothing else, hits who stands there, and the driver can't be hurt meanwhile. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void aPunchBreaksOnlyHisWalls(GameTestHelper helper) {
        BlockPos base = TestKit.floor(helper, new BlockPos(-24, 64, -24));
        ServerLevel level = TestKit.arena(helper);
        ServerPlayer player = TestKit.fakePlayer(level);
        Vec3 stand = Vec3.atBottomCenterOf(base.above());
        player.teleportTo(level, stand.x, stand.y, stand.z, 0, 0);
        BlockPos his = base.offset(0, 2, 4), real = base.offset(1, 2, 4);
        level.setBlock(his, Blocks.GRAY_CONCRETE.defaultBlockState(), 3);
        level.setBlock(real, Blocks.OAK_PLANKS.defaultBlockState(), 3);
        LivingEntity token = TestKit.token(level, stand.add(-1, 0, 4));
        GuardianRideEntity ride = GuardianRideEntity.mount(player, Machine.CASTLE_KING, stand, 0, false);
        helper.assertTrue(ride != null && GuardianRideEntity.isDriving(player), "nobody at the controls");
        ride.act(false);
        helper.runAfterDelay(12, () -> {
            try {
                TestKit.check(helper, level.getBlockState(his).isAir(), "his wall still stands");
                TestKit.check(helper, level.getBlockState(real).is(Blocks.OAK_PLANKS), "it broke something real");
                TestKit.check(helper, level.getBlockState(base).is(Blocks.STONE), "it broke the floor");
                TestKit.check(helper, !token.isAlive() || token.getHealth() < token.getMaxHealth(), "it went through a Token");
                float before = player.getHealth();
                player.hurt(level.damageSources().starve(), 3);
                TestKit.check(helper, player.getHealth() == before, "the driver was hurt");
                helper.succeed();
            } finally {
                ride.discard();
                token.discard();
                TestKit.leave(player);
            }
        });
    }

    /** All a machine breaks has to be something a level can be built from. */
    @GameTest(template = "empty", batch = BATCH)
    public static void grokBuiltIsNotEmpty(GameTestHelper helper) {
        helper.assertTrue(Blocks.GRAY_CONCRETE.defaultBlockState().is(Smash.GROK_BUILT) && !Blocks.GRASS_BLOCK.defaultBlockState().is(Smash.GROK_BUILT), "the tag is wrong");
        helper.assertTrue(!EndingModule.FIRM.get().defaultBlockState().is(Smash.GROK_BUILT), "a machine breaks firm ground");
        helper.succeed();
    }
}
