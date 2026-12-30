package com.killclaude.rooms.content.cold_storage.built.ice_hotel;

import com.killclaude.KillClaude;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What makes The Ice Hotel's ballroom a puzzle, by its numbers. That the way down works is the robot's work ({@code HotelRobot}). */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class HotelGameTests {
    private HotelGameTests() {}

    /** A handful of turns from the start, never out of reach from wherever somebody has turned it, and no single rail does it. */
    @GameTest(template = "empty")
    public static void hotelBallroomTakesBothRails(GameTestHelper helper) {
        HotelRings rings = new HotelRings();
        List<Integer> way = rings.solution();
        helper.assertTrue(way.size() >= 5 && way.size() <= 8, "the ballroom takes " + way.size() + " turns");
        helper.assertTrue(way.contains(0) && way.contains(1), "one rail is enough");
        for (int rail : way) {
            helper.assertFalse(rings.solved(), "it is done before the last turn");
            rings.turn(rail);
        }
        helper.assertTrue(rings.solved(), "its own solution does not solve it");
        // Whatever the party does in the fight, turning all the while.
        java.util.Random random = new java.util.Random(4);
        for (int i = 0; i < 200; i++) {
            rings.turn(random.nextInt(2));
            helper.assertTrue(rings.solution().size() <= 12, "a long way back after turning at random");
        }
        helper.succeed();
    }
}
