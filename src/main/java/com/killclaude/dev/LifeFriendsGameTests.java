package com.killclaude.dev;

import static com.killclaude.dev.LifeGameTests.check;
import static com.killclaude.dev.LifeGameTests.land;
import static com.killclaude.dev.LifeGameTests.left;
import static com.killclaude.dev.LifeGameTests.meadow;
import static com.killclaude.dev.LifeGameTests.player;
import static com.killclaude.dev.LifeGameTests.ranch;
import static com.killclaude.dev.LifeGameTests.until;

import com.killclaude.KillClaude;
import com.killclaude.ranch.life.Activity;
import com.killclaude.ranch.life.HomePet;
import com.killclaude.ranch.life.Meadow;
import com.killclaude.ranch.life.Prop;
import com.killclaude.rooms.content.hub.HubRanch;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What the pets do together (docs/RANCH.md §9): each plays to its end, and what it is for really happens. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class LifeFriendsGameTests {
    private LifeFriendsGameTests() {}

    private static Activity on(Meadow meadow, String id) {
        return meadow.going().stream().filter(one -> one.id().equals(id)).findFirst().orElse(null);
    }

    /** Forces it, watches every tick until it is over, and asks at the end what was seen. */
    private static void play(GameTestHelper helper, String id, double aside, BiConsumer<Meadow, Activity> watch, Runnable atEnd) {
        ServerLevel level = ranch(helper);
        ServerPlayer a = player(level, 34);
        // Out of the way, and in no one's eyes as somebody to follow.
        if (aside > 0) a.teleportTo(level, a.getX(), a.getY() + aside, a.getZ(), Set.of(), 0, 0);
        Meadow meadow = meadow(level, 3);
        meadow.quiet = true;
        until(helper, meadow, List.of(a), 10, () -> meadow.ticks() > 3, "", () -> {
            check(helper, meadow.force(id), id + " doesn't begin");
            int began = meadow.ticks();
            until(helper, meadow, List.of(a), 1600, () -> {
                Activity now = on(meadow, id);
                if (now != null) watch.accept(meadow, now);
                return now == null;
            }, id + " never ended", () -> {
                check(helper, meadow.ticks() - began > 100, id + " was over at once, after " + (meadow.ticks() - began));
                atEnd.run();
                meadow.close();
                check(helper, left(level) == 0, left(level) + " left behind");
                TestKit.leave(a);
                helper.succeed();
            });
        });
    }

    private static List<Prop> props(Meadow meadow) {
        return meadow.level.getEntitiesOfClass(Prop.class, AABB.ofSize(land().world(HubRanch.MIDDLE), 100, 80, 100), one -> !one.isRemoved());
    }

    @GameTest(template = "empty", timeoutTicks = 2000, batch = "ranch_friends_1")
    public static void friendsNapSideBySide(GameTestHelper helper) {
        Set<String> who = new HashSet<>();
        int[] together = {0};
        play(helper, "side_by_side", 0, (meadow, one) -> {
            List<HomePet> pair = one.cast();
            pair.forEach(pet -> who.add(pet.who().toString()));
            if (pair.size() == 2 && pair.get(0).loop().equals("doze") && pair.get(1).loop().equals("doze") && pair.get(0).distanceTo(pair.get(1)) < 0.9) together[0]++;
        }, () -> {
            check(helper, together[0] > 150, "they lay together for " + together[0] + " ticks");
            check(helper, who.size() == 2, "not two: " + who);
        });
    }

    /** The same two the next time. */
    @GameTest(template = "empty", timeoutTicks = 400, batch = "ranch_friends_2")
    public static void friendsNapWithTheSameOne(GameTestHelper helper) {
        ServerLevel level = ranch(helper);
        ServerPlayer a = player(level, 12);
        Meadow meadow = meadow(level, 0);
        until(helper, meadow, List.of(a), 10, () -> meadow.ticks() > 3, "", () -> {
            Set<String> first = new HashSet<>(), second = new HashSet<>();
            for (Set<String> seen : List.of(first, second)) {
                check(helper, meadow.force("side_by_side"), "they don't begin");
                on(meadow, "side_by_side").cast().forEach(pet -> seen.add(pet.who().key()));
                meadow.stopAll();
            }
            check(helper, first.equals(second), first + " and then " + second);
            meadow.close();
            TestKit.leave(a);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 2000, batch = "ranch_friends_3")
    public static void friendsCopyAPet(GameTestHelper helper) {
        int[] sneaks = {0}, frozen = {0}, followers = {0};
        play(helper, "copycat", 30, (meadow, one) -> {
            List<HomePet> cast = one.cast();
            followers[0] = Math.max(followers[0], (int) cast.stream().skip(1).filter(HomePet::propped).count());
            long low = cast.stream().skip(1).filter(pet -> pet.loop().equals("sneak")).count();
            sneaks[0] = (int) Math.max(sneaks[0], low);
            if (followers[0] == 3 && cast.stream().skip(1).allMatch(pet -> pet.propped() && pet.loop().isEmpty())) frozen[0]++;
        }, () -> check(helper, followers[0] == 3 && sneaks[0] >= 2 && frozen[0] > 20, followers[0] + " followed, " + sneaks[0] + " sneaked, frozen for " + frozen[0]));
    }

    /** With a person: it walks where they walked, and stops when they turn round. */
    @GameTest(template = "empty", timeoutTicks = 2000, batch = "ranch_friends_4")
    public static void friendsCopyAPerson(GameTestHelper helper) {
        ServerLevel level = ranch(helper);
        ServerPlayer a = player(level, 34);
        Meadow meadow = meadow(level, 0);
        Vec3 from = land().world(HubRanch.MIDDLE.add(-9, 0, -1));
        a.teleportTo(level, from.x, from.y, from.z, Set.of(), -90, 0);
        until(helper, meadow, List.of(a), 10, () -> meadow.ticks() > 3, "", () -> {
            a.setOnGround(true);
            // They have run up to greet whoever came; that is over first.
            meadow.stopAll();
            check(helper, meadow.force("copycat"), "nobody follows");
            int[] t = {0}, sneaks = {0}, whistled = {0};
            until(helper, meadow, List.of(a), 900, () -> {
                Activity now = on(meadow, "copycat");
                if (now == null) return true;
                t[0]++;
                boolean turned = t[0] > 280;
                double x = from.x + Math.min(t[0], 260) * 0.05;
                a.setShiftKeyDown(t[0] > 160 && !turned);
                a.moveTo(x, from.y, from.z, turned ? 90 : -90, 0);
                a.setYHeadRot(turned ? 90 : -90);
                a.setOnGround(true);
                HomePet first = now.cast().getFirst();
                if (first.propped() && first.loop().equals("sneak")) sneaks[0]++;
                if (turned && first.propped() && first.loop().isEmpty()) whistled[0]++;
                if (t[0] == 270) check(helper, first.distanceTo(a) < 5, "it is " + first.distanceTo(a) + " behind");
                return t[0] > 400;
            }, "it went on", () -> {
                check(helper, sneaks[0] > 30 && whistled[0] > 40, "sneaked " + sneaks[0] + ", stood " + whistled[0]);
                meadow.close();
                TestKit.leave(a);
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 2000, batch = "ranch_friends_5")
    public static void friendsParade(GameTestHelper helper) {
        int[] most = {0}, bowing = {0};
        double[] east = {-1e9, 1e9};
        play(helper, "parade", 0, (meadow, one) -> {
            List<HomePet> marching = one.cast().stream().filter(pet -> pet.loop().equals("march")).toList();
            most[0] = Math.max(most[0], marching.size());
            if (!marching.isEmpty()) {
                double x = meadow.local(one.cast().getFirst().position()).x - HubRanch.MIDDLE.x;
                east[0] = Math.max(east[0], x);
                if (east[0] > 7) east[1] = Math.min(east[1], x);
            }
            List<HomePet> line = one.cast().stream().filter(pet -> pet.propped() && pet.loop().isEmpty()
                    && Math.abs(meadow.local(pet.position()).z - HubRanch.MIDDLE.z + 1.2) < 0.2).toList();
            bowing[0] = Math.max(bowing[0], line.size());
        }, () -> {
            check(helper, most[0] >= 10, most[0] + " marched");
            check(helper, east[0] > 8 && east[1] < 0, "the drum got to " + east[0] + " and back to " + east[1]);
            check(helper, bowing[0] >= 10, bowing[0] + " stood in the line");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 2000, batch = "ranch_friends_6")
    public static void friendsSingAlong(GameTestHelper helper) {
        int[] most = {0}, alone = {0};
        play(helper, "singalong", 0, (meadow, one) -> {
            int singing = (int) one.cast().stream().filter(pet -> pet.loop().equals("sing")).count();
            if (singing == 1 && most[0] > 5) alone[0]++;
            most[0] = Math.max(most[0], singing);
        }, () -> check(helper, most[0] >= 7 && alone[0] >= 3, most[0] + " sang, one alone for " + alone[0]));
    }

    @GameTest(template = "empty", timeoutTicks = 2000, batch = "ranch_friends_7")
    public static void friendsAllDance(GameTestHelper helper) {
        int[] first = {0}, most = {0}, still = {0};
        play(helper, "everybody_dances", 0, (meadow, one) -> {
            int dancing = (int) one.cast().stream().filter(pet -> pet.loop().startsWith("dance") || pet.loop().equals("cheer")).count();
            if (most[0] == 0) first[0] = dancing;
            most[0] = Math.max(most[0], dancing);
            if (most[0] > 8 && one.cast().stream().allMatch(pet -> pet.propped() && pet.loop().isEmpty())) still[0]++;
        }, () -> check(helper, first[0] <= 1 && most[0] >= 9 && still[0] >= 30, "began with " + first[0] + ", at most " + most[0] + ", still for " + still[0]));
    }

    @GameTest(template = "empty", timeoutTicks = 2000, batch = "ranch_friends_8")
    public static void friendsGoThroughTheRoof(GameTestHelper helper) {
        int[] holed = {0}, patched = {0}, mended = {0};
        double[] high = {0};
        Seen block = new Seen();
        play(helper, "through_the_roof", 0, (meadow, one) -> {
            double floor = meadow.world(HubRanch.MIDDLE).y;
            for (HomePet pet : one.cast()) high[0] = Math.max(high[0], pet.getY() - floor);
            List<Prop> props = props(meadow);
            long black = props.stream().filter(prop -> prop.block().is(Blocks.BLACK_CONCRETE) && prop.getY() > floor + 9).count();
            long wood = props.stream().filter(prop -> prop.model().equals("ranch_roof_patch") && prop.getY() > floor + 9).count();
            if (black > 0) holed[0]++;
            if (wood > 0) patched[0]++;
            if (holed[0] > 0 && black == 0 && wood == 1) mended[0]++;
            // The roof itself is what it was.
            var at = net.minecraft.core.BlockPos.containing(meadow.world(HubRanch.MIDDLE.add(22, 11.9, 6)));
            if (block.state == null) block.state = meadow.level.getBlockState(at);
            check(helper, meadow.level.getBlockState(at) == block.state && !block.state.isAir(), "the roof was changed: " + block.state);
        }, () -> {
            check(helper, holed[0] > 100 && patched[0] > 50 && mended[0] > 20, "a hole for " + holed[0] + ", a patch for " + patched[0] + ", mended for " + mended[0]);
            check(helper, high[0] > 10, "nobody was on the roof: " + high[0]);
        });
    }

    private static final class Seen {
        net.minecraft.world.level.block.state.BlockState state;
    }
}
