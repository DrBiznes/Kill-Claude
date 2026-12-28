package com.killclaude.rooms.content.cache;

import com.killclaude.physics.KinematicMover;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The raft of The Pump House and the water under it (docs/layers/cache/README.md §7b). It goes up twice, a floor each time. On the way
 * pipes in the wall burst: while one of a set runs, the water stands still. A valve that is hit shut springs open again after a
 * while, so all of a set have to be shut at once. The last blocks wait until the things that came through the portholes are gone.
 *
 * <p>Whoever is not on the raft swims up with the water, so nobody can be left below. Server thread only.
 */
public final class PumpRaft {
    /** Pipes that burst when the raft is this high over where it set off. They stay shut for so many ticks. */
    private record Burst(double at, int holds, Direction... valves) {}

    private record Ride(String id, int from, String fight, List<Burst> bursts) {}

    static final int RISE = 14;
    private static final int LOWEST = 47, VALVE = 8, WAIT = 80;
    private static final double SPEED = 1.4, LAST = 11;
    private static final List<Ride> RIDES = List.of(
            new Ride("up1", LOWEST, "pump_rise1", List.of(new Burst(4, 400, Direction.WEST), new Burst(8, 140, Direction.NORTH, Direction.SOUTH))),
            new Ride("up2", LOWEST + RISE, "pump_rise2", List.of(new Burst(4, 80, Direction.EAST, Direction.WEST), new Burst(8, 130, Direction.NORTH, Direction.EAST, Direction.SOUTH))));
    private static final String PLACE = "pump_house";

    private final LiveSite live;
    private final int cx, cz;
    /** For how many looks each of them has been in the water. */
    private final Map<UUID, Integer> overboard = new HashMap<>();
    /** How far it is over its authored place, and where that was a tick ago. */
    private double height;
    private int ride = -1, burst;
    /** For each valve of the burst that is on: the game time until which it is shut. */
    private long[] shut = {};
    private int filled = LOWEST - 1;

    private PumpRaft(LiveSite live, int cx, int cz) {
        this.live = live;
        this.cx = cx;
        this.cz = cz;
    }

    public static PumpRaft of(LiveSite live) {
        return (PumpRaft) live.memory().get("pump_raft");
    }

    /** Thirteen across with its corners off, so that it touches nothing on its way. */
    static boolean raft(int dx, int dz) {
        return Math.abs(dx) <= 6 && Math.abs(dz) <= 6 && Math.abs(dx) + Math.abs(dz) <= 9;
    }

    static void build(Site site, Sculpt s, int cx, int cz) {
        for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) {
            // What is in the box goes with the raft, so nothing else may be in it.
            s.set(cx + dx, LOWEST - 1, cz + dz, raft(dx, dz) ? (dx == 0 || dz == 0 ? Blocks.STRIPPED_OAK_LOG : Blocks.OAK_PLANKS).defaultBlockState() : Blocks.AIR.defaultBlockState());
        }
        s.box(cx, LOWEST, cz, cx, LOWEST + 1, cz, Blocks.SPRUCE_FENCE);
        s.set(cx, LOWEST + 2, cz, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
        // A rail where the valves will be: a swing carries people forward.
        for (int side = -1; side <= 1; side++) for (int end : new int[] {-6, 6}) {
            var fence = Blocks.SPRUCE_FENCE.defaultBlockState();
            s.set(cx + end, LOWEST, cz + side, fence.setValue(FenceBlock.NORTH, side > -1).setValue(FenceBlock.SOUTH, side < 1));
            s.set(cx + side, LOWEST, cz + end, fence.setValue(FenceBlock.WEST, side > -1).setValue(FenceBlock.EAST, side < 1));
        }
        s.set(cx - 4, LOWEST, cz - 4, Blocks.BARREL);
        s.set(cx + 4, LOWEST, cz + 4, Blocks.BARREL);
        site.body(new Site.Body("pump_raft", new BlockPos(cx - 6, LOWEST - 1, cz - 6), new BlockPos(cx + 6, LOWEST + 2, cz + 6), 200, KinematicMover.hold(), null, null));

        for (Ride ride : RIDES) for (Burst b : ride.bursts) for (Direction way : b.valves) {
            BlockPos valve = valve(cx, cz, ride, b, way);
            for (int out = 1; out <= 4; out++) {
                BlockPos p = valve.relative(way, out);
                s.set(p.getX(), p.getY(), p.getZ(), Blocks.WAXED_COPPER_BLOCK);
            }
            s.set(valve.getX(), valve.getY(), valve.getZ(), PumpBlocks.valve(way.getOpposite(), false));
        }
        // Over the last floor's hole there is a lid, which is the middle of the basin.
        int top = LOWEST + 2 * RISE - 1;
        site.stage("pump_lid", o -> {
            for (int dx = -9; dx <= 9; dx++) for (int dz = -9; dz <= 9; dz++) if (Math.hypot(dx, dz) < 8.5) o.clear(cx + dx, top, cz + dz, cx + dx, top, cz + dz);
        });
        for (int i = 0; i < RIDES.size(); i++) {
            int nth = i;
            BlockPos handle = handle(cx, cz, i);
            s.set(handle.getX(), handle.getY() - 1, handle.getZ(), Blocks.GOLD_BLOCK);
            s.set(handle.getX(), handle.getY(), handle.getZ(), PumpBlocks.valve(Direction.EAST, false));
            site.interacts.add(new Site.Interact("pump_handle_" + i, handle, (live, player) -> of(live).pump(nth)));
        }
        site.onSetup.add(live -> {
            PumpRaft raft = new PumpRaft(live, cx, cz);
            live.memory().put("pump_raft", raft);
            for (int i = 0; i < RIDES.size(); i++) {
                if (!live.facts().has(PLACE, RIDES.get(i).id)) continue;
                raft.height = (i + 1) * RISE;
                raft.fill();
            }
            if (raft.height >= 2 * RISE) live.dropBody("pump_raft");
            live.drive("pump_raft", raft.path());
            for (int i = 0; i < RIDES.size(); i++) for (Burst b : RIDES.get(i).bursts) for (int v = 0; v < b.valves.length; v++) {
                int r = i, valve = v;
                live.onClick(valve(cx, cz, RIDES.get(i), b, b.valves[v]), player -> raft.hit(r, b, valve));
            }
            raft.tick();
        });
    }

    private static BlockPos valve(int cx, int cz, Ride ride, Burst burst, Direction way) {
        return new BlockPos(cx, ride.from + (int) burst.at + 1, cz).relative(way, VALVE);
    }

    static BlockPos handle(int cx, int cz, int ride) {
        return new BlockPos(cx - 9, RIDES.get(ride).from + 1, cz + 4);
    }

    private KinematicMover.Path path() {
        return new KinematicMover.Path() {
            @Override
            public Vec3 offset(double seconds) {
                return new Vec3(0, height, 0);
            }

            @Override
            public double topSpeed() {
                return SPEED;
            }
        };
    }

    private void pump(int nth) {
        BlockPos handle = handle(cx, cz, nth);
        boolean ready = live.facts().has(PLACE, "tanks") && nth == Math.round(height / RISE) && ride < 0 && (nth == 0 || live.isCleared("pump_gallery"));
        live.sound(handle, ready ? SoundEvents.PISTON_EXTEND : SoundEvents.COPPER_HIT, 1.4f, 0.7f);
        if (!ready) return;
        live.set(handle, PumpBlocks.valve(Direction.EAST, true));
        // Time to get aboard.
        for (int i = 0; i < 4; i++) live.after(i * WAIT / 4, () -> live.sound(new BlockPos(cx, handle.getY(), cz), SoundEvents.PISTON_CONTRACT, 2, 0.5f));
        ride = nth;
        burst = -1;
        if (nth == 1) live.stage("pump_lid");
        live.after(WAIT, () -> {
            burst = 0;
            shut = new long[0];
            live.start(RIDES.get(nth).fight);
        });
    }

    private void tick() {
        live.after(1, this::tick);
        if (ride < 0 || burst < 0 || live.playersHere().isEmpty()) return;
        Ride now = RIDES.get(ride);
        double up = height - ride * RISE, step = SPEED / 20;
        if (live.level.getGameTime() % 10 == 0) fish();
        Burst next = burst < now.bursts.size() ? now.bursts.get(burst) : null;
        if (next != null && up + step >= next.at) {
            if (shut.length == 0) {
                shut = new long[next.valves.length];
                for (int v = 0; v < shut.length; v++) turn(now, next, v, true);
                live.sound(new BlockPos(cx, now.from + (int) up, cz), SoundEvents.GENERIC_EXPLODE.value(), 0.8f, 1.6f);
            }
            runs(now, next);
            return;
        }
        // It doesn't leave without anybody.
        AABB aboard = live.site.world(Site.box(cx - 8, now.from + (int) up - 2, cz - 8, cx + 8, now.from + (int) up + 7, cz + 8));
        if (live.playersHere().stream().noneMatch(p -> !p.isSpectator() && aboard.contains(p.position()))) return;
        if (up + step >= LAST && !live.isCleared(now.fight)) return;
        height += step;
        if (live.level.getGameTime() % 30 == 0) live.sound(new BlockPos(cx, now.from + (int) up, cz), SoundEvents.WATER_AMBIENT, 1, 0.8f);
        if (up + step >= RISE) arrive(now);
        fill();
    }

    /** Whoever has been overboard for two seconds is back on the raft: from the water nobody gets up onto it. */
    private void fish() {
        AABB water = live.site.world(Site.box(cx - 12, LOWEST - 1, cz - 12, cx + 12, LOWEST + 2 * RISE, cz + 12));
        double deck = live.site.origin.getY() + LOWEST + height;
        for (ServerPlayer player : live.playersHere()) {
            boolean out = !player.isSpectator() && water.contains(player.position()) && player.getY() < deck - 0.3;
            if (!out) overboard.remove(player.getUUID());
            else if (overboard.merge(player.getUUID(), 1, Integer::sum) > 4) {
                overboard.remove(player.getUUID());
                live.run.teleport(player, live.site.world(new Vec3(cx + 0.5, LOWEST + height + 0.2, cz + 2.5)), player.getYRot());
            }
        }
    }

    /** Water comes out of every valve that is open. When all of them are shut, they stay so. */
    private void runs(Ride now, Burst set) {
        long time = live.level.getGameTime();
        boolean all = true;
        for (int v = 0; v < shut.length; v++) {
            if (time < shut[v]) continue;
            all = false;
            BlockPos at = valve(cx, cz, now, set, set.valves[v]);
            if (time == shut[v]) turn(now, set, v, true);
            Direction in = set.valves[v].getOpposite();
            Vec3 mouth = live.site.world(Vec3.atCenterOf(at)).add(in.getStepX() * 0.7, 0, in.getStepZ() * 0.7);
            live.level.sendParticles(ParticleTypes.SPLASH, mouth.x, mouth.y, mouth.z, 14, 0.25, 0.25, 0.25, 0.3);
            live.level.sendParticles(ParticleTypes.CLOUD, mouth.x, mouth.y, mouth.z, 0, in.getStepX(), 0.1, in.getStepZ(), 0.3);
            if (time % 12 == 0) live.sound(at, SoundEvents.FIRE_EXTINGUISH, 0.5f, 1.3f);
        }
        if (!all) return;
        burst++;
        shut = new long[0];
        live.sound(new BlockPos(cx, valve(cx, cz, now, set, set.valves[0]).getY(), cz), SoundEvents.PISTON_EXTEND, 2, 0.6f);
    }

    private void hit(int ofRide, Burst set, int valve) {
        if (ride != ofRide || burst < 0 || shut.length == 0 || RIDES.get(ride).bursts.get(burst) != set) return;
        long time = live.level.getGameTime();
        if (time < shut[valve]) return;
        shut[valve] = time + set.holds;
        turn(RIDES.get(ride), set, valve, false);
    }

    private void turn(Ride now, Burst set, int valve, boolean open) {
        BlockPos at = valve(cx, cz, now, set, set.valves[valve]);
        live.set(at, PumpBlocks.valve(set.valves[valve].getOpposite(), open));
        live.sound(at, open ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE, 1.3f, open ? 1.3f : 0.7f);
    }

    private void arrive(Ride now) {
        height = (ride + 1) * RISE;
        ride = -1;
        live.facts().mark(PLACE, now.id);
        int feet = LOWEST + (int) height;
        live.sound(new BlockPos(cx, feet, cz), SoundEvents.WOOD_PLACE, 2, 0.6f);
        if (height < 2 * RISE) return;
        // The basin's floor closes under everybody, and the raft has done its work.
        AABB shaft = live.site.world(Site.box(cx - 12, feet - 4, cz - 12, cx + 12, feet + 3, cz + 12));
        live.unstage("pump_lid");
        live.dropBody("pump_raft");
        for (ServerPlayer player : live.playersHere()) {
            if (!shaft.intersects(player.getBoundingBox())) continue;
            Vec3 at = player.position().subtract(Vec3.atLowerCornerOf(live.site.origin));
            if (at.y < feet + 0.5) live.run.teleport(player, live.site.world(new Vec3(at.x, feet + 0.05, at.z)), player.getYRot());
        }
    }

    /** Fills the shaft up to under the raft, and round it as high as the raft lies. */
    private void fill() {
        int top = LOWEST - 1 + (int) Math.floor(height + 0.01);
        // Under the basin's floor it stays a block lower.
        if (top >= LOWEST - 1 + 2 * RISE) top--;
        for (int y = Math.max(LOWEST - 1, filled); y <= top; y++) {
            for (int dx = -12; dx <= 12; dx++) for (int dz = -12; dz <= 12; dz++) {
                if (Math.hypot(dx, dz) > 12.2 || y == top && raft(dx, dz)) continue;
                BlockPos at = new BlockPos(cx + dx, y, cz + dz);
                if (live.level.getBlockState(live.site.world(at)).isAir()) live.set(at, Blocks.WATER.defaultBlockState());
            }
        }
        filled = top;
    }

    // ---- For the robot -----------------------------------------------------------------------------------

    public double height() {
        return height;
    }

    public boolean rides() {
        return ride >= 0;
    }

    /** The valves water comes out of now. */
    public List<BlockPos> leaks() {
        List<BlockPos> out = new ArrayList<>();
        if (ride < 0 || burst < 0 || shut.length == 0) return out;
        Burst set = RIDES.get(ride).bursts.get(burst);
        for (int v = 0; v < shut.length; v++) if (live.level.getGameTime() >= shut[v]) out.add(valve(cx, cz, RIDES.get(ride), set, set.valves[v]));
        return out;
    }
}
