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
import com.killclaude.rooms.content.cold_storage.hidden.snow_globe.MusicBox;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.Vec3;

/**
 * A robot plays The Snow Globe up to its boss: gradlew runRunSelfTest -Pboss=branch/snow_globe. It solves the music box alone and on
 * real keys, so that its times are times a person can keep. Whole runs do it too, without the pictures.
 */
final class GlobeRobot {
    private GlobeRobot() {}

    private static final int CX = 0, CZ = 0, FOOT = 1, FLOOR = 10;

    static void branch(MinecraftServer server) {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), "cold_storage", RunSelfTest.SEED, StartingSet.BLADE, "branch/snow_globe"));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        waitTicks(60);
        Run run = RunManager.current();
        LiveSite live = on(() -> run.sites().stream().filter(s -> s.site.id.equals("snow_globe")).findFirst().orElseThrow());
        put(live, new Vec3(-42, 1, 6));
        // The whole shop has to be there for a picture of it.
        waitTicks(100);
        look(live, new Vec3(0, 20, 0), true, "0_shop");
        put(live, new Vec3(-30, 21, -40));
        look(live, new Vec3(10, 22, 10), true, "0_shelf");
        puzzles(run, live, true);
        put(live, new Vec3(CX + 0.5, FLOOR + 4, CZ - 8.5));
        until("the Skater", 200, () -> live.fighting("globe_boss"));
        look(live, new Vec3(CX + 0.5, FLOOR, CZ + 5), true, "9_boss");
        put(live, new Vec3(0.5, FLOOR, -40));
        look(live, new Vec3(0, FLOOR + 2, -60), true, "9_wool");
        act(RunManager::quit);
        waitTicks(20);
        PlaygroundSelfTest.aimAt = null;
    }

    static void puzzles(Run run, LiveSite live, boolean pictures) {
        // A client can't walk any faster than this, and here it runs against the clock.
        MinecraftServer server = live.level.getServer();
        float fast = on(() -> server.tickRateManager().tickrate());
        act(() -> server.tickRateManager().setTickRate(20));
        musicBox(live, pictures);
        act(() -> server.tickRateManager().setTickRate(fast));
        put(live, new Vec3(CX + 1.5, FLOOR, CZ + 16));
        look(live, new Vec3(CX, FLOOR + 4, CZ - 14), pictures, "3_garden");
        RunSelfTest.fights(run, live, fight -> fight.id().equals("globe_garden"));
        put(live, new Vec3(CX + 1.5, FLOOR, CZ - 12.5));
        look(live, new Vec3(CX + 4, FLOOR + 2, CZ - 13), pictures, "4_house");
        check(!on(() -> live.facts().has("snow_globe", "shelf")), "the shelf is down before anybody shook");
        BlockPos key = new BlockPos(CX, FLOOR + 1, CZ - 6);
        put(live, new Vec3(CX + 0.5, FLOOR, CZ - 3.5));
        until("the key to turn", 500, () -> {
            RunSelfTest.click(live, key);
            return live.fighting("globe_whiteout");
        });
        waitTicks(60);
        put(live, new Vec3(CX + 1.5, FLOOR, CZ + 16));
        look(live, new Vec3(CX, FLOOR + 4, CZ - 14), pictures, "5_whiteout");
        check(!on(() -> live.facts().has("snow_globe", "shelf")), "the shelf is down before the waves are won");
        slay("the whiteout", run, live, () -> live.isCleared("globe_whiteout"));
        check(on(() -> live.facts().has("snow_globe", "shelf")), "the waves are won and the shelf is up");
        // Up the shelf by foot, a hop for each step.
        put(live, new Vec3(CX + 4, FLOOR, CZ - 10.6));
        look(live, new Vec3(CX + 4, FLOOR + 3, CZ - 14), pictures, "6_shelf");
        PlaygroundSelfTest.aimAt = () -> live.site.world(new Vec3(CX + 4, FLOOR + 6, CZ - 17));
        waitTicks(4);
        PlaygroundSelfTest.holdForward = true;
        PlaygroundSelfTest.holdJump = true;
        try {
            until("the attic", 200, () -> me().getY() - live.site.origin.getY() > FLOOR + 3.9 && me().onGround());
        } finally {
            PlaygroundSelfTest.holdForward = false;
            PlaygroundSelfTest.holdJump = false;
        }
        put(live, new Vec3(CX + 0.5, FLOOR + 4, CZ - 16));
        look(live, new Vec3(CX + 0.5, FLOOR + 4, CZ), pictures, "7_attic");
        PlaygroundSelfTest.aimAt = null;
        log("  the snow globe: up to the lookout");
    }

    /** The one that plays longest first, and past the one that is free in between. */
    private static void musicBox(LiveSite live, boolean pictures) {
        MusicBox box = on(() -> MusicBox.of(live));
        put(live, new Vec3(CX - 18.5, FOOT, CZ + 0.5));
        look(live, new Vec3(CX, FOOT + 2, CZ), pictures, "0_door");
        put(live, new Vec3(CX + 7, FOOT, CZ + 7));
        look(live, new Vec3(CX + 1, FOOT + 2, CZ - 12), pictures, "1_table");
        walk(live, new Vec3(CX + 3.5, FOOT, CZ + 0.5));
        long began = on(() -> live.level.getGameTime());
        for (int drum : new int[] {2, 1, 0}) {
            walk(live, new Vec3(CX + 3.5, FOOT, CZ + 0.5));
            while (on(box::free) != drum) {
                int was = on(box::free);
                act(() -> RunSelfTest.click(live, new BlockPos(CX + 2, FOOT + 1, CZ)));
                until("the snow to move", 100, () -> box.free() != was);
            }
            Vec3 crank = drum == 2 ? new Vec3(CX + 0.5, FOOT, CZ + 13.5) : drum == 1 ? new Vec3(CX + 13.5, FOOT, CZ + 0.5) : new Vec3(CX + 0.5, FOOT, CZ - 12.5);
            walk(live, crank);
            BlockPos lever = drum == 2 ? new BlockPos(CX, FOOT + 1, CZ + 15) : drum == 1 ? new BlockPos(CX + 15, FOOT + 1, CZ) : new BlockPos(CX, FOOT + 1, CZ - 15);
            act(() -> RunSelfTest.click(live, lever));
            check(on(() -> box.plays(drum)), "drum " + drum + " does not play");
            log("  drum {} wound after {} ticks", drum, on(() -> live.level.getGameTime()) - began);
            if (drum == 2 && pictures) quick("globe_2_drum");
        }
        check(on(() -> live.facts().has("snow_globe", "foot")), "all three were wound and the stair is shut");
    }

    private static void put(LiveSite live, Vec3 local) {
        act(() -> live.run.teleport(me(), live.site.world(local), 0));
        waitTicks(6);
    }

    private static void look(LiveSite live, Vec3 local, boolean pictures, String name) {
        PlaygroundSelfTest.aimAt = () -> live.site.world(local);
        if (!pictures) return;
        waitTicks(25);
        quick("globe_" + name);
    }

    private static void walk(LiveSite live, Vec3 local) {
        Vec3 to = live.site.world(local);
        PlaygroundSelfTest.aimAt = () -> to.add(0, 1.6, 0);
        waitTicks(4);
        PlaygroundSelfTest.holdForward = true;
        try {
            until("a walk to " + local, 300, () -> me().position().multiply(1, 0, 1).distanceTo(to.multiply(1, 0, 1)) < 1);
        } finally {
            PlaygroundSelfTest.holdForward = false;
        }
    }
}
