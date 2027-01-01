package com.killclaude.dev;

import static com.killclaude.dev.RunSelfTest.act;
import static com.killclaude.dev.RunSelfTest.check;
import static com.killclaude.dev.RunSelfTest.log;
import static com.killclaude.dev.RunSelfTest.me;
import static com.killclaude.dev.RunSelfTest.on;
import static com.killclaude.dev.RunSelfTest.quick;
import static com.killclaude.dev.RunSelfTest.until;
import static com.killclaude.dev.RunSelfTest.waitTicks;

import com.killclaude.KcIds;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.slide.FreeSled;
import com.killclaude.physics.slide.SledRun;
import com.killclaude.rooms.content.cold_storage.built.lighthouse.Lighthouse;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.Vec3;

/** A robot plays The Lighthouse from the boathouse to the wool: gradlew runRunSelfTest -Pboss=branch/lighthouse. Whole runs can do it too, without the pictures. */
final class LighthouseRobot {
    private LighthouseRobot() {}

    static void branch(MinecraftServer server) {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), "cold_storage", RunSelfTest.SEED, StartingSet.BLADE, "branch/lighthouse"));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        waitTicks(60);
        play(RunManager.current(), RunManager.current().hub(), true);
        act(RunManager::quit);
        waitTicks(20);
        PlaygroundSelfTest.aimAt = null;
    }

    static void play(Run run, LiveSite live, boolean pictures) {
        Lighthouse.Works works = on(() -> Lighthouse.Works.of(live));
        put(live, new Vec3(70.5, 63, -10.5));
        look(live, new Vec3(78, 64, -17), pictures, "0_boathouse");
        put(live, new Vec3(86.5, 63, -24));
        look(live, new Vec3(92, 66, -16), pictures, "1_cooperage");
        RunSelfTest.fights(run, live, fight -> fight.id().equals("lh_hall"));

        // From beside the lever the barrels are seen coming down the lower ramp, through its rail.
        put(live, new Vec3(87.5, 63, -16.5));
        look(live, new Vec3(92, 65, -22), pictures, "2_lever");
        long began = on(() -> live.level.getGameTime());
        int seen = 0, pulls = 0;
        for (int i = 0; i < 2400 && on(works::caught) < Lighthouse.Works.NEEDED; i++) {
            waitTicks(2);
            List<Vec3> kegs = on(works::kegs);
            int caught = on(works::caught);
            if (i % 40 == 0) log("  barrels at {}, {} caught", kegs, caught);
            if (caught > seen) {
                seen = caught;
                log("  barrel {} caught after {} ticks", caught, on(() -> live.level.getGameTime()) - began);
                if (pictures) quick("lighthouse_3_caught_" + caught);
            }
            if (kegs.stream().anyMatch(at -> at.y < 69 && at.z > -22 && at.z < -17)) {
                pulls++;
                act(() -> RunSelfTest.click(live, Lighthouse.LEVER));
                waitTicks(30);
            }
        }
        check(on(works::caught) == Lighthouse.Works.NEEDED, "the counterweight has " + on(works::caught) + " barrels after " + pulls + " pulls");
        log("  the hoist is free after {} ticks", on(() -> live.level.getGameTime()) - began);

        until("the hoist at the bottom", 1200, () -> {
            Vec3 at = SableBridge.position(live.level, live.bodyId("lh_cage"));
            return at != null && at.y - live.site.origin.getY() < 81.2;
        });
        // It waits: nothing moves until the lever is pulled.
        waitTicks(100);
        check(on(() -> SableBridge.position(live.level, live.bodyId("lh_cage")).y - live.site.origin.getY()) < 81.2, "the hoist left without its lever");
        put(live, new Vec3(112.5, 81.1, -33.5));
        look(live, new Vec3(112, 90, -30), pictures, "4_hoist");
        act(() -> RunSelfTest.click(live, Lighthouse.HOIST_LEVER));
        until("the top", 800, () -> me().getY() - live.site.origin.getY() > 158.9);
        put(live, new Vec3(106.5, 159, -42));
        until("the hoist back at the bottom by itself", 600, () -> {
            Vec3 at = SableBridge.position(live.level, live.bodyId("lh_cage"));
            return at != null && at.y - live.site.origin.getY() < 81.2;
        });
        look(live, new Vec3(114, 170, -46), pictures, "5_summit");
        RunSelfTest.fights(run, live, fight -> fight.id().equals("lh_lamp"));
        until("the sleds", 100, () -> works.sleds() != null && !works.sleds().sleds().isEmpty());
        ride(live, on(works::sleds), pictures ? "lighthouse_6_ride_" : null);
        until("the cage to open", 100, () -> live.facts().has("progress", "lh_down"));
        act(() -> me().stopRiding());
        put(live, new Vec3(70.5, 63, -16.5));
        look(live, new Vec3(78, 64, -17), pictures, "8_wool");
        log("  the lighthouse: down and at the wool");
    }

    /** Down on the first sled. @param pictures what they are called, or null for none */
    static void ride(LiveSite live, SledRun run, @org.jetbrains.annotations.Nullable String pictures) {
        waitTicks(20);
        FreeSled sled = on(() -> run.sleds().getFirst());
        act(() -> live.run.teleport(me(), sled.position(live.level).add(0, 1.1, 0), 90));
        until("a seat on the sled", 60, () -> sled.riders().contains(me()));
        // Nothing hurts a rider.
        float health = on(() -> me().getHealth());
        act(() -> me().hurt(me().damageSources().magic(), 4));
        check(on(() -> me().getHealth()) == health, "a rider was hurt");
        // A rider's look is told from the sled, so this is straight ahead, and a little down.
        PlaygroundSelfTest.aimAt = () -> me().getEyePosition().add(0, -1.8, 10);
        long began = on(() -> live.level.getGameTime());
        double fastest = 0;
        for (int i = 0; i < 700; i++) {
            waitTicks(2);
            boolean there = on(() -> {
                if (!sled.riders().contains(me())) throw new RunSelfTest.Failed("fell off the sled at " + run.along(sled));
                sled.robot(SlideRobot.hands(run.chute, run.along(sled), sled.position(live.level), sled.nose(live.level), SableBridge.velocity(live.level, sled.id)));
                return run.along(sled) > run.chute.length() - 10;
            });
            double speed = on(() -> SableBridge.velocity(live.level, sled.id).length());
            fastest = Math.max(fastest, speed);
            if (i % 20 == 0) log("  sled at {} of {}, {} runners down, {} blocks a second", on(() -> run.along(sled)), run.chute.length(), on(sled::runnersDown), speed);
            if (pictures != null && i % 30 == 12) quick(pictures + i / 30);
            if (there) {
                log("  down in {} ticks, fastest {}", on(() -> live.level.getGameTime()) - began, fastest);
                act(() -> sled.robot(null));
                return;
            }
        }
        throw new RunSelfTest.Failed("the sled is not down, at " + on(() -> run.along(sled)));
    }

    static void put(LiveSite live, Vec3 local) {
        act(() -> live.run.teleport(me(), live.site.world(local), 0));
        waitTicks(6);
    }

    private static void look(LiveSite live, Vec3 at, boolean pictures, String name) {
        PlaygroundSelfTest.aimAt = () -> live.site.world(at);
        if (!pictures) return;
        waitTicks(25);
        quick("lighthouse_" + name);
    }
}
