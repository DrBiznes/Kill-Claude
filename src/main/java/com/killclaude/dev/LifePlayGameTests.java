package com.killclaude.dev;

import static com.killclaude.dev.LifeGameTests.check;
import static com.killclaude.dev.LifeGameTests.until;

import com.killclaude.KillClaude;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.life.HomePet;
import com.killclaude.ranch.life.Meadow;
import com.killclaude.ranch.life.Prop;
import com.killclaude.ranch.life.Toy;
import com.killclaude.ranch.play.PlaySpots;
import com.killclaude.ranch.play.Rail;
import com.killclaude.ranch.play.RailCarEntity;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.subagent.Herd;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The games on the play things and with people, broken off at any moment, and with people in the way (docs/RANCH.md §13). */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class LifePlayGameTests {
    private LifePlayGameTests() {}

    private static final List<String> MINE = List.of("trampoline", "springboard", "bout", "floating", "water_fight", "cannonball", "pool_slide", "train", "fetch", "toss", "fling", "swing", "crate_tower");
    /** When each is broken off, in ticks after its beginning. */
    private static final int[] WHEN = {45, 130, 210, 290, 380, 520, 700, 900};

    private static AABB all(Meadow meadow) {
        return AABB.ofSize(meadow.world(HubRanch.MIDDLE), 160, 90, 160);
    }

    private static int props(Meadow meadow) {
        return meadow.level.getEntitiesOfClass(Prop.class, all(meadow), one -> !one.isRemoved()).size();
    }

    /** Whoever is taken along, a player who leaves and a building that changes: nobody hangs in the air or stands on a tower, and no thing is left. */
    @GameTest(template = "empty", timeoutTicks = 60000, batch = "ranch_life_play_1")
    public static void lifePlayBreaksOffAnywhere(GameTestHelper helper) {
        ServerLevel level = LifeGameTests.ranch(helper);
        ServerPlayer a = LifeGameTests.player(level, 34), b = LifeGameTests.player(level, 0);
        int[] built = {3};
        Meadow meadow = LifeGameTests.meadow(level, one -> one.boost() == null ? one.first() : built[0]);
        Vec3 aside = meadow.world(HubRanch.MIDDLE.add(-3, 0, 5));
        for (ServerPlayer one : List.of(a, b)) one.teleportTo(level, aside.x, aside.y, aside.z, Set.of(), 0, 0);
        until(helper, meadow, List.of(a, b), 60, () -> meadow.ticks() > 40, "", () -> {
            meadow.quiet = true;
            meadow.stopAll();
            List<int[]> left = new ArrayList<>();
            for (int i = 0; i < MINE.size(); i++) for (int k = 0; k < WHEN.length; k++) left.add(new int[] {i, WHEN[k], k});
            breakOff(helper, meadow, a, b, built, left, props(meadow));
        });
    }

    private static void breakOff(GameTestHelper helper, Meadow meadow, ServerPlayer a, ServerPlayer b, int[] built, List<int[]> left, int props) {
        List<ServerPlayer> here = List.of(a, b);
        if (left.isEmpty()) {
            meadow.close();
            check(helper, LifeGameTests.left(meadow.level) == 0 && props(meadow) == 0 && PhysicsRegistry.bodies(meadow.level, "ranch_life").isEmpty(), "something is left after the ranch closed");
            TestKit.leave(a);
            TestKit.leave(b);
            helper.succeed();
            return;
        }
        int[] next = left.removeFirst();
        String id = MINE.get(next[0]);
        check(helper, meadow.force(id), id + " doesn't begin");
        int until = meadow.ticks() + next[1];
        until(helper, meadow, here, next[1] + 5, () -> meadow.ticks() >= until || meadow.going().stream().noneMatch(one -> one.id().equals(id)), "", () -> {
            var now = meadow.going().stream().filter(one -> one.id().equals(id)).findFirst().orElse(null);
            // It was shorter than that: later is no use either.
            if (now == null) left.removeIf(other -> other[0] == next[0]);
            List<HomePet> cast = now == null ? List.of() : now.cast();
            Set<HomePet> up = new HashSet<>();
            for (HomePet pet : cast) if (pet.propped() || pet.leaping()) up.add(pet);
            if (now != null) switch (next[2] % 3) {
                case 0 -> {
                    HomePet gone = now.cast().get(next[1] / 10 % now.cast().size());
                    Herd.take(a, gone.one().key());
                    meadow.tick(here);
                    check(helper, gone.isRemoved(), id + " holds on to one that was taken along");
                    Herd.take(a, "");
                    meadow.stopAll();
                }
                case 1 -> {
                    built[0] = 2;
                    meadow.tick(here);
                    built[0] = 3;
                    meadow.tick(here);
                }
                default -> meadow.stopAll();
            }
            int later = meadow.ticks() + 30;
            // Whoever has found something new to do by then may fall out of that.
            Set<HomePet> others = new HashSet<>();
            until(helper, meadow, here, 40, () -> {
                meadow.going().forEach(one -> others.addAll(one.cast()));
                meadow.stopAll();
                return meadow.ticks() >= later;
            }, "", () -> {
                String at = id + ", broken off after " + next[1] + ": ";
                // Only those that were in it: the others stroll where they like, up a step or onto a wall.
                for (HomePet pet : cast) if (!pet.isRemoved() && pet.seen() != HomePet.Seen.NAP && !pet.nap() && !others.contains(pet)) {
                    check(helper, pet.loop().isEmpty() && !pet.propped() && !pet.isPassenger(), at + "one is still at it");
                    // Whoever the game had off the ground is down again, on the grass or on whatever it has strolled onto since.
                    if (up.contains(pet)) check(helper, !pet.leaping() && (pet.getY() < meadow.world(HubRanch.MIDDLE).y + 0.8 || !meadow.level.noCollision(pet, pet.getBoundingBox().move(0, -0.6, 0))), at + "one hangs at " + meadow.local(pet.position()).subtract(HubRanch.MIDDLE));
                }
                check(helper, props(meadow) == props, at + (props(meadow) - props) + " things are left");
                // The ball and the swing have their own bodies; what a game makes is the crates.
                check(helper, PhysicsRegistry.bodies(meadow.level, "ranch_life/crates").isEmpty(), at + "crates are left");
                check(helper, meadow.level.getEntitiesOfClass(Toy.class, all(meadow), toy -> !toy.isRemoved() && (toy.kind() == Toy.Kind.HAND || toy.kind() == Toy.Kind.SEAT)).isEmpty(), at + "a seat is left");
                check(helper, meadow.taken("") == 0, at + "a place is still taken");
                breakOff(helper, meadow, a, b, built, left, props);
            });
        });
    }

    /** On a mat with a person on it nobody bounces, and nobody begins a bout with one in the ring. */
    @GameTest(template = "empty", timeoutTicks = 2000, batch = "ranch_life_play_2")
    public static void lifePlayLeavesPeopleAlone(GameTestHelper helper) {
        ServerLevel level = LifeGameTests.ranch(helper);
        ServerPlayer a = LifeGameTests.player(level, 34), b = LifeGameTests.player(level, 0);
        Meadow meadow = LifeGameTests.meadow(level, 3);
        List<ServerPlayer> here = List.of(a, b);
        until(helper, meadow, here, 10, () -> meadow.ticks() > 3, "", () -> {
            Vec3 ring = meadow.world(PlaySpots.of(Building.SPARRING_STAGE, 3, PlaySpots.Place.FIGHTER).getFirst().feet());
            b.teleportTo(level, ring.x, ring.y, ring.z, Set.of(), 0, 0);
            check(helper, !meadow.force("bout"), "a bout began round a person in the ring");
            Vec3 mat = meadow.world(PlaySpots.of(Building.TRAMPOLINE, 3, PlaySpots.Place.BOUNCE).getFirst().feet()), other = meadow.world(PlaySpots.of(Building.TRAMPOLINE, 3, PlaySpots.Place.BOUNCE).getLast().feet());
            b.teleportTo(level, mat.x, mat.y, mat.z, Set.of(), 0, 0);
            check(helper, !meadow.force("springboard"), "one climbed to jump on somebody's head");
            check(helper, meadow.force("trampoline"), "the trampoline doesn't begin");
            boolean[] bounced = {false};
            until(helper, meadow, here, 700, () -> {
                for (HomePet pet : meadow.pets()) {
                    // On the grass beside it is no harm, and once they have gone to the other mat this one is free.
                    check(helper, meadow.ticks() >= 300 || pet.position().subtract(mat).horizontalDistance() > 1.2 || Math.abs(pet.getY() - mat.y) > 0.5 || pet.leaping(), "one stands on the mat of a person");
                    bounced[0] |= pet.position().subtract(other).horizontalDistance() < 0.1 && pet.getY() > other.y + 2;
                }
                // Then they want the other mat too.
                if (meadow.ticks() == 300) b.teleportTo(level, other.x, other.y, other.z, Set.of(), 0, 0);
                return meadow.ticks() > 380;
            }, "", () -> {
                check(helper, bounced[0], "nobody used the other mat");
                check(helper, meadow.pets().stream().noneMatch(pet -> pet.position().subtract(other).horizontalDistance() < 0.1), "they did not make room");
                meadow.close();
                TestKit.leave(a);
                TestKit.leave(b);
                helper.succeed();
            });
        });
    }

    private static long sit(Meadow meadow) {
        return meadow.going().stream().filter(one -> one.id().equals("train")).flatMap(one -> one.cast().stream()).filter(pet -> pet.loop().equals("sit")).count();
    }

    /** What the meadow costs while everybody out there is busy, with a whole ranch and one player: in the middle and at the worst. */
    @GameTest(template = "empty", timeoutTicks = 3000, batch = "ranch_life_play_4")
    public static void lifePlayCost(GameTestHelper helper) {
        ServerLevel level = LifeGameTests.ranch(helper);
        ServerPlayer a = LifeGameTests.player(level, 34);
        Meadow meadow = LifeGameTests.meadow(level, 3);
        List<Long> took = new ArrayList<>();
        int[] busy = {0};
        meadow.everything(2000);
        cost(helper, meadow, a, took, busy);
    }

    private static void cost(GameTestHelper helper, Meadow meadow, ServerPlayer a, List<Long> took, int[] busy) {
        long from = System.nanoTime();
        meadow.tick(List.of(a));
        took.add(System.nanoTime() - from);
        busy[0] += (int) meadow.pets().stream().filter(pet -> pet.seen() == HomePet.Seen.BUSY).count();
        if (took.size() < 1500) {
            helper.runAfterDelay(1, () -> cost(helper, meadow, a, took, busy));
            return;
        }
        List<Long> sorted = took.subList(100, took.size()).stream().sorted().toList();
        double middle = sorted.get(sorted.size() / 2) / 1.0e6, high = sorted.get(sorted.size() * 99 / 100) / 1.0e6, most = sorted.getLast() / 1.0e6;
        KillClaude.LOGGER.info("[ranch] with {} busy pets a tick of the meadow takes {} ms, one in a hundred {}, the worst {}", busy[0] / took.size(), middle, high, most);
        meadow.close();
        TestKit.leave(a);
        check(helper, middle < 1.5 && high < 8, "a tick of the meadow takes " + middle + " ms, one in a hundred " + high);
        helper.succeed();
    }

    /** Whoever sits down where a pet rides has the seat to themselves. */
    @GameTest(template = "empty", timeoutTicks = 3000, batch = "ranch_life_play_3")
    public static void lifePlayTrainMakesRoom(GameTestHelper helper) {
        ServerLevel level = LifeGameTests.ranch(helper);
        ServerPlayer a = LifeGameTests.player(level, 16), b = LifeGameTests.player(level, 0);
        Meadow meadow = LifeGameTests.meadow(level, 3);
        List<ServerPlayer> here = List.of(a, b);
        until(helper, meadow, here, 10, () -> meadow.ticks() > 3, "", () -> {
            check(helper, meadow.force("train"), "the train doesn't begin");
            until(helper, meadow, here, 700, () -> sit(meadow) == 4, "they never got on", () -> {
                // The first car after the engine has two of them in it.
                RailCarEntity car = Rail.keep(level, 3).stream().filter(one -> one.number() == 1).findFirst().orElseThrow();
                b.teleportTo(level, car.getX(), car.getY(), car.getZ(), Set.of(), 0, 0);
                car.interact(b, InteractionHand.MAIN_HAND);
                check(helper, b.getVehicle() == car, "they could not sit down");
                int later = meadow.ticks() + 14;
                until(helper, meadow, here, 20, () -> {
                    Rail.keep(level, 3);
                    return meadow.ticks() > later;
                }, "", () -> {
                    int seat = Rail.taken(level, 2) ? 2 : 1;
                    Vec3 place = meadow.world(PlaySpots.seat(3, seat, level.getGameTime() + 3).feet());
                    for (HomePet pet : meadow.pets()) check(helper, pet.position().distanceTo(place) > 0.5, "one still sits in their lap");
                    check(helper, sit(meadow) == 4, "it did not find the free seat at the back");
                    b.stopRiding();
                    meadow.close();
                    Rail.keep(level, 0);
                    TestKit.leave(a);
                    TestKit.leave(b);
                    helper.succeed();
                });
            });
        });
    }
}
