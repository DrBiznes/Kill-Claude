package com.killclaude.dev;

import static com.killclaude.dev.LifeGameTests.check;

import com.killclaude.KillClaude;
import com.killclaude.ranch.life.Activity;
import com.killclaude.ranch.life.HomePet;
import com.killclaude.ranch.life.Meadow;
import com.killclaude.ranch.life.Prop;
import com.killclaude.ranch.life.Toy;
import com.killclaude.rooms.content.hub.HubRanch;
import java.util.List;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The race and the hayloft's chute, with a person in them (docs/RANCH.md §9). */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class LifeRidesGameTests {
    private LifeRidesGameTests() {}

    private static Activity act(GameTestHelper helper, Meadow meadow, String id) {
        check(helper, meadow.force(id), id + " doesn't begin");
        return meadow.going().stream().filter(one -> one.id().equals(id)).findFirst().orElseThrow();
    }

    private static void finish(GameTestHelper helper, Activity act, Meadow meadow, ServerPlayer player) {
        for (HomePet pet : act.cast()) check(helper, !pet.propped() && !pet.leaping(), pet.kind() + " is left in the air");
        meadow.close();
        TestKit.leave(player);
        helper.succeed();
    }

    /** A person in the blue lane runs faster than they do, and is there before any of them. */
    @GameTest(template = "empty", timeoutTicks = 1700, batch = "life_rides_1")
    public static void lifeRace(GameTestHelper helper) {
        var level = LifeGameTests.ranch(helper);
        ServerPlayer a = LifeGameTests.player(level, 6);
        Meadow meadow = LifeGameTests.meadow(level, 3);
        LifeGameTests.until(helper, meadow, List.of(a), 10, () -> meadow.ticks() > 3, "", () -> {
            Activity act = act(helper, meadow, "race");
            Vec3 lane = meadow.world(HubRanch.MIDDLE.add(-10.8, 0, 2.4));
            double middle = meadow.world(HubRanch.MIDDLE).x;
            a.teleportTo(level, lane.x, lane.y, lane.z, Set.of(), -90, 0);
            double[] x = {lane.x}, first = {0};
            boolean[] off = {false}, back = {false}, home = {false};
            LifeGameTests.until(helper, meadow, List.of(a), 1000, () -> {
                // Off as soon as the first of them is.
                for (HomePet pet : act.cast()) off[0] |= pet.propped() && pet.getX() > middle - 9.5 && pet.getX() < middle - 7 && Math.abs(pet.getZ() - meadow.world(HubRanch.MIDDLE).z) < 2.8;
                if (off[0] && !home[0]) {
                    x[0] += back[0] ? -0.28 : 0.28;
                    back[0] |= x[0] > middle + 9.6;
                    a.teleportTo(x[0], lane.y, lane.z);
                    if (back[0] && x[0] < middle - 10.2) {
                        home[0] = true;
                        for (HomePet pet : act.cast()) first[0] = Math.max(first[0], back[0] ? middle - pet.getX() : 0);
                    }
                }
                return act.over();
            }, "the race never ended", () -> {
                check(helper, home[0], "the person never ran it");
                check(helper, first[0] < 9.9, "one of them was back first, " + first[0]);
                finish(helper, act, meadow, a);
            });
        });
    }

    /** They go up and down, and a person clicks the sack and arrives in the hay. */
    @GameTest(template = "empty", timeoutTicks = 1700, batch = "life_rides_2")
    public static void lifeHaySlide(GameTestHelper helper) {
        var level = LifeGameTests.ranch(helper);
        ServerPlayer a = LifeGameTests.player(level, 6);
        Meadow meadow = LifeGameTests.meadow(level, 3);
        LifeGameTests.until(helper, meadow, List.of(a), 10, () -> meadow.ticks() > 3, "", () -> {
            Activity act = act(helper, meadow, "hay_slide");
            Vec3 top = meadow.world(HubRanch.MIDDLE.add(26.6, 7.55, 0));
            double floor = meadow.world(HubRanch.MIDDLE).y;
            double[] high = {0}, low = {99};
            int[] rode = {0};
            LifeGameTests.until(helper, meadow, List.of(a), 1100, () -> {
                for (HomePet pet : act.cast()) high[0] = Math.max(high[0], pet.getY() - floor);
                if (a.getVehicle() instanceof Toy toy && toy.kind() == Toy.Kind.RIDE) {
                    rode[0]++;
                    low[0] = Math.min(low[0], toy.getY() - floor);
                } else if (rode[0] == 0) {
                    for (Prop prop : level.getEntitiesOfClass(Prop.class, AABB.ofSize(top, 2, 2, 2))) if (prop.isPickable()) prop.interact(a, InteractionHand.MAIN_HAND);
                }
                return act.over();
            }, "the chute never went away", () -> {
                check(helper, high[0] > 6.5, "they got " + high[0] + " high");
                check(helper, rode[0] > 15 && low[0] < 2, "the person rode " + rode[0] + " ticks down to " + low[0]);
                check(helper, !a.isPassenger() && a.getY() - floor < 1, "the person is at " + meadow.local(a.position()));
                check(helper, level.getEntitiesOfClass(Toy.class, AABB.ofSize(top, 30, 20, 8)).stream().noneMatch(toy -> toy.kind() == Toy.Kind.RIDE), "a seat is left");
                finish(helper, act, meadow, a);
            });
        });
    }
}
