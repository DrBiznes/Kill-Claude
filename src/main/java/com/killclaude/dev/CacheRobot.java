package com.killclaude.dev;

import static com.killclaude.dev.RunSelfTest.act;
import static com.killclaude.dev.RunSelfTest.check;
import static com.killclaude.dev.RunSelfTest.log;
import static com.killclaude.dev.RunSelfTest.me;
import static com.killclaude.dev.RunSelfTest.on;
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
        int[] stops = {-18, 0, 34};
        for (int to : new int[] {1, 2, 0}) {
            press("call_bell_" + to);
            until("the bell at stop " + to, 700, () -> Math.abs(ride() - stops[to]) < 0.1);
            log("  the bell is at stop {}", to);
            if (to == 0) break;
            go(56, 44 + stops[to] + 1.2, -88);
            waitTicks(10);
            int next = to == 1 ? 2 : 0;
            press("call_bell_" + next);
            look(56, 44 + stops[next] + 2, -40);
            until("the ride to stop " + next, 700, () -> Math.abs(ride() - stops[next]) < 0.1);
            waitTicks(5);
            check(Math.abs(feet() - (44 + stops[next] + 1)) < 1, "the bell lost its rider on the way to " + next + ": feet " + feet());
            check(on(() -> SableBridge.bodyUnder(me()) != null), "nobody stands in the bell at stop " + next);
        }
        press("call_bell_0");
        look(56, 28, -100);
        shot("cache_bell_grotto");
        press("call_bell_1");
        go(62, 27, -99);
        look(55, 34, -86);
        shot("cache_bell_well");
        go(-126, 45, -10);
        look(-126, 58, -17);
        shot("cache_shaft");
        go(-30, 59, 100);
        look(0, 62, 0);
        shot("cache_chest");
        go(40, 46, -74);
        look(56, 48, -88);
        shot("cache_bell");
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
