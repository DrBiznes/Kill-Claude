package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.rooms.content.parked.ending.drive.GuardianRideEntity;
import com.killclaude.rooms.content.parked.ending.drive.Machine;
import com.killclaude.rooms.content.parked.ending.drive.Smash;
import com.killclaude.rooms.content.parked.ending.road.LongWay;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Long Way Home (docs/FINALE.md §1): the machines that wait there, and what they may break. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class RoadGameTests {
    private RoadGameTests() {}

    private static final String BATCH = "road";

    /** An empty machine stays until somebody climbs in, only one can, and a wreck lets them out and lies there. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void aMachineWaitsForItsDriver(GameTestHelper helper) {
        BlockPos base = TestKit.floor(helper, new BlockPos(24, 64, -24));
        ServerLevel level = TestKit.arena(helper);
        ServerPlayer first = TestKit.fakePlayer(level), second = TestKit.fakePlayer(level);
        Vec3 stand = Vec3.atBottomCenterOf(base.above());
        first.teleportTo(level, stand.x, stand.y, stand.z, 0, 0);
        second.teleportTo(level, stand.x, stand.y, stand.z, 0, 0);
        GuardianRideEntity ride = GuardianRideEntity.park(level, Machine.ROUGH_DRAFT, stand, 180);
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(!ride.isRemoved() && ride.isParked(), "it did not wait");
            helper.assertTrue(ride.board(first) && !ride.board(second), "not exactly one driver");
            int before = ride.blows();
            ride.act(false);
            helper.runAfterDelay(10, () -> {
                helper.assertTrue(ride.blows() == before + 1, "a punch was counted " + (ride.blows() - before) + " times");
                ride.wreck();
                helper.runAfterDelay(20, () -> {
                    helper.assertTrue(!first.isPassenger() && !ride.isRemoved() && !ride.isParked(), "the wreck is gone, or still holds its driver");
                    ride.discard();
                    helper.succeed();
                });
            });
        });
    }

    /** The street and the gate can't be broken by a landing or a punch, so nobody falls through and nobody skips the gate. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void theStreetHoldsAMachine(GameTestHelper helper) {
        Site site = Levels.get(LongWay.ID).join();
        for (int z = LongWay.GATE_AT - 3; z < LongWay.DEAD_END_AT; z++) for (int x = -15; x <= 15; x++) {
            helper.assertTrue(!site.authored(new BlockPos(x, LongWay.STREET, z)).is(Smash.GROK_BUILT), "the ground breaks at " + x + ", " + z);
        }
        for (int x = -15; x <= 15; x++) for (int y = 1; y <= 12; y++) {
            BlockPos at = new BlockPos(x, LongWay.STREET + y, LongWay.GATE_AT - 1);
            helper.assertTrue(!site.authored(at).isAir() && !site.authored(at).is(Smash.GROK_BUILT), "the gate is open or breaks at " + at.toShortString());
        }
        helper.succeed();
    }
}
