package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.physics.BodyAssembler;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.RoomLibrary;
import com.killclaude.rooms.RoomStamper;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Baked rooms as the game sees them: metadata is readable and the structure stamps where the metadata says. */
@GameTestHolder(KillClaude.MODID)
public final class RoomGameTests {
    private RoomGameTests() {}

    /** Well away from the other tests' builds. */
    private static final BlockPos ROOM_ORIGIN = new BlockPos(300, 120, 300);

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void roomSpecimenStamps(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RoomLibrary.Room room = RoomLibrary.load(level.getServer(), "dev/specimen").orElse(null);
        if (room == null) {
            helper.fail("No metadata for dev/specimen: run gradlew roomBake");
            return;
        }
        if (!RoomLibrary.ids(level.getServer()).contains("dev/specimen")) helper.fail("dev/specimen is not in the room list");
        RoomLibrary.Skin skin = room.skins().get("onboarding");
        RoomLibrary.Socket in = room.sockets().get("in");
        if (skin == null || in == null) {
            helper.fail("dev/specimen has no onboarding skin or no 'in' socket");
            return;
        }
        RoomStamper.Placed placed = RoomStamper.stamp(level, skin, ROOM_ORIGIN);
        if (placed == null) {
            helper.fail("Structure " + skin.structure() + " is missing");
            return;
        }
        BlockPos mouth = placed.toWorld(in.pos());
        if (!level.getBlockState(mouth).isAir() || !level.getBlockState(mouth.above(3)).isAir()) helper.fail("The 'in' socket is not open at " + mouth);
        if (level.getBlockState(mouth.below()).isAir()) helper.fail("The 'in' socket has no floor at " + mouth.below());
        // Local (0, 0, 0) is the first standing block of the main zone: air over a floor.
        if (!level.getBlockState(ROOM_ORIGIN).isAir() || level.getBlockState(ROOM_ORIGIN.below()).isAir()) {
            helper.fail("The room's origin is not air over a floor: the structure is offset");
        }
        helper.succeed();
    }

    /**
     * The collision rule as the game sees it (ROOM_KIT §5): two skins of one room, stamped side by
     * side, collide the same wherever a player can get to. The bake checks this on its canvas; this
     * checks it after the game has joined stairs, panes and the like. The deep specimen is the room
     * with the most in it: every bay, every prop, floor litter and automatic dressing.
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void roomSkinsCollideAlike(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RoomLibrary.Room room = RoomLibrary.load(level.getServer(), "dev/specimen_deep").orElse(null);
        if (room == null || room.skins().size() < 2) {
            helper.fail("dev/specimen_deep needs two baked skins: run gradlew roomBake");
            return;
        }
        var skins = room.skins().values().iterator();
        RoomLibrary.Skin first = skins.next(), second = skins.next();
        RoomStamper.Placed a = RoomStamper.stamp(level, first, ROOM_ORIGIN.offset(0, 0, 100));
        RoomStamper.Placed b = RoomStamper.stamp(level, second, ROOM_ORIGIN.offset(100, 0, 100));
        if (a == null || b == null) {
            helper.fail("A structure of dev/specimen_deep is missing");
            return;
        }
        BlockPos shift = b.origin().subtract(a.origin());

        // Flood the open space of the first skin from its play volume, through anything that is not a full cube.
        LongOpenHashSet seen = new LongOpenHashSet();
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        for (BlockPos local : BlockPos.betweenClosed(room.playMin(), room.playMax())) {
            BlockPos at = a.toWorld(local);
            if (!Shapes.joinIsNotEmpty(Shapes.block(), level.getBlockState(at).getCollisionShape(level, at), BooleanOp.NOT_SAME)) continue;
            if (seen.add(at.asLong())) queue.enqueue(at.asLong());
        }
        int compared = 0;
        while (!queue.isEmpty()) {
            BlockPos at = BlockPos.of(queue.dequeueLong());
            for (Direction side : Direction.values()) {
                BlockPos next = at.relative(side);
                VoxelShape inA = level.getBlockState(next).getCollisionShape(level, next);
                VoxelShape inB = level.getBlockState(next.offset(shift)).getCollisionShape(level, next.offset(shift));
                compared++;
                if (Shapes.joinIsNotEmpty(inA, inB, BooleanOp.NOT_SAME)) {
                    helper.fail("The skins collide differently at room-local " + next.subtract(a.origin()) + ": "
                            + level.getBlockState(next) + " against " + level.getBlockState(next.offset(shift)));
                    return;
                }
                boolean open = Shapes.joinIsNotEmpty(Shapes.block(), inA, BooleanOp.NOT_SAME);
                if (open && a.box().isInside(next) && seen.add(next.asLong())) queue.enqueue(next.asLong());
            }
        }
        if (compared < 10_000) helper.fail("Only " + compared + " blocks were compared: the flood did not get into the room");
        else helper.succeed();
    }

    // ---------------------------------------------------------------- roomSim (ROOM_KIT §5a)

    /** {@code gradlew roomSim -Proom=<id>}: only this room. Empty: every room with physics bodies. */
    private static final String SIM_ONLY = System.getProperty("killclaude.sim.room", "");
    private static final String REVIEW_DIR = System.getProperty("killclaude.bake.review", "build/room-review");
    private static final int SIM_TICKS = 600;
    /** Near the origin (Sable simulates in 32-bit floats), clear of the other tests' builds. */
    private static final BlockPos SIM_ORIGIN = new BlockPos(-300, 120, -300);

    private static final class Sim {
        final RoomLibrary.Room room;
        final String layer;
        final RoomLibrary.Skin skin;
        final RoomStamper.Placed placed;
        final String owner;
        java.util.Map<String, java.util.UUID> bodies = java.util.Map.of();
        final java.util.Map<String, Vec3> first = new java.util.HashMap<>();
        final java.util.Map<String, Double> farthest = new java.util.HashMap<>();
        final List<String> log = new java.util.ArrayList<>(), failures = new java.util.ArrayList<>();

        Sim(RoomLibrary.Room room, String layer, RoomLibrary.Skin skin, RoomStamper.Placed placed) {
            this.room = room;
            this.layer = layer;
            this.skin = skin;
            this.placed = placed;
            this.owner = "sim/" + room.id();
        }

        void fail(String message) {
            if (failures.size() < 12) failures.add(message);
        }
    }

    /**
     * Runs every physics room for 30 seconds with nobody in it. Fails if a body leaves the room or
     * its sweep volume, vanishes, a driven body does not get to the far end of its path, or the room
     * does not have all its bodies again after a reset. Writes {@code sim.txt} into the room's review
     * folder: where each body was at 0, 5, 15 and 30 seconds.
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "roomsim", timeoutTicks = SIM_TICKS + 100)
    public static void roomPhysicsSim(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<Sim> sims = new java.util.ArrayList<>();
        int slot = 0;
        for (String id : RoomLibrary.ids(level.getServer())) {
            if (!SIM_ONLY.isEmpty() && !SIM_ONLY.equals(id)) continue;
            RoomLibrary.Room room = RoomLibrary.load(level.getServer(), id).orElse(null);
            if (room == null || room.markers("body").isEmpty()) continue;
            var skin = room.skins().entrySet().iterator().next();
            BlockPos origin = SIM_ORIGIN.offset(-100 * slot++, 0, 0);
            // A body in an unloaded chunk goes into storage (research/SABLE.md §7a), so the room's chunks stay loaded.
            BlockPos size = new BlockPos(skin.getValue().size());
            forceChunks(level, origin.offset(skin.getValue().origin()), origin.offset(skin.getValue().origin()).offset(size), true);
            SableBridge.removeInside(level, new AABB(origin).inflate(45, 40, 45));
            RoomStamper.Placed placed = RoomStamper.stamp(level, skin.getValue(), origin);
            if (placed == null) {
                helper.fail("Structure " + skin.getValue().structure() + " is missing: run gradlew roomBake");
                return;
            }
            Sim sim = new Sim(room, skin.getKey(), skin.getValue(), placed);
            BodyAssembler.Built built = BodyAssembler.assemble(level, room, placed, sim.owner);
            sim.bodies = built.bodies();
            if (!built.complete()) sim.fail("only " + built.bodies().size() + " of " + built.expected() + " bodies were built");
            sims.add(sim);
        }
        if (sims.isEmpty()) {
            if (SIM_ONLY.isEmpty()) helper.succeed();
            else helper.fail("No baked room " + SIM_ONLY + " with physics bodies: check the id and run gradlew roomBake");
            return;
        }
        for (int tick = 2; tick <= SIM_TICKS; tick += 2) {
            int at = tick;
            helper.runAtTickTime(tick, () -> {
                for (Sim sim : sims) simStep(level, sim, at);
            });
        }
        helper.runAtTickTime(SIM_TICKS + 5, () -> {
            List<String> failed = new java.util.ArrayList<>();
            for (Sim sim : sims) {
                simFinish(level, sim);
                if (!sim.failures.isEmpty()) failed.add(sim.room.id() + ": " + sim.failures.get(0));
            }
            if (failed.isEmpty()) helper.succeed();
            else helper.fail("roomSim failed: " + failed);
        });
    }

    private static void simStep(ServerLevel level, Sim sim, int tick) {
        boolean sample = tick == 2 || tick == 100 || tick == 300 || tick == SIM_TICKS;
        if (sample) sim.log.add(String.format(java.util.Locale.ROOT, "at %4.1f s:", tick / 20.0));
        AABB roomBox = AABB.of(sim.placed.box()).inflate(0.5);
        for (RoomLibrary.Marker marker : sim.room.markers("body")) {
            java.util.UUID id = sim.bodies.get(marker.name());
            SableBridge.Body body = id == null ? null : SableBridge.info(level, id);
            if (body == null) {
                sim.fail("body " + marker.name() + " was gone at tick " + tick);
                continue;
            }
            Vec3 local = body.position().subtract(Vec3.atLowerCornerOf(sim.placed.origin()));
            Vec3 start = sim.first.computeIfAbsent(marker.name(), key -> local);
            sim.farthest.merge(marker.name(), local.distanceTo(start), Math::max);
            if (sample) {
                sim.log.add(String.format(java.util.Locale.ROOT, "  %-12s centre %7.2f %6.2f %7.2f   moved %5.2f   speed %5.2f   tilt %3.0f deg", marker.name(),
                        local.x, local.y, local.z, local.distanceTo(start), body.velocity().length(), Math.toDegrees(SableBridge.tilt(level, id))));
            }
            if (!contains(roomBox, body.box())) sim.fail("body " + marker.name() + " left the room at tick " + tick + ": room-local " + round(local));
            if (marker.data().has("sweep")) {
                var s = marker.data().getAsJsonArray("sweep");
                BlockPos min = sim.placed.toWorld(new BlockPos(s.get(0).getAsInt(), s.get(1).getAsInt(), s.get(2).getAsInt()));
                BlockPos max = sim.placed.toWorld(new BlockPos(s.get(3).getAsInt(), s.get(4).getAsInt(), s.get(5).getAsInt()));
                // A tilted plank's box is wider than the plank, and a driven deck overshoots by a hair: one block of slack.
                AABB sweep = new AABB(min.getX(), min.getY(), min.getZ(), max.getX() + 1, max.getY() + 1, max.getZ() + 1).inflate(1.0);
                if (!contains(sweep, body.box())) sim.fail("body " + marker.name() + " left its sweep volume at tick " + tick + ": room-local " + round(local));
            }
        }
    }

    private static void simFinish(ServerLevel level, Sim sim) {
        // A driven body has to have been to the far end of its path: 30 seconds is longer than any path's first leg.
        for (RoomLibrary.Marker path : sim.room.markers("path")) {
            if (!path.data().has("to") || !path.data().has("from")) continue;
            var from = path.data().getAsJsonArray("from");
            var to = path.data().getAsJsonArray("to");
            double travel = new Vec3(to.get(0).getAsDouble() - from.get(0).getAsDouble(), to.get(1).getAsDouble() - from.get(1).getAsDouble(),
                    to.get(2).getAsDouble() - from.get(2).getAsDouble()).length();
            String body = path.data().get("body").getAsString();
            double went = sim.farthest.getOrDefault(body, 0.0);
            sim.log.add(String.format(java.util.Locale.ROOT, "path of %s: went %.2f of %.2f blocks", body, went, travel));
            if (went < travel * 0.9) sim.fail("body " + body + " went " + round(went) + " of " + round(travel) + " blocks along its path");
        }
        // Reset (ROOM_KIT §4d): bodies out, the room stamped again, bodies built again.
        AABB box = AABB.of(sim.placed.box()).inflate(4);
        BodyAssembler.remove(level, sim.owner, box);
        RoomStamper.stamp(level, sim.skin, sim.placed.origin());
        BodyAssembler.Built again = BodyAssembler.assemble(level, sim.room, sim.placed, sim.owner);
        sim.log.add("after a reset: " + again.bodies().size() + " of " + again.expected() + " bodies");
        if (!again.complete()) sim.fail("after a reset the room has " + again.bodies().size() + " of " + again.expected() + " bodies");
        BodyAssembler.remove(level, sim.owner, box);
        BlockPos corner = sim.placed.origin().offset(sim.skin.origin());
        forceChunks(level, corner, corner.offset(new BlockPos(sim.skin.size())), false);

        List<String> out = new java.util.ArrayList<>();
        out.add("roomSim " + sim.room.id() + " [" + sim.layer + "]: " + (sim.failures.isEmpty() ? "PASS" : "FAIL") + ", " + sim.bodies.size()
                + " bodies, " + SIM_TICKS / 20 + " seconds, nobody in the room. Positions are room-local.");
        for (String failure : sim.failures) out.add("FAIL " + failure);
        out.addAll(sim.log);
        KillClaude.LOGGER.info("[roomSim] {}", out.get(0));
        for (String failure : sim.failures) KillClaude.LOGGER.error("[roomSim]   {}: {}", sim.room.id(), failure);
        try {
            java.nio.file.Path file = java.nio.file.Path.of(REVIEW_DIR, sim.layer, sim.room.id(), "sim.txt");
            java.nio.file.Files.createDirectories(file.getParent());
            java.nio.file.Files.write(file, out);
        } catch (java.io.IOException e) {
            KillClaude.LOGGER.warn("[roomSim] could not write sim.txt for {}", sim.room.id(), e);
        }
    }

    private static boolean contains(AABB outer, AABB inner) {
        return inner.minX >= outer.minX && inner.minY >= outer.minY && inner.minZ >= outer.minZ
                && inner.maxX <= outer.maxX && inner.maxY <= outer.maxY && inner.maxZ <= outer.maxZ;
    }

    private static String round(Vec3 v) {
        return String.format(java.util.Locale.ROOT, "%.2f, %.2f, %.2f", v.x, v.y, v.z);
    }

    private static String round(double v) {
        return String.format(java.util.Locale.ROOT, "%.2f", v);
    }

    private static void forceChunks(ServerLevel level, BlockPos min, BlockPos max, boolean on) {
        for (int cx = (min.getX() - 8) >> 4; cx <= (max.getX() + 8) >> 4; cx++) {
            for (int cz = (min.getZ() - 8) >> 4; cz <= (max.getZ() + 8) >> 4; cz++) level.setChunkForced(cx, cz, on);
        }
    }
}
