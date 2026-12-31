package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.RanchLook;
import com.killclaude.ranch.play.PlaySpots;
import com.killclaude.ranch.play.PlaySpots.Place;
import com.killclaude.ranch.play.Pool;
import com.killclaude.ranch.play.PoolSlideEntity;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.RanchSites;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The swimming pool (docs/RANCH.md §4): its water stays in, and the ways up, down the slide and off the boards are free. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class RanchPoolGameTests {
    private RanchPoolGameTests() {}

    private static final String BATCH = "ranch_pool_";

    /** Paints the pool into the test level and calls back with it there; the callback ends the test. */
    private static void painted(GameTestHelper helper, Consumer<Painted> then) {
        ServerLevel level = helper.getLevel();
        Site land = Levels.get(HubLayout.LAND.id(true)).join();
        BoundingBox b = RanchSites.of(Building.SWIMMING_POOL).box().inflatedBy(8);
        BlockPos from = land.world(new BlockPos(b.minX(), 0, b.minZ())), to = land.world(new BlockPos(b.maxX(), 0, b.maxZ()));
        for (int x = from.getX() >> 4; x <= to.getX() >> 4; x++) for (int z = from.getZ() >> 4; z <= to.getZ() >> 4; z++) level.setChunkForced(x, z, true);
        helper.runAfterDelay(40, () -> {
            for (int x = b.minX(); x <= b.maxX(); x++) for (int z = b.minZ(); z <= b.maxZ(); z++) for (int y = b.minY(); y <= b.maxY(); y++) {
                level.setBlock(land.world(new BlockPos(x, y, z)), land.volume.at(x, y, z), 2 | 16);
            }
            then.accept(new Painted(level, land, () -> {
                RanchLook.put(level, land, Building.SWIMMING_POOL, 0);
                for (int x = from.getX() >> 4; x <= to.getX() >> 4; x++) for (int z = from.getZ() >> 4; z <= to.getZ() >> 4; z++) level.setChunkForced(x, z, false);
                helper.succeed();
            }));
        });
    }

    private record Painted(ServerLevel level, Site land, Runnable done) {
        void at(int to) {
            RanchLook.put(level, land, Building.SWIMMING_POOL, to);
        }
    }

    private static AABB box(Vec3 feet, double wide, double low, double high) {
        return new AABB(feet.x - wide / 2, feet.y + low, feet.z - wide / 2, feet.x + wide / 2, feet.y + high, feet.z + wide / 2);
    }

    private static boolean water(BlockState state) {
        return state.getFluidState().is(FluidTags.WATER);
    }

    /** Every water block is a source with water or something solid on each side and under it, so nothing runs out. */
    @GameTest(template = "empty", batch = BATCH + "water", timeoutTicks = 200)
    public static void ranchPoolWaterStaysIn(GameTestHelper helper) {
        painted(helper, p -> {
            BoundingBox b = RanchSites.of(Building.SWIMMING_POOL).box();
            for (int at = 1; at <= Building.TOP; at++) {
                p.at(at);
                int wet = 0;
                List<String> wrong = new ArrayList<>();
                for (int x = b.minX(); x <= b.maxX(); x++) for (int y = b.minY(); y <= b.maxY(); y++) for (int z = b.minZ(); z <= b.maxZ(); z++) {
                    BlockPos pos = p.land.world(new BlockPos(x, y, z));
                    BlockState state = p.level.getBlockState(pos);
                    if (!water(state)) continue;
                    wet++;
                    if (!state.getFluidState().isSource()) wrong.add("flows at " + x + " " + y + " " + z);
                    for (Direction side : Direction.values()) {
                        if (side == Direction.UP) continue;
                        BlockState next = p.level.getBlockState(pos.relative(side));
                        if (!water(next) && next.getCollisionShape(p.level, pos.relative(side)).isEmpty()) wrong.add("runs out " + side + " at " + x + " " + y + " " + z + " into " + next);
                    }
                }
                check(helper, wet >= (at == 1 ? 9 : 100) && wrong.isEmpty(), "pool " + at + " with " + wet + " water: " + wrong);
            }
            p.done.run();
        });
    }

    /** The places have room and ground, the two ways up are scaffolding all the way, and the boards are over deep water. */
    @GameTest(template = "empty", batch = BATCH + "places", timeoutTicks = 200)
    public static void ranchPoolWaysAreFree(GameTestHelper helper) {
        painted(helper, p -> {
            for (int at = 1; at <= Building.TOP; at++) {
                p.at(at);
                for (Place place : new Place[] {Place.CLIMB, Place.EDGE, Place.SLIDE_TOP, Place.SLIDE_BOTTOM}) for (PlaySpots.Spot spot : PlaySpots.of(Building.SWIMMING_POOL, at, place)) {
                    Vec3 feet = HubLayout.LAND.world(spot.feet());
                    String who = "pool " + at + " " + place + " " + spot.feet();
                    check(helper, p.level.noBlockCollision(null, box(feet, place == Place.SLIDE_BOTTOM ? 0.3 : 0.6, 0.05, 0.75)), who + " is inside of something");
                    if (place == Place.CLIMB || place == Place.EDGE) check(helper, !p.level.noBlockCollision(null, box(feet, 0.5, -0.2, 0)), who + " has nothing under its feet");
                }
                List<PlaySpots.Spot> climbs = PlaySpots.of(Building.SWIMMING_POOL, at, Place.CLIMB);
                for (int i = 0; i + 1 < climbs.size(); i += 2) {
                    BlockPos foot = BlockPos.containing(HubLayout.LAND.world(climbs.get(i).feet()));
                    int top = (int) Math.floor(HubLayout.LAND.world(climbs.get(i + 1).feet()).y + 0.01);
                    for (int y = foot.getY(); y < top; y++) check(helper, p.level.getBlockState(foot.atY(y)).is(Blocks.SCAFFOLDING), "pool " + at + ": no rung at " + foot.atY(y));
                }
                if (at >= 2) for (double share = 0; share <= 1.001; share += 0.05) {
                    Vec3 seat = HubLayout.LAND.world(PlaySpots.slide(share)).add(0, PoolSlideEntity.LIFT, 0);
                    check(helper, p.level.noBlockCollision(null, box(seat, 0.6, 0.05, 1.8)), "pool " + at + ": something is in the slide's way at " + share);
                }
                for (PlaySpots.Spot edge : PlaySpots.of(Building.SWIMMING_POOL, at, Place.EDGE)) {
                    double turn = Math.toRadians(edge.yaw());
                    Vec3 over = HubLayout.LAND.world(edge.feet()).add(-Math.sin(turn) * 0.8, 0, Math.cos(turn) * 0.8);
                    double surface = HubLayout.LAND.world(PlaySpots.slide(0)).y - PlaySpots.SLIDE + PlaySpots.WATER;
                    check(helper, p.level.noBlockCollision(null, new AABB(over.x - 0.3, surface - 2.8, over.z - 0.3, over.x + 0.3, over.y + 1.8, over.z + 0.3)), "pool " + at + ": the dive off " + edge.feet() + " hits something");
                    for (int deep = 0; deep < 3; deep++) check(helper, water(p.level.getBlockState(BlockPos.containing(over.x, surface - 0.1 - deep, over.z))), "pool " + at + ": shallow under " + edge.feet());
                }
            }
            p.done.run();
        });
    }

    /** Somebody put on the top of the slide sits down, goes down it and ends in the water. */
    @GameTest(template = "empty", batch = BATCH + "slide", timeoutTicks = 200)
    public static void ranchPoolSlideEndsInTheWater(GameTestHelper helper) {
        painted(helper, p -> {
            p.at(2);
            ServerPlayer player = TestKit.fakePlayer(p.level);
            Vec3 top = HubLayout.LAND.world(PlaySpots.slide(0));
            player.teleportTo(p.level, top.x, top.y, top.z, 180, 0);
            check(helper, Pool.tryBoard(player) && player.getVehicle() instanceof PoolSlideEntity, "didn't sit down on the slide");
            long from = p.level.getGameTime();
            TestKit.eachTick(helper, () -> {
                if (player.isRemoved()) return;
                // Nobody's game moves this one, so the server does, once it is off the seat.
                if (!player.isPassenger()) player.doTick();
                if (!player.isPassenger() && player.isInWater()) {
                    check(helper, p.level.getGameTime() - from <= 80, "it took " + (p.level.getGameTime() - from) + " ticks");
                    TestKit.leave(player);
                    p.done.run();
                } else if (p.level.getGameTime() - from > 80) {
                    check(helper, false, "not in the water at " + player.position() + ", riding " + player.getVehicle());
                }
            });
        });
    }
}
