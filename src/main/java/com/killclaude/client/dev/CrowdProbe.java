package com.killclaude.client.dev;

import com.killclaude.KillClaude;
import com.killclaude.dev.CrowdScript;
import com.killclaude.dev.PlaygroundSelfTest;
import com.mojang.authlib.GameProfile;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Frame time and the render thread's own processor time for each scene of {@link CrowdScript}, logged as {@code [crowd]}. */
public final class CrowdProbe {
    private CrowdProbe() {}

    private static final ThreadMXBean THREADS = ManagementFactory.getThreadMXBean();
    private static final List<RemotePlayer> FIGURES = new ArrayList<>();
    private static String phase;
    private static long began, busy;
    private static int frames, ticks;

    public static void init() {
        if (!PlaygroundSelfTest.ENABLED) return;
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> figures(Minecraft.getInstance()));
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post event) -> {
            frames++;
            String now = CrowdScript.phase;
            if (java.util.Objects.equals(now, phase)) return;
            if (phase != null) {
                KillClaude.LOGGER.info("[crowd] {}: {} ms a frame, of which the render thread works {} ms, {} frames", phase,
                        String.format("%.2f", (System.nanoTime() - began) / 1e6 / frames), String.format("%.2f", (THREADS.getCurrentThreadCpuTime() - busy) / 1e6 / frames), frames);
            }
            phase = now;
            began = System.nanoTime();
            busy = THREADS.getCurrentThreadCpuTime();
            frames = 0;
        });
    }

    /** Three figures that walk up and down in front of the camera. */
    private static void figures(Minecraft mc) {
        if (mc.player == null || !CrowdScript.players) {
            FIGURES.forEach(Entity::discard);
            FIGURES.clear();
            return;
        }
        if (FIGURES.isEmpty()) {
            for (int i = 0; i < 3; i++) {
                RemotePlayer figure = new RemotePlayer(mc.level, new GameProfile(UUID.nameUUIDFromBytes(new byte[] {(byte) i}), "Friend" + i));
                figure.setId(-1000 - i);
                mc.level.addEntity(figure);
                FIGURES.add(figure);
            }
        }
        ticks++;
        for (int i = 0; i < 3; i++) {
            RemotePlayer figure = FIGURES.get(i);
            double along = Math.sin((ticks + i * 15) / 20.0) * 2;
            float yaw = Math.cos((ticks + i * 15) / 20.0) > 0 ? -90 : 90;
            figure.lerpTo(mc.player.getX() - 3 + i * 3 + along, mc.player.getY(), mc.player.getZ() + 5, yaw, 0, 3);
            figure.lerpHeadTo(yaw, 3);
        }
    }
}
