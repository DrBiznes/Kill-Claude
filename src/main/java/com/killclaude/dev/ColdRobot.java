package com.killclaude.dev;

import static com.killclaude.dev.RunSelfTest.act;
import static com.killclaude.dev.RunSelfTest.check;
import static com.killclaude.dev.RunSelfTest.log;
import static com.killclaude.dev.RunSelfTest.me;
import static com.killclaude.dev.RunSelfTest.on;
import static com.killclaude.dev.RunSelfTest.until;
import static com.killclaude.dev.RunSelfTest.waitTicks;

import com.killclaude.KcIds;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.Push;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.yacht.Rut;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Tries what lies about in Cold Storage. Part of {@link RunSelfTest}. */
final class ColdRobot {
    private ColdRobot() {}

    /** Sends the three curling stones down the sheet, the middle one round the snowman first, and sees the case open. */
    static void curling(Run run, Consumer<String> picture) {
        LiveSite hub = run.hub();
        if (!hub.site.doors.containsKey("curling_case")) return;
        BlockPos pane = hub.site.doors.get("curling_case").cells().getFirst(), first = hub.site.bodies.get("curling_0").from();
        check(on(() -> !hub.level.getBlockState(hub.site.world(pane)).isAir()), "the curling case is open before anybody played");
        act(() -> run.teleport(me(), hub.site.world(Vec3.atBottomCenterOf(first.offset(6, 0, 3))), 180));
        until("the curling stones", 100, () -> hub.bodyId("curling_0") != null && hub.bodyId("curling_1") != null && hub.bodyId("curling_2") != null);
        waitTicks(20);
        int[] order = {1, 2, 0};
        double[] aside = {0, 0.12, -0.1};
        for (int i : order) {
            UUID stone = on(stone(hub, i));
            act(() -> Push.at(hub.level, stone, SableBridge.position(hub.level, stone), new Vec3(aside[i], 0, -1).normalize().scale(3), me()));
            waitTicks(120);
            log("  curling stone {} lies at {}", i + 1, on(whereabouts(hub, i)));
        }
        picture.accept("curling");
        for (int i = 0; i < 3; i++) {
            Vec3 at = on(whereabouts(hub, i));
            log("  in the end stone {} lies at {}", i + 1, at);
        }
        until("the curling case to open", 60, () -> hub.level.getBlockState(hub.site.world(pane)).isAir());
        log("  three stones in the ring open the case");
    }

    private static java.util.function.Supplier<UUID> stone(LiveSite hub, int i) {
        return () -> hub.bodyId("curling_" + i);
    }

    private static java.util.function.Supplier<Vec3> whereabouts(LiveSite hub, int i) {
        return () -> SableBridge.position(hub.level, hub.bodyId("curling_" + i)).subtract(Vec3.atLowerCornerOf(hub.site.origin));
    }
}
