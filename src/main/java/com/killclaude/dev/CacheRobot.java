package com.killclaude.dev;

import static com.killclaude.dev.RunSelfTest.act;
import static com.killclaude.dev.RunSelfTest.check;
import static com.killclaude.dev.RunSelfTest.log;
import static com.killclaude.dev.RunSelfTest.me;
import static com.killclaude.dev.RunSelfTest.on;
import static com.killclaude.dev.RunSelfTest.picture;
import static com.killclaude.dev.RunSelfTest.shot;
import static com.killclaude.dev.RunSelfTest.until;
import static com.killclaude.dev.RunSelfTest.waitTicks;

import com.killclaude.combat.Move;
import com.killclaude.combat.weapon.MoveServer;
import com.killclaude.items.ItemModule;
import com.killclaude.items.Passive;
import com.killclaude.physics.KinematicMover;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** What stands in The Cache does its work in a run: {@code runRunSelfTest -Pplaces -Pmap=cache}. Pictures in build/room-review/runs/. */
final class CacheRobot {
    private CacheRobot() {}

    private static Run run;
    private static LiveSite hub;

    static void places() {
        start();
        try {
            tide();
            bell();
            for (Site.Lid lid : hub.site.lids) slam(lid);
        } finally {
            PlaygroundSelfTest.aimAt = null;
            leave();
        }
        // The next run starts at low water, with whole lids.
        start();
        check(water(41) == 0, "the last run's tide is still in the lagoon");
        for (Site.Lid lid : hub.site.lids) check(on(() -> !block(lid.cells().getFirst()).isAir()), "the lid " + lid.id() + " is still open in the next run");
        leave();
        act(() -> {
            com.killclaude.rooms.level.SiteStamper again = new com.killclaude.rooms.level.SiteStamper(hub.level, hub.site);
            List<String> wrong = again.differences().entrySet().stream().map(e -> e.getKey().toShortString() + " " + e.getValue()).sorted().toList();
            if (!wrong.isEmpty()) log("  not as built: {}", wrong);
            again.work(Long.MAX_VALUE);
            check(again.changed() == 0, again.changed() + " blocks were not put back, such as " + again.firstChange());
        });
        log("the places are done");
    }

    private static void start() {
        net.minecraft.network.chat.Component refused = on(() -> RunManager.startTrial(me().server, List.of(me()), "cache", StartingSet.BLADE, Run.Trial.LOOT));
        if (refused != null) throw new IllegalStateException("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == com.killclaude.KcIds.RUN);
        run = RunManager.current();
        hub = run.hub();
        RunSelfTest.immortal = true;
    }

    private static void leave() {
        act(RunManager::quit);
        until("the way home", 400, () -> RunManager.current() == null);
        waitTicks(20);
    }

    private static net.minecraft.world.level.block.state.BlockState block(BlockPos local) {
        return hub.level.getBlockState(hub.site.world(local));
    }

    /** Water in one layer of the lagoon and round it. */
    private static int water(int y) {
        return on(() -> {
            int n = 0;
            for (int x = -72; x <= 72; x++) for (int z = -72; z <= 72; z++) if (block(new BlockPos(x, y, z)).is(Blocks.WATER)) n++;
            return n;
        });
    }

    private static void go(double x, double y, double z) {
        act(() -> {
            Vec3 at = hub.site.world(new Vec3(x + 0.5, y, z + 0.5));
            run.teleport(me(), at, 0);
            hub.forgetGround(me(), at);
        });
    }

    private static void look(double x, double y, double z) {
        PlaygroundSelfTest.aimAt = () -> hub.site.world(new Vec3(x, y, z));
    }

    private static void press(String id) {
        Site.Interact what = hub.site.interacts.stream().filter(i -> i.id().equals(id)).findFirst().orElseThrow();
        act(() -> what.action().accept(hub, me()));
    }

    private static double feet() {
        return on(() -> me().getY() - hub.site.origin.getY());
    }

    private static void tide() {
        int[] low = {water(40), water(41), water(42), water(43)};
        log("low water, blocks a layer: {}", java.util.Arrays.toString(low));
        go(51, 42, 0);
        look(20, 46, 0);
        shot("cache_low");
        double before = feet();
        press("tide_wheel");
        waitTicks(140);
        log("on the raft: feet {} to {}; layers {} {} {} {}", before, feet(), water(40), water(41), water(42), water(43));
        check(feet() > before + 2.5, "the raft did not carry its rider up");
        check(water(43) > 1000, "the lagoon is not full");
        check(water(44) == 0, "the tide is over the sand");
        shot("cache_high");
        press("tide_wheel");
        waitTicks(140);
        int[] again = {water(40), water(41), water(42), water(43)};
        check(java.util.Arrays.equals(low, again), "the tide left water behind: " + java.util.Arrays.toString(again));
        if (again[0] > low[0]) log("  left: {}", on(() -> BlockPos.betweenClosedStream(-72, 40, -72, 72, 40, 72).filter(p -> block(p).is(Blocks.WATER)).map(BlockPos::toShortString).toList()));
        check(Math.abs(feet() - before) < 0.6, "the raft did not carry its rider down: " + feet());
        go(13, 40, -44);
        look(13.5, 45, -34);
        shot("cache_den");
    }

    /** Blocks above where it was built. On the server thread. */
    private static double ride() {
        java.util.UUID id = hub.bodyId("diving_bell");
        return SableBridge.position(hub.level, id).y - KinematicMover.home(hub.level, id).y;
    }

    private static void bell() {
        int[] stops = {-74, -18, 0, 34};
        press("call_bell_2");
        until("the elevator at the sand", 1400, () -> Math.abs(ride()) < 0.1);
        go(44, 46, -72);
        look(56, 49, -88);
        shot("cache_bell");
        for (int next : new int[] {3, 0, 1}) {
            int from = next == 3 ? 2 : next == 0 ? 3 : 0;
            press("call_bell_" + from);
            until("the elevator at stop " + from, 1400, () -> Math.abs(ride() - stops[from]) < 0.1);
            go(56, 44 + stops[from] + 1.2, -88);
            waitTicks(10);
            press("call_bell_" + next);
            look(56, 44 + stops[next] + 2, -40);
            if (next == 0) down();
            until("the ride to stop " + next, 1400, () -> Math.abs(ride() - stops[next]) < 0.1);
            waitTicks(5);
            check(Math.abs(feet() - (44 + stops[next] + 1)) < 1, "the elevator lost its rider on the way to " + next + ": feet " + feet());
            check(on(() -> SableBridge.bodyUnder(me()) != null), "nobody stands in the elevator at stop " + next);
            picture("cache_bell_stop" + next);
        }
        deep();
        press("call_bell_1");
        go(62, 27, -99);
        look(55, 34, -86);
        shot("cache_bell_well");
        whale();
        go(-126, 45, -10);
        look(-126, 58, -17);
        shot("cache_shaft");
        go(-30, 59, 100);
        look(0, 62, 0);
        shot("cache_chest");
        go(0, 59, 128);
        look(0, 62, 0);
        shot("cache_gate");
        go(-46, 46, -90);
        look(-34, 52, -118);
        shot("cache_drill");
    }

    /** Past the reef, into the squid's arms, and out of them. */
    private static void down() {
        look(75, 2, -100);
        until("the reef", 1000, () -> ride() < -38);
        picture("cache_deep_reef");
        look(56.5, -5.5, -74.5);
        until("the squid", 400, () -> ride() < -50.9);
        waitTicks(8);
        double held = ride();
        picture("cache_squid");
        log("  held at {}, rider {} over the deck", held, feet() - 45 - ride());
        check(held > -51.6, "the squid does not hold the elevator");
        for (int i = 0; i < 12; i++) {
            waitTicks(10);
            log("  the fall: elevator {}, rider {} over the deck", ride(), feet() - 45 - ride());
        }
    }

    private static void deep() {
        go(58, -29, -99);
        look(36, -22, -87);
        shot("cache_deep_temple");
        look(56, -4, -74);
        shot("cache_deep_up");
        go(66, -29, -80);
        look(80, -20, -100);
        shot("cache_deep_city");
        // Whoever falls all the way lands in the basin.
        press("call_bell_3");
        until("the elevator out of the way", 1400, () -> ride() > 0);
        float before = on(() -> me().getHealth());
        go(56, 30, -88);
        until("the fall into the deep", 400, () -> me().getY() < hub.site.origin.getY() - 28.5);
        waitTicks(20);
        check(feet() < -28 && feet() > -36, "a fall into the deep ends at " + feet());
        check(on(() -> me().getHealth()) >= before - 0.5, "a fall into the deep hurts");
        shot("cache_deep_basin");
    }

    private static void whale() {
        go(-56, 45, 20);
        look(-84, 51, 10);
        shot("cache_whale");
        go(-84, 47, 10);
        look(-100, 50, 9);
        shot("cache_whale_salon");
        press("organ");
        go(-94, 47, 11);
        look(-100, 50, 8);
        waitTicks(60);
        shot("cache_whale_organ");
        go(-101, 49, 12);
        look(-108, 50, 10);
        shot("cache_whale_engine");
        go(-94, 45, 32);
        look(-94, 52, 10);
        shot("cache_whale_side");
    }

    /** A real Slam by the real client. */
    private static void slam(Site.Lid lid) {
        BlockPos middle = lid.cells().get(lid.cells().size() / 2);
        act(() -> {
            if (!MoveServer.has(me(), Move.SLAM)) me().getInventory().placeItemBackInInventory(new ItemStack(ItemModule.item(Passive.of(Move.SLAM))));
        });
        go(middle.getX(), middle.getY() + 1, middle.getZ() + 2);
        look(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5);
        shot("cache_" + lid.id() + "_shut");
        PlaygroundSelfTest.aimAt = null;
        PlaygroundSelfTest.jumping = "slam";
        go(middle.getX(), middle.getY() + 7, middle.getZ());
        try {
            until("a Slam on the lid " + lid.id(), 200, () -> lid.cells().stream().allMatch(cell -> block(cell).isAir()));
        } finally {
            PlaygroundSelfTest.jumping = null;
        }
        // It hops after a Slam, and may have come down beside the hole.
        go(middle.getX(), middle.getY() + 1, middle.getZ());
        until("the fall into the cellar", 80, () -> me().onGround() && me().getY() < hub.site.world(middle).getY() - 3);
        look(middle.getX() + 0.5, middle.getY() - 8, middle.getZ() + 3);
        shot("cache_" + lid.id());
    }
}
