package com.killclaude.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.keg.Kegs;
import com.killclaude.physics.KinematicMover;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.Push;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.toys.Toys;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The push that moves loose bodies, and the toys. In the "sable" batch, near the origin: see {@code SmokeGameTests}. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class ToyGameTests {
    private ToyGameTests() {}

    private static final String BATCH = "sable";
    private static final BlockPos PUSH = new BlockPos(136, 100, 8), BARREL = new BlockPos(136, 100, 72), SWING = new BlockPos(136, 100, 136);
    /** In the arena dimension, where things can hurt. */
    private static final BlockPos STONE = new BlockPos(-40, 110, 40);

    private static void load(ServerLevel level, BlockPos at, boolean on) {
        int cx = at.getX() >> 4, cz = at.getZ() >> 4;
        for (int x = cx - 3; on && x <= cx + 3; x++) for (int z = cz - 3; z <= cz + 3; z++) level.getChunk(x, z);
        for (int x = cx - 1; x <= cx + 1; x++) for (int z = cz - 1; z <= cz + 1; z++) level.setChunkForced(x, z, on);
    }

    private static void floor(ServerLevel level, BlockPos from, BlockPos to, Block block) {
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) level.setBlock(pos, block.defaultBlockState(), 2);
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (ok) return;
        KillClaude.LOGGER.error("[toys] FAIL {}", message);
        helper.fail(message);
    }

    /** A blast throws what is near, not what is far, behind a wall or a platform; many small hits don't make a bullet of a crate. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void blastMovesLooseThings(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        String owner = "test/push";
        BlockPos at = PUSH;
        load(level, at, true);
        // Whatever a failed run left behind is saved with the world.
        SableBridge.removeInside(level, new net.minecraft.world.phys.AABB(at).inflate(30));
        floor(level, at.offset(-8, -1, -8), at.offset(8, -1, 8), Blocks.STONE);
        floor(level, at.offset(-2, 0, -3), at.offset(2, 3, -3), Blocks.STONE);
        UUID near = Toys.crate(level, at.offset(2, 0, 0), owner), far = Toys.crate(level, at.offset(-7, 0, 0), owner), hidden = Toys.crate(level, at.offset(0, 0, -4), owner);
        UUID platform = Toys.crate(level, at.offset(-2, 0, 0), owner), shot = Toys.crate(level, at.offset(0, 0, 6), owner);
        KinematicMover.start(level, platform, KinematicMover.hold());
        Vec3[] home = new Vec3[4];
        double[] fastest = new double[1];
        helper.runAtTickTime(20, () -> {
            UUID[] ids = {near, far, hidden, platform};
            for (int i = 0; i < 4; i++) home[i] = SableBridge.position(level, ids[i]);
            int moved = Push.blast(level, Vec3.atCenterOf(at), 4.5, 7, null);
            check(helper, moved == 1, "the blast moved " + moved + " bodies, not 1");
            // Looking at the far one from three blocks off: nothing else is in front, and the reach has an end.
            Vec3 eye = Vec3.atCenterOf(at.offset(-3, 0, 0)), look = new Vec3(-1, 0, 0);
            check(helper, Push.cone(level, eye, look, 2, 40, 0.01, null) == 0, "a cone reaches too far");
            check(helper, Push.cone(level, eye, look, 4.5, 40, 0.01, null) == 1, "a cone misses what is in front of it");
        });
        for (int t = 21; t < 41; t++) {
            helper.runAtTickTime(t, () -> {
                Vec3 p = SableBridge.position(level, shot);
                Push.at(level, shot, p, new Vec3(-4, 0, 0), null);
                fastest[0] = Math.max(fastest[0], SableBridge.velocity(level, shot).length());
            });
        }
        helper.runAtTickTime(60, () -> {
            double a = home[0].distanceTo(SableBridge.position(level, near)), b = home[1].distanceTo(SableBridge.position(level, far));
            double c = home[2].distanceTo(SableBridge.position(level, hidden)), d = home[3].distanceTo(SableBridge.position(level, platform));
            KillClaude.LOGGER.info("[toys] blast: near {} far {} hidden {} platform {}; fast gun {} b/s", a, b, c, d, fastest[0]);
            check(helper, a > 2, "the near crate moved only " + a);
            check(helper, b < 0.2 && c < 0.2 && d < 0.2, "something moved that shouldn't: " + b + " " + c + " " + d);
            check(helper, fastest[0] > 6 && fastest[0] < 22, "shot again and again, a crate reaches " + fastest[0]);
            PhysicsRegistry.remove(level, owner);
            load(level, at, false);
            helper.succeed();
        });
    }

    /** A powder keg throws a loose crate that stands beside it. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void kegMovesLooseThings(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        String owner = "test/keg";
        BlockPos at = PUSH.offset(0, 0, -64);
        load(level, at, true);
        // Whatever a failed run left behind is saved with the world.
        SableBridge.removeInside(level, new net.minecraft.world.phys.AABB(at).inflate(30));
        floor(level, at.offset(-8, -1, -8), at.offset(8, -1, 8), Blocks.STONE);
        UUID crate = Toys.crate(level, at.offset(2, 0, 0), owner);
        Vec3[] home = new Vec3[1];
        helper.runAtTickTime(20, () -> {
            home[0] = SableBridge.position(level, crate);
            Kegs.burst(level, Vec3.atCenterOf(at), null);
        });
        helper.runAtTickTime(60, () -> {
            double moved = home[0].distanceTo(SableBridge.position(level, crate));
            KillClaude.LOGGER.info("[toys] a keg moved a crate {} blocks", moved);
            check(helper, moved > 1, "a keg moved the crate only " + moved);
            PhysicsRegistry.remove(level, owner);
            load(level, at, false);
            helper.succeed();
        });
    }

    /** One push at the top, and a barrel rolls all the way down half-block steps and on. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void barrelRollsDown(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        String owner = "test/barrel";
        BlockPos at = BARREL;
        load(level, at, true);
        // Whatever a failed run left behind is saved with the world.
        SableBridge.removeInside(level, new net.minecraft.world.phys.AABB(at).inflate(30));
        floor(level, at.offset(-2, -5, -14), at.offset(2, -4, 14), Blocks.STONE);
        floor(level, at.offset(-2, -3, -14), at.offset(2, -1, -8), Blocks.STONE);
        for (int i = 0; i < 6; i++) {
            int halves = 6 - i - 1, z = -7 + i;
            if (halves > 1) floor(level, at.offset(-2, -3, z), at.offset(2, -4 + halves / 2, z), Blocks.STONE);
            if (halves % 2 == 1) floor(level, at.offset(-2, -3 + halves / 2, z), at.offset(2, -3 + halves / 2, z), Blocks.STONE_SLAB);
        }
        for (int x : new int[] {-3, 3}) floor(level, at.offset(x, -3, -14), at.offset(x, 1, 14), Blocks.STONE);
        UUID barrel = Toys.barrel(level, at.offset(0, 0, -9), Direction.Axis.X, owner);
        double[] fastest = new double[1];
        helper.runAtTickTime(20, () -> {
            check(helper, SableBridge.velocity(level, barrel).length() < 0.3, "the barrel rolls off by itself on the flat");
            Push.at(level, barrel, SableBridge.position(level, barrel), new Vec3(0, 0, 3 * Toys.BARREL_MASS), null);
        });
        for (int t = 21; t < 140; t++) helper.runAtTickTime(t, () -> fastest[0] = Math.max(fastest[0], SableBridge.exists(level, barrel) ? SableBridge.velocity(level, barrel).length() : 0));
        helper.runAtTickTime(140, () -> {
            Vec3 p = SableBridge.position(level, barrel);
            KillClaude.LOGGER.info("[toys] barrel from z {} to {}, fastest {} b/s", at.getZ() - 8.5, p, fastest[0]);
            check(helper, p == null || p.z > at.getZ() + 5.5, "the barrel stopped on the slope at " + p);
            check(helper, fastest[0] > 6, "too slow to hurt anybody: " + fastest[0]);
            PhysicsRegistry.remove(level, owner);
            load(level, at, false);
            helper.succeed();
        });
    }

    /** It stands by itself, goes over when it is pushed near the top, kills the Token under it and lies flat across a gap. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void stoneFallsAndBridges(GameTestHelper helper) {
        ServerLevel level = helper.getLevel().getServer().getLevel(KcIds.ARENA);
        String owner = "test/stone";
        BlockPos at = STONE;
        load(level, at, true);
        // Whatever a failed run left behind is saved with the world.
        SableBridge.removeInside(level, new net.minecraft.world.phys.AABB(at).inflate(30));
        // The test server's arena is the Nether.
        floor(level, at.offset(-5, -3, -5), at.offset(5, 13, 14), Blocks.AIR);
        floor(level, at.offset(-4, -1, -4), at.offset(4, -1, 0), Blocks.STONE);
        floor(level, at.offset(-4, -1, 6), at.offset(4, -1, 12), Blocks.STONE);
        UUID stone = Toys.standingStone(level, at, Direction.SOUTH, 9, Blocks.STONE_BRICKS.defaultBlockState(), owner);
        Mob token = (Mob) BuiltInRegistries.ENTITY_TYPE.get(KcIds.TOKEN).create(level);
        token.moveTo(at.getX(), at.getY(), at.getZ() + 8.5);
        token.setNoAi(true);
        level.addFreshEntity(token);
        helper.runAtTickTime(60, () -> {
            double tilt = SableBridge.tilt(level, stone);
            check(helper, tilt < 0.08, "the stone doesn't stand still: " + tilt);
            Push.at(level, stone, Vec3.atCenterOf(at.above(7)), new Vec3(0, 0, 2.2 * Toys.STONE_MASS), null);
        });
        helper.runAtTickTime(200, () -> {
            double tilt = SableBridge.tilt(level, stone);
            KillClaude.LOGGER.info("[toys] stone: tilt {}, middle {}, Token {}", tilt, SableBridge.position(level, stone), token.isAlive() ? token.getHealth() : "dead");
            check(helper, Math.abs(tilt - Math.PI / 2) < 0.08, "it doesn't lie flat: " + tilt);
            check(helper, !token.isAlive(), "the Token under it lives");
            PhysicsRegistry.remove(level, owner);
            token.discard();
            load(level, at, false);
            helper.succeed();
        });
    }

    /** Hangs still, and once pushed goes on swinging in its own plane. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void swingSwings(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        String owner = "test/swing";
        BlockPos at = SWING;
        load(level, at, true);
        // Whatever a failed run left behind is saved with the world.
        SableBridge.removeInside(level, new net.minecraft.world.phys.AABB(at).inflate(30));
        floor(level, at.offset(-2, 8, 0), at.offset(2, 8, 0), Blocks.SPRUCE_PLANKS);
        UUID swing = Toys.swing(level, at, Direction.Axis.Z, 7, owner);
        double[] seen = new double[4];
        Vec3[] home = new Vec3[1];
        helper.runAtTickTime(40, () -> {
            home[0] = SableBridge.position(level, swing);
            check(helper, SableBridge.tilt(level, swing) < 0.02, "it doesn't hang straight");
            Push.at(level, swing, Vec3.atCenterOf(at), new Vec3(1, 0, 6).scale(Toys.SWING_MASS), null);
        });
        for (int t = 41; t < 300; t++) {
            int now = t;
            helper.runAtTickTime(t, () -> {
                Vec3 p = SableBridge.position(level, swing);
                seen[0] = Math.max(seen[0], SableBridge.tilt(level, swing));
                seen[1] = Math.max(seen[1], Math.abs(p.x - home[0].x));
                if (now > 200) seen[2] = Math.max(seen[2], SableBridge.tilt(level, swing));
            });
        }
        helper.runAtTickTime(300, () -> {
            KillClaude.LOGGER.info("[toys] swing: out {} rad, still {} rad after 8 s, sideways {}", seen[0], seen[2], seen[1]);
            check(helper, seen[0] > 0.4 && seen[1] < 0.2, "it swings " + seen[0] + " rad and strays " + seen[1]);
            check(helper, seen[2] > 0.15, "it stops too soon: " + seen[2]);
            PhysicsRegistry.remove(level, owner);
            load(level, at, false);
            helper.succeed();
        });
    }
}
