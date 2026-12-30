package com.killclaude.rooms.content.cold_storage.hidden.sled;

import com.killclaude.KillClaude;
import com.killclaude.dev.SlideGameTests;
import com.killclaude.physics.slide.Chute;
import com.killclaude.rooms.level.LevelChecks;
import com.killclaude.rooms.level.Levels;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The sled courses in the void: both levels are whole, and a steady hand gets down every ride. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class CourseGameTests {
    private CourseGameTests() {}

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void sledCoursesAreWhole(GameTestHelper helper) {
        for (String id : List.of(SlipperySlope.ID, GradientDescent.ID)) {
            List<String> problems = LevelChecks.run(Levels.get(id).join());
            helper.assertTrue(problems.isEmpty(), id + ": " + String.join("; ", problems));
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "sable", timeoutTicks = 1900)
    public static void sledRidesSlipperySlope(GameTestHelper helper) {
        ride(helper, SlipperySlope.CHUTE, "slope", 1800);
    }

    @GameTest(template = "empty", batch = "sable2", timeoutTicks = 1300)
    public static void sledRidesGradientDescentOne(GameTestHelper helper) {
        ride(helper, GradientDescent.FIRST, "descent1", 1200);
    }

    @GameTest(template = "empty", batch = "sable3", timeoutTicks = 1300)
    public static void sledRidesGradientDescentTwo(GameTestHelper helper) {
        ride(helper, GradientDescent.SECOND, "descent2", 1200);
    }

    private static void ride(GameTestHelper helper, Chute chute, String owner, int ticks) {
        SlideGameTests.ride(helper, chute.moved(new Vec3(500, 10, 1000)), "test/" + owner, ticks);
    }
}
