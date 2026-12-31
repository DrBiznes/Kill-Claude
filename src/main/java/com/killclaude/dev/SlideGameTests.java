package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.slide.Chute;
import com.killclaude.physics.slide.FreeSled;
import com.killclaude.physics.slide.SlidePlot;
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

    /** The playground's run: it gets to the bottom on its runners, fast, and stays on the ice. */
    @GameTest(template = "empty", batch = "sable", timeoutTicks = 900)
    public static void sledRidesDown(GameTestHelper helper) {
        ride(helper, SlidePlot.CHUTE.moved(Vec3.atLowerCornerOf(AT)), "test/slide", 880);
    }

    /** A robot rides a chute from the top to the bottom, in a test of at least {@code ticks} + 20. */
    public static void ride(GameTestHelper helper, Chute chute, String owner, int ticks) {
        ServerLevel level = helper.getLevel();
        AABB room = chute.room();
        load(level, room, true);
        SableBridge.removeInside(level, room);
        chute.build(1, 8, (pos, state) -> level.setBlock(pos, state, 2));
        FreeSled sled = FreeSled.launch(level, BlockPos.containing(chute.at(6).add(0, 6, 0)), chute.at(6), chute.yaw(6), owner);
        double[] along = {6}, fastest = {0}, worst = {0}, air = {0};
        int[] strayed = {0, 0};
        int[] done = {0};
        for (int t = 20; t < ticks; t++) {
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
                // A sled that rides it properly must never be taken for one that has come off (SledRun.strict).
                strayed[0] = com.killclaude.physics.slide.SledRun.offTheIce(level, chute, at, along[0], sled.runnersDown()) ? strayed[0] + 1 : 0;
                strayed[1] = Math.max(strayed[1], strayed[0]);
                if (now % 20 == 0) KillClaude.LOGGER.info("[slide] {}: along {} off {} over {} speed {} runners {} tilt {}", now, r(along[0]), r(off), r(at.y - chute.height(along[0], off)), r(speed), sled.runnersDown(), r(SableBridge.tilt(level, sled.id)));
                if (along[0] > chute.length() - 12) {
                    done[0] = now;
                    KillClaude.LOGGER.info("[slide] down in {} s, fastest {}, furthest from the middle {}, {} ticks in the air", (now - 20) / 20.0, r(fastest[0]), r(worst[0]), air[0]);
                }
            });
        }
        helper.runAtTickTime(ticks + 5, () -> {
            PhysicsRegistry.remove(level, owner);
            load(level, room, false);
            helper.assertTrue(done[0] > 0, "it is stuck at " + along[0] + " of " + chute.length());
            helper.assertTrue(fastest[0] > 10, "it is slow: " + fastest[0]);
            helper.assertTrue(strayed[1] <= 6, "it counted as off the ice for " + strayed[1] + " ticks");
            helper.succeed();
        });
    }

    private static double r(double d) {
        return Math.round(d * 100) / 100.0;
    }

    private static void load(ServerLevel level, AABB room, boolean on) {
        int x0 = (int) room.minX >> 4, x1 = (int) room.maxX >> 4, z0 = (int) room.minZ >> 4, z1 = (int) room.maxZ >> 4;
        for (int x = x0 - 2; on && x <= x1 + 2; x++) for (int z = z0 - 2; z <= z1 + 2; z++) level.getChunk(x, z);
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) level.setChunkForced(x, z, on);
    }
}
