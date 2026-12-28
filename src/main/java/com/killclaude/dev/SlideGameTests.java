package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.slide.Chute;
import com.killclaude.physics.slide.Chute.Point;
import com.killclaude.physics.slide.FreeSled;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The loose sled on a chute of ice: a robot steers it down. In the "sable" batch, near the origin: see {@code SmokeGameTests}. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class SlideGameTests {
    private SlideGameTests() {}

    private static final BlockPos AT = new BlockPos(136, 60, 260);

    /** Down through two bends and over a jump: it gets to the bottom on its runners, fast, and stays on the ice. */
    @GameTest(template = "empty", batch = "sable", timeoutTicks = 900)
    public static void sledRidesDown(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        String owner = "test/slide";
        load(level, true);
        SableBridge.removeInside(level, new AABB(AT).inflate(100));
        Chute chute = new Chute(List.of(new Point(0, 60, 0, 4.5), new Point(0, 59.6, 10, 4.5), new Point(2, 53, 30, 5), new Point(16, 47, 46, 5), new Point(38, 42, 46, 5), new Point(52, 36, 32, 5),
                new Point(52, 30, 10, 5), new Point(52, 29.4, 4, 5), new Point(52, 25.5, -2, 5), new Point(52, 21, -20, 5), new Point(52, 20, -34, 5), new Point(52, 20, -60, 5)))
                .moved(Vec3.atLowerCornerOf(AT));
        chute.build(1, 8, (pos, state) -> level.setBlock(pos, state, 2));
        FreeSled sled = FreeSled.launch(level, AT.offset(0, 75, 0), chute.at(3), chute.yaw(3), owner);
        double[] along = {3}, fastest = {0}, worst = {0}, air = {0};
        int[] done = {0};
        for (int t = 20; t < 880; t++) {
            int now = t;
            helper.runAtTickTime(t, () -> {
                if (done[0] > 0) return;
                Vec3 at = sled.position(level), v = SableBridge.velocity(level, sled.id);
                along[0] = chute.nearest(at, along[0]);
                Vec3 middle = chute.at(along[0]), right = chute.right(along[0]);
                double off = at.subtract(middle).dot(right), speed = v.length();
                fastest[0] = Math.max(fastest[0], speed);
                worst[0] = Math.max(worst[0], Math.abs(off));
                if (sled.runnersDown() == 0) air[0]++;
                sled.robot(SlideRobot.hands(chute, along[0], at, sled.nose(level), v));
                if (now % 10 == 0) KillClaude.LOGGER.info("[slide] {}: along {} off {} over {} speed {} runners {} tilt {}", now, r(along[0]), r(off), r(at.y - chute.height(along[0], off)), r(speed), sled.runnersDown(), r(SableBridge.tilt(level, sled.id)));
                if (along[0] > chute.length() - 12) {
                    done[0] = now;
                    KillClaude.LOGGER.info("[slide] down in {} s, fastest {}, furthest from the middle {}, {} ticks in the air", (now - 20) / 20.0, r(fastest[0]), r(worst[0]), air[0]);
                }
            });
        }
        helper.runAtTickTime(885, () -> {
            PhysicsRegistry.remove(level, owner);
            load(level, false);
            helper.assertTrue(done[0] > 0, "it is stuck at " + along[0] + " of " + chute.length());
            helper.assertTrue(fastest[0] > 10, "it is slow: " + fastest[0]);
            helper.succeed();
        });
    }

    private static double r(double d) {
        return Math.round(d * 100) / 100.0;
    }

    private static void load(ServerLevel level, boolean on) {
        int x0 = AT.getX() - 24 >> 4, x1 = AT.getX() + 72 >> 4, z0 = AT.getZ() - 72 >> 4, z1 = AT.getZ() + 64 >> 4;
        for (int x = x0 - 2; on && x <= x1 + 2; x++) for (int z = z0 - 2; z <= z1 + 2; z++) level.getChunk(x, z);
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) level.setChunkForced(x, z, on);
    }
}
