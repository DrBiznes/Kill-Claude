package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.ranch.Building;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.RanchSites;
import com.killclaude.rooms.content.hub.RanchStage;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Volume;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The sparring stage's ring, steps and bell (docs/RANCH.md §4), read from the blocks its painter gives. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class RanchStageGameTests {
    private RanchStageGameTests() {}

    private static final RanchSites.Spot SPOT = RanchSites.of(Building.SPARRING_STAGE);
    /** The ring's first block, and the layer people stand in. */
    private static final int X = SPOT.box().minX() + 2, Z = SPOT.box().minZ() + 1, F = SPOT.feet();

    private static Volume painted(int level) {
        Site land = Levels.get(HubLayout.LAND.id(true)).join();
        Volume volume = new Volume();
        Sculpt s = new Sculpt(volume, land.sculpt.seed);
        s.look = land.sculpt.look;
        RanchStage.paint(s, SPOT, level);
        s.connect();
        return volume;
    }

    private static VoxelShape shape(Volume v, int x, int y, int z) {
        return v.at(x, y, z).getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    private static double top(Volume v, int x, int y, int z) {
        VoxelShape shape = shape(v, x, y, z);
        return shape.isEmpty() ? 0 : shape.max(net.minecraft.core.Direction.Axis.Y);
    }

    /** Seven by seven of floor, all as high, with nothing on it but the posts at its edge. */
    @GameTest(template = "empty")
    public static void ranchStageRingIsFlatAndFree(GameTestHelper helper) {
        for (int level = 2; level <= 3; level++) {
            Volume v = painted(level);
            for (int x = X; x < X + 7; x++) for (int z = Z; z < Z + 7; z++) {
                check(helper, top(v, x, F, z) == 1, "level " + level + ": the floor is not flat at " + x + " " + z + ": " + v.at(x, F, z));
                boolean inside = x > X && x < X + 6 && z > Z && z < Z + 6;
                for (int up = 1; up <= 2 && inside; up++) check(helper, shape(v, x, F + up, z).isEmpty(), "level " + level + ": " + v.at(x, F + up, z) + " stands in the ring");
            }
        }
        helper.succeed();
    }

    /** From the ground before it: half a block, then the other half, two and more wide, with no rope over them. */
    @GameTest(template = "empty")
    public static void ranchStageStepsGoUp(GameTestHelper helper) {
        for (int level = 2; level <= 3; level++) {
            Volume v = painted(level);
            for (int x = X + 2; x <= X + 4; x++) {
                check(helper, shape(v, x, F, Z + 8).isEmpty(), "level " + level + ": something stands before the steps at " + x);
                BlockState step = v.at(x, F, Z + 7);
                check(helper, step.getBlock() instanceof StairBlock && step.getValue(StairBlock.FACING) == net.minecraft.core.Direction.NORTH, "level " + level + ": no step up at " + x + ": " + step);
                for (int up = 1; up <= 2; up++) check(helper, shape(v, x, F + up, Z + 6).isEmpty() && shape(v, x, F + up, Z + 7).isEmpty(), "level " + level + ": the way in is shut at " + x);
            }
        }
        helper.succeed();
    }

    /** What one clicks to ring stands where {@code Stage} listens for it, within reach of whoever stands on the ground beside it. */
    @GameTest(template = "empty")
    public static void ranchStageHasABell(GameTestHelper helper) {
        BlockPos bell = com.killclaude.ranch.play.Stage.BELL;
        for (int level = 2; level <= 3; level++) {
            Volume v = painted(level);
            check(helper, v.at(bell.getX(), bell.getY(), bell.getZ()).is(Blocks.BARRIER), "level " + level + ": nothing to ring at " + bell);
            Vec3 eye = new Vec3(bell.getX() + 0.5, F + 1.62, bell.getZ() + 2.5);
            check(helper, shape(v, bell.getX(), F, bell.getZ() + 2).isEmpty() && shape(v, bell.getX(), F + 1, bell.getZ() + 2).isEmpty() && eye.distanceTo(Vec3.atCenterOf(bell)) < 4,
                    "level " + level + ": the bell can't be reached from the ground");
        }
        helper.succeed();
    }
}
