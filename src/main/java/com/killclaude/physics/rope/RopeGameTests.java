package com.killclaude.physics.rope;

import com.killclaude.KillClaude;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Volume;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Ropes hold what is tied to them, let go with their owner, and hang as long as they are. */
@GameTestHolder(KillClaude.MODID)
public final class RopeGameTests {
    private RopeGameTests() {}

    /** Near the origin, where Sable can move a body by less than a block (see PhysicsGameTests), and where no other test builds. */
    private static final BlockPos WEIGHTS = new BlockPos(328, 100, 8), PULL = new BlockPos(328, 100, 72);
    /** A knot gives a little, and the last piece hangs from the middle of a face. */
    private static final double GIVE = 0.4;

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty")
    public static void ropeCurve(GameTestHelper helper) {
        Vec3 a = new Vec3(0, 5, 0), b = new Vec3(9, 2, 4);
        for (double sag : new double[] {0.3, 1, 4}) {
            double back = RopeCurve.sag(a, b, RopeCurve.length(a, b, sag));
            helper.assertTrue(Math.abs(back - sag) < 0.02, "a sag of " + sag + " comes back as " + back);
        }
        helper.assertTrue(RopeCurve.sag(a, b, 3) == 0, "a rope that is too short hangs down");
        // It takes a free cell, and stays wet under water.
        Volume volume = new Volume();
        Sculpt s = new Sculpt(volume, 1);
        s.box(0, 0, 0, 0, 5, 0, Blocks.OAK_LOG);
        s.box(1, 0, 0, 8, 5, 0, Blocks.WATER);
        s.rope(new Vec3(0.5, 5.5, 0.5), new Vec3(8.5, 1.5, 0.5), 0.5, RopeLook.CHAIN);
        s.connect();
        helper.assertTrue(volume.blockEntities().size() == 1, volume.blockEntities().size() + " ropes were built, not one");
        BlockPos cell = BlockPos.of(volume.blockEntities().keySet().iterator().nextLong());
        var state = volume.at(cell.getX(), cell.getY(), cell.getZ());
        helper.assertTrue(state.is(RopeModule.BLOCK.get()) && state.getFluidState().isSource() && cell.getX() > 0, "the rope stands at " + cell + " as " + state);
        helper.succeed();
    }

    private static void load(ServerLevel level, BlockPos at, boolean on) {
        int cx = at.getX() >> 4, cz = at.getZ() >> 4;
        if (on) for (int x = cx - 3; x <= cx + 4; x++) for (int z = cz - 3; z <= cz + 3; z++) level.getChunk(x, z);
        for (int x = cx - 1; x <= cx + 2; x++) for (int z = cz - 1; z <= cz + 1; z++) level.setChunkForced(x, z, on);
    }

    private static UUID block(ServerLevel level, BlockPos at, double mass, String owner) {
        level.setBlock(at, Blocks.OAK_PLANKS.defaultBlockState(), 3);
        UUID id = PhysicsRegistry.track(level, owner, SableBridge.assemble(level, at, at, at, null));
        SableBridge.setMass(level, id, mass);
        return id;
    }

    /** Weights light and heavy fall into their ropes and stay on them. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "ropes", timeoutTicks = 260)
    public static void ropeHoldsWeights(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        String owner = "test/rope_weights";
        PhysicsRegistry.remove(level, owner);
        load(level, WEIGHTS, true);
        double[] masses = {0.5, 4, 30}, lengths = {8, 5.3, 7.7};
        UUID[] bodies = new UUID[3], ropes = new UUID[3];
        Vec3[] tops = new Vec3[3];
        for (int i = 0; i < 3; i++) {
            BlockPos at = WEIGHTS.offset(i * 12, 0, 0);
            bodies[i] = block(level, at, masses[i], owner);
            Vec3 knot = Vec3.atCenterOf(at).add(0, 0.5, 0);
            tops[i] = knot.add(3, 4, 0);
            ropes[i] = Ropes.tie(level, owner, RopeEnd.at(tops[i]), RopeEnd.on(bodies[i], knot), lengths[i], RopeLook.CHAIN);
        }
        helper.onEachTick(() -> {
            for (int i = 0; i < 3 && helper.getTick() < 200; i++) {
                Vec3 at = SableBridge.position(level, bodies[i]);
                helper.assertTrue(at != null && at.distanceTo(tops[i]) < lengths[i] + 0.87 + GIVE, "the weight of " + masses[i] + " is " + (at == null ? "gone" : at.distanceTo(tops[i]) + " from its hook, on " + lengths[i]));
            }
        });
        helper.runAtTickTime(200, () -> {
            for (int i = 0; i < 3; i++) {
                double far = SableBridge.position(level, bodies[i]).distanceTo(tops[i]);
                helper.assertTrue(far > lengths[i] - 0.6, "the weight of " + masses[i] + " only hangs " + far + " down");
                helper.assertTrue(Ropes.exists(ropes[i]), "a rope is gone");
            }
            int seen = level.getEntities(RopeModule.ENTITY.get(), e -> e.position().distanceTo(tops[0]) < 60).size();
            helper.assertTrue(seen == 3, seen + " ropes to be seen, not 3");
            Ropes.cut(level, ropes[0]);
        });
        helper.runAtTickTime(230, () -> {
            helper.assertTrue(SableBridge.position(level, bodies[0]).y < tops[0].y - 12, "cut loose, the weight still hangs");
            PhysicsRegistry.remove(level, owner);
            helper.assertTrue(!Ropes.exists(ropes[1]) && !Ropes.exists(ropes[2]), "ropes outlive their owner");
            helper.assertTrue(level.getEntities(RopeModule.ENTITY.get(), e -> e.position().distanceTo(tops[0]) < 60).isEmpty(), "a rope can still be seen");
            load(level, WEIGHTS, false);
            helper.succeed();
        });
    }

    /** One body drags another behind it. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "ropes", timeoutTicks = 200)
    public static void ropePullsBody(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        String owner = "test/rope_pull";
        PhysicsRegistry.remove(level, owner);
        load(level, PULL, true);
        for (BlockPos pos : BlockPos.betweenClosed(PULL.offset(-4, -1, -2), PULL.offset(34, -1, 2))) level.setBlock(pos, Blocks.PACKED_ICE.defaultBlockState(), 3);
        UUID puller = block(level, PULL.offset(4, 0, 0), 20, owner), load = block(level, PULL, 6, owner);
        Vec3 from = SableBridge.position(level, load);
        UUID rope = Ropes.tie(level, owner, RopeEnd.on(puller, Vec3.atCenterOf(PULL.offset(4, 0, 0)).subtract(0.5, 0, 0)), RopeEnd.on(load, Vec3.atCenterOf(PULL).add(0.5, 0, 0)), 6, RopeLook.ROPE);
        helper.assertTrue(rope != null, "no rope");
        helper.onEachTick(() -> {
            if (helper.getTick() > 5 && helper.getTick() < 100) SableBridge.steer(level, puller, new Vec3(4, 0, 0), 0.5, false, 0.5);
        });
        helper.runAtTickTime(100, () -> {
            Vec3 a = SableBridge.position(level, puller), b = SableBridge.position(level, load);
            KillClaude.LOGGER.info("[smoke] rope pull: puller {} load {}", a, b);
            helper.assertTrue(b.x > from.x + 6, "the load only came from " + from.x + " to " + b.x + " behind " + a.x);
            helper.assertTrue(a.distanceTo(b) < 7 + GIVE + 0.5, "they are " + a.distanceTo(b) + " apart on a rope of 6");
            PhysicsRegistry.remove(level, owner);
            for (BlockPos pos : BlockPos.betweenClosed(PULL.offset(-4, -1, -2), PULL.offset(34, -1, 2))) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            load(level, PULL, false);
            helper.succeed();
        });
    }
}
