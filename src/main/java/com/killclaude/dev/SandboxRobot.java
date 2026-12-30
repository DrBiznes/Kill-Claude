package com.killclaude.dev;

import static com.killclaude.dev.RunSelfTest.act;
import static com.killclaude.dev.RunSelfTest.check;
import static com.killclaude.dev.RunSelfTest.log;
import static com.killclaude.dev.RunSelfTest.me;
import static com.killclaude.dev.RunSelfTest.on;
import static com.killclaude.dev.RunSelfTest.quick;
import static com.killclaude.dev.RunSelfTest.slay;
import static com.killclaude.dev.RunSelfTest.until;
import static com.killclaude.dev.RunSelfTest.waitTicks;

import com.killclaude.KcIds;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.deck.TippingDeck;
import com.killclaude.rooms.content.sandbox.built.toy_boat.BoatTrunks;
import com.killclaude.rooms.content.sandbox.built.hourglass.HourglassSand;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.sand.SandGlass;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.Vec3;

/** A robot goes through each of The Sandbox's two toys from its door to its wool: gradlew runRunSelfTest -Pboss=branch/hourglass. The other is branch/toy_boat. It turns every wheel with its sword and walks on real keys. */
final class SandboxRobot {
    private SandboxRobot() {}

    private static LiveSite start(MinecraftServer server, String branch) {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), "sandbox", RunSelfTest.SEED, StartingSet.BLADE, "branch/" + branch));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        waitTicks(60);
        return RunManager.current().hub();
    }

    /** Aims there and swings until something has happened. */
    private static void hit(LiveSite live, Vec3 local, String what, java.util.function.BooleanSupplier done) {
        PlaygroundSelfTest.aimAt = () -> live.site.world(local);
        waitTicks(8);
        RunSelfTest.holdAttack = true;
        for (int i = 0; i < 80 && !on(done::getAsBoolean); i++) waitTicks(1);
        RunSelfTest.holdAttack = false;
        check(on(done::getAsBoolean), "the sword did not turn " + what);
    }

    private static void put(LiveSite live, double x, double y, double z) {
        act(() -> live.run.teleport(me(), live.site.world(new Vec3(x, y, z)), 0));
        waitTicks(6);
    }

    private static double feet(LiveSite live) {
        return on(() -> me().getY() - live.site.origin.getY());
    }

    /** Walks until it is there, on the keys. */
    private static void walk(LiveSite live, Vec3 local, double near, int limit) {
        Vec3 to = live.site.world(local);
        PlaygroundSelfTest.aimAt = () -> to.add(0, 1.6, 0);
        waitTicks(4);
        PlaygroundSelfTest.holdForward = true;
        try {
            until("a walk to " + local, limit, () -> me().position().multiply(1, 0, 1).distanceTo(to.multiply(1, 0, 1)) < near);
        } finally {
            PlaygroundSelfTest.holdForward = false;
        }
    }

    static void hourglass(MinecraftServer server) {
        LiveSite live = start(server, "hourglass");
        Run run = live.run;
        double cx = -91.5, cz = -55.5;
        quick("glass_0_door");
        SandGlass well = on(() -> SandGlass.of(live, "well")), low = on(() -> SandGlass.of(live, "low")), top = on(() -> SandGlass.of(live, "top"));
        walk(live, new Vec3(cx + 2, 67, cz), 1.5, 200);
        put(live, cx, 67, cz - 7.6);
        quick("glass_1_wheel");
        hit(live, new Vec3(cx, 69.5, cz - 9.9), "the gallery's wheel", well::moving);
        waitTicks(40);
        quick("glass_1_sinks");
        until("the well to run out", 400, () -> !well.moving());
        waitTicks(10);
        check(Math.abs(feet(live) - 50) < 0.1, "it did not go down with the sand but stands at " + feet(live));
        put(live, cx, 50, cz + 7.6);
        quick("glass_1_bay");
        hit(live, new Vec3(cx, 52.5, cz + 10.9), "the wheel at the bottom", well::moving);
        double least = 0;
        while (on(well::moving)) {
            double behind = on(() -> well.height() + 50 - (me().getY() - live.site.origin.getY()));
            least = Math.max(least, behind);
            waitTicks(1);
        }
        waitTicks(10);
        log("  lifted to {}, never more than {} below the sand", feet(live), least);
        check(Math.abs(feet(live) - 75) < 0.1, "the sand did not lift it, it stands at " + feet(live));
        PlaygroundSelfTest.aimAt = null;
        until("the lower fight", 300, () -> live.fighting("hourglass_low"));
        waitTicks(60);
        quick("glass_2_empty");
        until("the lower glass to be full", 500, () -> low.height() == low.top());
        waitTicks(15);
        check(Math.abs(feet(live) - 84) < 0.3, "in the lower glass the sand left it at " + feet(live));
        quick("glass_2_full");
        log("  with it: {}", on(() -> RunSelfTest.enemies(live.level).stream().map(e -> e.getType().toShortString() + " " + (int) (e.getY() - live.site.origin.getY())).toList()));
        until("it to run out by itself", 900, () -> low.height() < 4);
        put(live, cx, 75 + 4.5, cz - 11.5);
        until("the bottom", 400, () -> low.height() == 0);
        hit(live, new Vec3(cx, 77.5, cz - 13.8), "a low wheel in the fight", low::moving);
        act(() -> server.tickRateManager().setTickRate(80));
        slay("the lower glass", run, live, () -> live.isCleared("hourglass_low"));
        act(() -> server.tickRateManager().setTickRate(20));
        HourglassSand sand = on(() -> HourglassSand.of(live));
        until("the figure", 400, sand::waitsForWheel);
        put(live, cx + 2, 84.2, cz - 11.5);
        PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(cx, 86, cz));
        waitTicks(8);
        quick("glass_3_figure");
        hit(live, new Vec3(cx, 86.5, cz - 13.8), "a high wheel", low::moving);
        PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(cx, 78, cz));
        until("the figure to be stuck", 400, sand::open);
        waitTicks(10);
        quick("glass_3_stuck");
        check(on(() -> live.level.getBlockState(live.site.world(new BlockPos(-76, 84, -56))).isAir()), "the way out is still shut");
        put(live, cx + 2, 75, cz - 11.5);
        hit(live, new Vec3(cx, 77.5, cz - 13.8), "a low wheel", low::moving);
        until("the glass to be full again", 400, () -> !low.moving());
        waitTicks(10);
        put(live, cx + 9, 84, cz);
        quick("glass_3_way_out");
        // Out, and all the way up the stair on foot.
        walk(live, new Vec3(cx + 18.8, 84, cz + 0.5), 1, 300);
        quick("glass_4_outside");
        long began = on(() -> live.level.getGameTime());
        for (int deg = 10; deg <= 270; deg += 10) {
            double a = Math.toRadians(deg);
            walk(live, new Vec3(cx + Math.cos(a) * 18.9, feet(live), cz + Math.sin(a) * 18.9), 1.4, 200);
            if (deg == 60 || deg == 140 || deg == 220) quick("glass_4_stair_" + deg);
            if (deg == 140) log("  at the waist it stands at {}", feet(live));
        }
        log("  up the stair in {} s, to {}", (on(() -> live.level.getGameTime()) - began) / 20, feet(live));
        check(Math.abs(feet(live) - 112) < 0.6, "the stair ends at " + feet(live));
        walk(live, new Vec3(cx, 112, cz - 8), 1.5, 300);
        until("the upper fight", 300, () -> live.fighting("hourglass_top"));
        waitTicks(50);
        PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(cx, 112, cz + 4));
        waitTicks(8);
        quick("glass_5_top");
        put(live, cx + 13.5, 112, cz);
        hit(live, new Vec3(cx + 15.5, 114.5, cz), "the boss room's wheel", top::moving);
        // Away from the wall, which comes in lower down.
        put(live, cx + 7, 111.5, cz);
        PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(cx - 3, 106, cz));
        until("the upper glass to run out", 400, () -> !top.moving());
        waitTicks(5);
        quick("glass_5_empty");
        check(Math.abs(feet(live) - 102) < 0.3, "in the upper glass it stands at " + feet(live));
        act(() -> server.tickRateManager().setTickRate(80));
        slay("the upper glass", run, live, () -> live.isCleared("hourglass_top"));
        act(() -> server.tickRateManager().setTickRate(20));
        until("the upper glass to be full", 400, () -> top.height() == top.top());
        waitTicks(10);
        put(live, cx, 112, cz + 11);
        PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(cx - 1, 113.5, cz + 21));
        waitTicks(8);
        quick("glass_6_wool");
        walk(live, new Vec3(cx - 1, 112, cz + 17.6), 1, 200);
        act(() -> RunSelfTest.click(live, live.site.wools.get("hourglass")));
        waitTicks(100);
        check(on(run::building) == null, "still in it with the wool taken");
        put(live, cx + 7.6, 112, cz + 20);
        act(() -> RunSelfTest.click(live, live.site.zips.stream().filter(zip -> zip.from().y > 110).findFirst().orElseThrow().handle()));
        waitTicks(30);
        PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(cx, 95, cz));
        quick("glass_7_down");
        until("the end of the line", 400, () -> !me().isPassenger());
        waitTicks(20);
        log("  down at {}", on(() -> me().position().subtract(live.site.world(Vec3.ZERO))));
        check(feet(live) < 80, "the line didn't take it down");
        PlaygroundSelfTest.aimAt = null;
        log("the Hourglass is done, from its door to its wool");
        act(RunManager::quit);
        waitTicks(30);
    }

    /** Which side of a deck it stands on, in the level's z. */
    private static double side(TippingDeck deck) {
        return on(() -> deck.place(me().position()).z);
    }

    /** Holds on there until something has happened, as somebody does who sneaks on a slope. */
    private static void stand(LiveSite live, double x, double z, java.util.function.BooleanSupplier until, String what) {
        put(live, x, 68.4, z);
        for (int i = 0; i < 300 && !on(until::getAsBoolean); i++) {
            waitTicks(1);
            if (i % 20 == 19 && on(() -> Math.abs(me().getZ() - live.site.world(new Vec3(x, 0, z)).z) > 0.8)) put(live, x, 68.4, z);
        }
        check(on(until::getAsBoolean), "waited in vain for " + what);
    }

    private static void slide(LiveSite live, TippingDeck deck, double x, double z, double feet) {
        put(live, x, feet, z);
        waitTicks(25);
        double before = side(deck);
        waitTicks(20);
        log("  tilt {} with it at z {}, and a second later it has slid to {}", on(deck::tilt), before, side(deck));
        check(side(deck) - before > 0.4 || on(() -> !deck.holds(me().position())), "it doesn't slide");
    }

    static void toyBoat(MinecraftServer server) {
        LiveSite live = start(server, "toy_boat");
        Run run = live.run;
        double cz = -49.5;
        TippingDeck first = on(() -> TippingDeck.of(live, "steerage")), cargo = on(() -> TippingDeck.of(live, "cargo")), trunk = on(() -> TippingDeck.of(live, "trunk")), main = on(() -> TippingDeck.of(live, "main"));
        until("the decks", 300, () -> first.there() && cargo.there() && trunk.there());
        PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(66, 69, cz));
        waitTicks(10);
        quick("boat_0_door");
        BoatTrunks stow = on(() -> BoatTrunks.of(live, "steerage"));
        // One rope: the odd one is tied in the north, with the sword, and then the two others go south.
        stand(live, 60.5, cz - 4.5, () -> stow.places().get("boat_stow_2") < -4.5, "the second trunk to lie north");
        quick("boat_1_north");
        check(!on(stow::solved), "solved before anything was tied");
        PlaygroundSelfTest.holdSneak = true;
        put(live, 60.6, 68.4, cz - 1.5);
        log("  trunks {}, tilt {} with it in the middle", on(stow::places), on(first::tilt));
        hit(live, new Vec3(62.5, 72.1, cz), "the wheel", () -> live.level.getBlockState(live.site.world(new BlockPos(62, 74, -50))).getValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT));
        PlaygroundSelfTest.holdSneak = false;
        PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(66, 69, cz));
        stand(live, 60.5, cz + 4.5, stow::solved, "three trunks on their gold");
        log("  solved: {}", on(stow::places));
        waitTicks(10);
        quick("boat_1_solved");
        put(live, 57, 68, cz + 1);
        walk(live, new Vec3(67.5, 68, cz + 1), 1, 300);
        PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(80, 69, cz));
        put(live, 74, 68.1, cz);
        until("the hold", 300, () -> live.fighting("boat_hold"));
        waitTicks(60);
        for (int i = 0; i < 4; i++) {
            log("  tilt {}, enemies {}, barrels {}", on(cargo::tilt), where(live), on(() -> SableBridge.bodies(live.level).stream().filter(b -> b.mass() < 2).map(b -> spot(live, b.position())).toList()));
            waitTicks(30);
        }
        quick("boat_2_hold");
        put(live, 72, 68.2, cz + 3.5);
        PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(80, 68, cz + 3));
        waitTicks(25);
        quick("boat_2_hold_low");
        act(() -> server.tickRateManager().setTickRate(80));
        slay("the hold", run, live, () -> live.isCleared("boat_hold"));
        act(() -> server.tickRateManager().setTickRate(20));
        put(live, 86.5, 68, cz);
        PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(93, 69, cz));
        waitTicks(10);
        quick("boat_3_trunks");
        BoatTrunks lash = on(() -> BoatTrunks.of(live, "trunk"));
        // The one for the middle is caught as it slides by, from a place off the middle and not at the side.
        stand(live, 90.5, cz + 3, () -> lash.places().get("boat_lash_2") > 3, "the trunks to lie south");
        double[] passes = {99};
        stand(live, 90.5, cz - 3, () -> Math.abs(passes[0] = lash.places().get("boat_lash_2")) < 0.9, "a trunk to pass the middle");
        act(() -> lash.turn(1));
        log("  caught at {}", passes[0]);
        stand(live, 90.5, cz - 4.5, () -> lash.places().get("boat_lash_1") < -4.5, "the first trunk to lie north");
        act(() -> lash.turn(0));
        waitTicks(5);
        quick("boat_3_two_tied");
        stand(live, 90.5, cz + 4.5, lash::solved, "three trunks on their gold, one of them in the middle");
        log("  solved: {}", on(lash::places));
        waitTicks(10);
        quick("boat_3_solved");
        put(live, 97.7, 68, cz);
        walk(live, new Vec3(102.5, 68, cz), 0.8, 200);
        walk(live, new Vec3(102.2, 69, cz - 7), 0.8, 200);
        walk(live, new Vec3(104.5, 69, cz - 7), 0.6, 200);
        walk(live, new Vec3(104.5, 83, cz + 7.5), 0.8, 300);
        log("  up the stair, to {}", feet(live));
        check(Math.abs(feet(live) - 83) < 0.6, "the stair ends at " + feet(live));
        put(live, 109, 83, cz - 3);
        PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(101, 84, cz));
        waitTicks(8);
        quick("boat_4_cabin");
        put(live, 102.6, 83, cz);
        until("the main deck", 200, main::there);
        walk(live, new Vec3(95, 83, cz), 1, 300);
        until("the fight on deck", 300, () -> live.fighting("boat_deck"));
        waitTicks(40);
        log("  tick {} ms with {} bodies", on(() -> server.getAverageTickTimeNanos() / 1e6), on(() -> SableBridge.count(live.level)));
        slide(live, main, 95, cz + 6, 83.2);
        PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(82, 84, cz));
        waitTicks(5);
        quick("boat_5_deck");
        log("  tilt {}, enemies {}", on(main::tilt), where(live));
        act(() -> run.teleport(me(), live.site.world(new Vec3(90, 81, cz + 13)), 0));
        waitTicks(40);
        log("  overboard, and back at {}", on(() -> spot(live, me().position())));
        check(on(() -> main.holds(me().position())), "it isn't put back on deck");
        put(live, 90, 83.2, cz - 8);
        PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(78, 90, cz));
        waitTicks(30);
        quick("boat_5_other_way");
        put(live, 90, 83.2, cz);
        act(() -> server.tickRateManager().setTickRate(80));
        slay("the main deck", run, live, () -> live.isCleared("boat_deck"));
        act(() -> server.tickRateManager().setTickRate(20));
        waitTicks(40);
        put(live, 68, 83.1, cz);
        PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(57, 84.5, cz));
        waitTicks(8);
        quick("boat_6_wool");
        walk(live, new Vec3(62, 83, cz), 1, 200);
        act(() -> RunSelfTest.click(live, live.site.wools.get("toy_boat")));
        waitTicks(100);
        put(live, 52.6, 83, cz + 5);
        act(() -> RunSelfTest.click(live, live.site.zips.stream().filter(zip -> zip.from().x > 50 && zip.from().y > 80).findFirst().orElseThrow().handle()));
        waitTicks(30);
        PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(82, 80, cz));
        quick("boat_7_down");
        until("the end of the line", 400, () -> !me().isPassenger());
        waitTicks(20);
        log("  down at {}", on(() -> spot(live, me().position())));
        check(feet(live) < 80, "the line didn't take it down");
        PlaygroundSelfTest.aimAt = null;
        log("the Toy Boat is done, from its door to its wool");
        act(RunManager::quit);
        waitTicks(30);
    }

    private static String spot(LiveSite live, Vec3 world) {
        Vec3 at = world.subtract(live.site.world(Vec3.ZERO));
        return String.format(java.util.Locale.ROOT, "(%.1f %.1f %.1f)", at.x, at.y, at.z);
    }

    private static List<String> where(LiveSite live) {
        return on(() -> RunSelfTest.enemies(live.level).stream().map(e -> e.getType().toShortString() + spot(live, e.position())).toList());
    }
}
