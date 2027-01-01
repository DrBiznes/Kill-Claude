package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.RanchLook;
import com.killclaude.ranch.play.PlaySpots;
import com.killclaude.ranch.play.Rail;
import com.killclaude.ranch.play.RailCarEntity;
import com.killclaude.ranch.play.RailLine;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.rooms.content.hub.RanchRailway;
import com.killclaude.rooms.content.hub.RanchSites;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The little railway as it is painted and laid (docs/RANCH.md §4): the line joins up, nothing stands in its way, and one can ride it. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class RanchRailwayGameTests {
    private RanchRailwayGameTests() {}

    private static final String BATCH = "ranch_railway_";

    /** The hub's ground round the railway in the test level, with its chunks ticking. */
    private static Site ground(GameTestHelper helper, boolean ticking) {
        ServerLevel level = helper.getLevel();
        Site land = Levels.get(HubLayout.LAND.id(true)).join();
        BoundingBox b = RanchSites.of(Building.RAILWAY).box().inflatedBy(3);
        BlockPos from = land.world(new BlockPos(b.minX(), 0, b.minZ())), to = land.world(new BlockPos(b.maxX(), 0, b.maxZ()));
        for (int x = from.getX() >> 4; x <= to.getX() >> 4; x++) for (int z = from.getZ() >> 4; z <= to.getZ() >> 4; z++) level.setChunkForced(x, z, ticking);
        return land;
    }

    private static void paint(GameTestHelper helper, Site land, int at) {
        ServerLevel level = helper.getLevel();
        BoundingBox b = RanchSites.of(Building.RAILWAY).box().inflatedBy(3);
        for (int x = b.minX(); x <= b.maxX(); x++) for (int z = b.minZ(); z <= b.maxZ(); z++) for (int y = b.minY(); y <= b.maxY(); y++) {
            level.setBlock(land.world(new BlockPos(x, y, z)), land.volume.at(x, y, z), 2 | 16);
        }
        RanchLook.put(level, land, Building.RAILWAY, at);
        Rail.lay(level, at);
    }

    private static void eachLevel(GameTestHelper helper, IntConsumer look) {
        Site land = ground(helper, true);
        helper.runAfterDelay(40, () -> {
            for (int at = 1; at <= Building.TOP; at++) {
                paint(helper, land, at);
                look.accept(at);
            }
            RanchLook.put(helper.getLevel(), land, Building.RAILWAY, 0);
            ground(helper, false);
            helper.succeed();
        });
    }

    private static List<Direction> exits(RailShape shape) {
        return switch (shape) {
            case NORTH_SOUTH -> List.of(Direction.NORTH, Direction.SOUTH);
            case EAST_WEST -> List.of(Direction.EAST, Direction.WEST);
            case SOUTH_EAST -> List.of(Direction.SOUTH, Direction.EAST);
            case SOUTH_WEST -> List.of(Direction.SOUTH, Direction.WEST);
            case NORTH_WEST -> List.of(Direction.NORTH, Direction.WEST);
            case NORTH_EAST -> List.of(Direction.NORTH, Direction.EAST);
            default -> List.of();
        };
    }

    /** Every rail leads to the one before and after it, and the walls of the tunnels stay joined. */
    @GameTest(template = "empty", batch = BATCH + "rails", timeoutTicks = 200)
    public static void ranchRailwayRailsJoinUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        eachLevel(helper, at -> {
            List<BlockPos> cells = RailLine.of(at).cells();
            for (int i = 0; i < cells.size(); i++) {
                BlockState is = level.getBlockState(HubLayout.LAND.world(cells.get(i)));
                check(helper, is.is(Blocks.RAIL), "level " + at + ": no rail at " + cells.get(i));
                List<Direction> exits = exits(is.getValue(RailBlock.SHAPE));
                for (int step : new int[] {-1, 1}) {
                    BlockPos next = cells.get(Math.floorMod(i + step, cells.size())), here = cells.get(i);
                    check(helper, exits.stream().anyMatch(d -> here.relative(d).equals(next)), "level " + at + ": the rail at " + here + " doesn't lead to " + next + ": " + is);
                }
            }
            if (at == 3) RanchRailway.tunnelWalls().forEach((pos, wall) -> check(helper, level.getBlockState(HubLayout.LAND.world(pos)) == wall, "the tunnel wall at " + pos + " came apart: " + level.getBlockState(HubLayout.LAND.world(pos))));
        });
    }

    /** Over a crossing nothing stands but the rails. */
    @GameTest(template = "empty", batch = BATCH + "crossings", timeoutTicks = 200)
    public static void ranchRailwayCrossingsAreFlat(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RanchSites.Spot spot = RanchSites.of(Building.RAILWAY);
        int cx = (int) Math.floor(HubRanch.MIDDLE.x), cz = (int) Math.floor(HubRanch.MIDDLE.z), f = (int) HubRanch.MIDDLE.y;
        eachLevel(helper, at -> {
            if (at < 2) return;
            for (int dx = -21; dx <= 21; dx++) for (int dz = -21; dz <= 21; dz++) {
                if (!spot.has(cx + dx, f, cz + dz) || !RanchRailway.crossing(dx, dz)) continue;
                for (int y = f; y <= f + 6; y++) {
                    BlockState is = level.getBlockState(HubLayout.LAND.world(new BlockPos(cx + dx, y, cz + dz)));
                    check(helper, is.isAir() || y == f && is.is(Blocks.RAIL), "level " + at + ": " + is + " stands on the crossing at " + dx + " " + (y - f) + " " + dz);
                }
            }
        });
    }

    /** A box as wide as a car and as high as a passenger's head, once round, against what is painted and what the hub has. */
    @GameTest(template = "empty", batch = BATCH + "way", timeoutTicks = 200)
    public static void ranchRailwayWayIsClear(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        eachLevel(helper, at -> {
            RailLine line = RailLine.of(at);
            for (int time = 0; time < line.round(); time++) {
                Vec3 feet = HubLayout.LAND.world(line.car(0, time).feet());
                AABB body = new AABB(feet.x - 0.45, feet.y + 0.05, feet.z - 0.45, feet.x + 0.45, feet.y + 2.6, feet.z + 0.45);
                check(helper, level.noBlockCollision(null, body), "level " + at + ": something is in the way at " + line.car(0, time).feet().subtract(HubRanch.MIDDLE));
            }
        });
    }

    /** People can wait where PlaySpots says. */
    @GameTest(template = "empty", batch = BATCH + "platform", timeoutTicks = 200)
    public static void ranchRailwayPlatformIsFree(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        eachLevel(helper, at -> {
            for (PlaySpots.Spot spot : PlaySpots.of(Building.RAILWAY, at, PlaySpots.Place.PLATFORM)) {
                Vec3 feet = HubLayout.LAND.world(spot.feet());
                check(helper, level.noBlockCollision(null, new AABB(feet.x - 0.3, feet.y + 0.01, feet.z - 0.3, feet.x + 0.3, feet.y + 1.8, feet.z + 0.3)), "level " + at + ": no room at " + spot.feet());
                check(helper, !level.noBlockCollision(null, new AABB(feet.x - 0.25, feet.y - 0.2, feet.z - 0.25, feet.x + 0.25, feet.y, feet.z + 0.25)), "level " + at + ": nothing to stand on at " + spot.feet());
            }
        });
    }

    /** A click sits one down, the train carries them, and getting off is on free ground beside it. */
    @GameTest(template = "empty", batch = BATCH + "ride", timeoutTicks = 300)
    public static void ranchRailwayCarriesPeople(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Site land = ground(helper, true);
        // Right after the look that would take these cars away again, as nobody has built them.
        int wait = 40 + Math.floorMod(1 - (level.getServer().getTickCount() + 40), 20);
        helper.runAfterDelay(wait, () -> {
            paint(helper, land, 2);
            List<RailCarEntity> cars = new ArrayList<>(Rail.keep(level, 2));
            check(helper, cars.size() == 3, "cars: " + cars.size());
            ServerPlayer player = TestKit.fakePlayer(level);
            Vec3 platform = HubLayout.LAND.world(PlaySpots.of(Building.RAILWAY, 2, PlaySpots.Place.PLATFORM).get(0).feet());
            player.teleportTo(level, platform.x, platform.y, platform.z, 0, 0);
            cars.stream().filter(one -> one.number() == 0).findFirst().orElseThrow().interact(player, InteractionHand.MAIN_HAND);
            check(helper, player.getVehicle() == null, "a person sat in the engine, under a roof that is too low for them");
            RailCarEntity car = cars.stream().filter(one -> one.number() == 1).findFirst().orElseThrow();
            car.interact(player, InteractionHand.MAIN_HAND);
            check(helper, player.getVehicle() == car, "the click did not sit them down");
            check(helper, Rail.taken(level, 2) && !Rail.taken(level, 1) && !Rail.taken(level, 0), "not the last seat of the car is taken");
            helper.runAfterDelay(10, () -> {
                Vec3 seat = HubLayout.LAND.world(PlaySpots.seat(2, 2, level.getGameTime()).feet());
                check(helper, player.getVehicle() == car && player.position().add(0, player.getVehicleAttachmentPoint(car).y, 0).distanceTo(seat) < 0.7, "not on the seat: " + player.position() + " for " + seat);
                player.stopRiding();
                Vec3 at = player.position();
                check(helper, at.distanceTo(car.position()) < 3.5, "set down far off: " + at);
                check(helper, level.noCollision(player, player.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(at)), "set down inside of something at " + at);
                check(helper, !level.noBlockCollision(null, new AABB(at.x - 0.25, at.y - 0.6, at.z - 0.25, at.x + 0.25, at.y, at.z + 0.25)), "set down in the air at " + at);
                check(helper, !Rail.taken(level, 2), "the seat stays taken");
                Rail.keep(level, 0);
                check(helper, cars.stream().allMatch(RailCarEntity::isRemoved), "cars are left");
                TestKit.leave(player);
                RanchLook.put(level, land, Building.RAILWAY, 0);
                ground(helper, false);
                helper.succeed();
            });
        });
    }
}
