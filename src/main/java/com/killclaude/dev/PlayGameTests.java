package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.RanchLook;
import com.killclaude.ranch.play.PlayModule;
import com.killclaude.ranch.play.PlaySpots;
import com.killclaude.ranch.play.PlaySpots.Place;
import com.killclaude.ranch.play.RailLine;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.RanchSites;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The play things as they are painted (docs/RANCH.md §4): whether pets, people and the train fit where {@link PlaySpots} puts them. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class PlayGameTests {
    private PlayGameTests() {}

    private static final String BATCH = "ranch_play_";

    /** The four, painted into the test level at each level one after the other, and the empty meadow again. */
    private static void each(GameTestHelper helper, Building thing, IntConsumer look) {
        ServerLevel level = helper.getLevel();
        Site land = Levels.get(HubLayout.LAND.id(true)).join();
        BoundingBox b = RanchSites.of(thing).box().inflatedBy(8);
        BlockPos from = land.world(new BlockPos(b.minX(), 0, b.minZ())), to = land.world(new BlockPos(b.maxX(), 0, b.maxZ()));
        for (int x = from.getX() >> 4; x <= to.getX() >> 4; x++) for (int z = from.getZ() >> 4; z <= to.getZ() >> 4; z++) level.setChunkForced(x, z, true);
        helper.runAfterDelay(40, () -> {
            // The ground round it, for whoever waits there.
            for (int x = b.minX(); x <= b.maxX(); x++) for (int z = b.minZ(); z <= b.maxZ(); z++) for (int y = b.minY(); y <= b.maxY(); y++) {
                level.setBlock(land.world(new BlockPos(x, y, z)), land.volume.at(x, y, z), 2 | 16);
            }
            for (int at = 1; at <= Building.TOP; at++) {
                RanchLook.put(level, land, thing, at);
                look.accept(at);
            }
            RanchLook.put(level, land, thing, 0);
            for (int x = from.getX() >> 4; x <= to.getX() >> 4; x++) for (int z = from.getZ() >> 4; z <= to.getZ() >> 4; z++) level.setChunkForced(x, z, false);
            helper.succeed();
        });
    }

    private static AABB box(Vec3 feet, double wide, double low, double high) {
        return new AABB(feet.x - wide / 2, feet.y + low, feet.z - wide / 2, feet.x + wide / 2, feet.y + high, feet.z + wide / 2);
    }

    private static void spots(GameTestHelper helper, Building thing) {
        ServerLevel level = helper.getLevel();
        check(helper, !PlayModule.outline(thing).isEmpty(), thing + " has no outline to sell it by");
        AABB site = AABB.of(RanchSites.of(thing).box()).inflate(0.01);
        PlayModule.outline(thing).forEach(box -> check(helper, site.contains(box.getMinPosition()) && site.contains(box.getMaxPosition()), thing + ": the outline leaves its spot: " + box));
        List<String> wrong = new ArrayList<>();
        each(helper, thing, at -> {
            for (Place place : Place.values()) for (PlaySpots.Spot spot : PlaySpots.of(thing, at, place)) {
                Vec3 feet = HubLayout.LAND.world(spot.feet());
                String who = thing + " " + at + " " + place + " " + spot.feet();
                // The slide's ends are in the chute, and seats touch what they stand before.
                double wide = place == Place.SLIDE_TOP || place == Place.SLIDE_BOTTOM ? 0.3 : 0.5;
                if (!level.noBlockCollision(null, box(feet, wide, 0.05, 0.75))) wrong.add(who + " is inside of something");
                if (place == Place.FLOAT) {
                    if (!level.getFluidState(BlockPos.containing(feet)).is(FluidTags.WATER)) wrong.add(who + " is no water");
                    if (!level.getFluidState(BlockPos.containing(feet.add(0, 0.75, 0))).isEmpty()) wrong.add(who + " is under water");
                } else if (place != Place.BOUNCE && place != Place.SLIDE_TOP && place != Place.SLIDE_BOTTOM && place != Place.TUNNEL) {
                    // Or a rung: the top of a ladder is on it.
                    boolean rung = level.getBlockState(BlockPos.containing(feet.add(0, -0.5, 0))).is(BlockTags.CLIMBABLE);
                    if (!rung && level.noBlockCollision(null, box(feet, 0.5, -0.2, 0))) wrong.add(who + " has nothing under its feet");
                } else if (place == Place.BOUNCE) {
                    if (!level.noBlockCollision(null, box(feet, 0.6, 0.05, at == 3 ? 14 : 5))) wrong.add(who + " has no room to jump");
                }
            }
            check(helper, wrong.isEmpty(), wrong.size() + " places are wrong: " + String.join("; ", wrong));
        });
    }

    @GameTest(template = "empty", batch = BATCH + "trampoline", timeoutTicks = 200)
    public static void playTrampolineHasItsPlaces(GameTestHelper helper) {
        spots(helper, Building.TRAMPOLINE);
    }

    @GameTest(template = "empty", batch = BATCH + "stage", timeoutTicks = 200)
    public static void playStageHasItsPlaces(GameTestHelper helper) {
        spots(helper, Building.SPARRING_STAGE);
    }

    @GameTest(template = "empty", batch = BATCH + "pool", timeoutTicks = 200)
    public static void playPoolHasItsPlaces(GameTestHelper helper) {
        spots(helper, Building.SWIMMING_POOL);
        for (double share = 0; share < 0.95; share += 0.1) check(helper, PlaySpots.slide(share).y > PlaySpots.slide(share + 0.1).y, "the slide goes up at " + share);
    }

    @GameTest(template = "empty", batch = BATCH + "railway", timeoutTicks = 200)
    public static void playRailwayHasItsPlaces(GameTestHelper helper) {
        spots(helper, Building.RAILWAY);
    }

    /** Every car, once round: nothing is in the way of it or of who sits on it, and nobody has to climb over the rails. */
    @GameTest(template = "empty", batch = BATCH + "train", timeoutTicks = 200)
    public static void playTrainRunsFree(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        each(helper, Building.RAILWAY, at -> {
            RailLine line = RailLine.of(at);
            for (int time = 0; time < line.round(); time += 2) for (int car = 0; car < line.cars(); car++) {
                Vec3 feet = HubLayout.LAND.world(line.car(car, time).feet());
                check(helper, level.noBlockCollision(null, box(feet, 0.9, 0.05, 1.9)), "railway " + at + ": car " + car + " runs into something at " + line.car(car, time).feet());
                check(helper, !level.noBlockCollision(null, box(feet, 0.5, -0.4, 0)), "railway " + at + ": no ground under the rails at " + line.car(car, time).feet());
            }
            for (int seat = 0; seat < PlaySpots.seats(at); seat++) check(helper, PlaySpots.seat(at, seat, 0) != null, "no seat " + seat);
        });
    }
}
