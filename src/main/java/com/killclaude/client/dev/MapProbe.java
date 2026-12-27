package com.killclaude.client.dev;

import com.killclaude.KillClaude;
import com.killclaude.dev.RoomShots;
import dev.diorama.DioramaClient;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * What the minimap costs, for {@code roomShots -Proom=map:<level>}: for each spot, the frame time, the time the render
 * thread spends drawing the map, and the processor time of the map's own threads, all in {@code latest.log}.
 */
final class MapProbe {
    private MapProbe() {}

    private static final ThreadMXBean THREADS = ManagementFactory.getThreadMXBean();
    private static String spot;
    private static long began, layerBegan, drawing, worstDraw;
    private static int frames;
    private static Map<Long, Long> cpu = Map.of();

    static void init() {
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post event) -> frame());
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (RenderGuiLayerEvent.Pre event) -> {
            if (event.getName().getNamespace().equals("diorama")) layerBegan = System.nanoTime();
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (RenderGuiLayerEvent.Post event) -> {
            if (!event.getName().getNamespace().equals("diorama")) return;
            long took = System.nanoTime() - layerBegan;
            drawing += took;
            worstDraw = Math.max(worstDraw, took);
        });
    }

    private static void frame() {
        frames++;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && RoomShots.bigMap != (mc.screen != null)) {
            if (mc.screen != null) mc.screen.onClose();
            else KeyMapping.click(DioramaClient.OPEN_MAP.getKey());
        }
        String now = RoomShots.measuring;
        if (java.util.Objects.equals(now, spot)) return;
        if (spot != null) report();
        spot = now;
        began = System.nanoTime();
        frames = 0;
        drawing = worstDraw = 0;
        cpu = cpu();
    }

    private static void report() {
        double seconds = (System.nanoTime() - began) / 1e9;
        Map<String, Double> busy = new java.util.TreeMap<>();
        for (var entry : cpu().entrySet()) {
            var info = THREADS.getThreadInfo(entry.getKey());
            double used = (entry.getValue() - cpu.getOrDefault(entry.getKey(), 0L)) / 1e9 / seconds;
            if (info != null && used > 0.005) busy.merge(info.getThreadName().replaceAll("[-# ]*\\d+$", ""), used, Double::sum);
        }
        StringBuilder cores = new StringBuilder();
        busy.forEach((name, used) -> cores.append(String.format(" %s=%.2f", name, used)));
        KillClaude.LOGGER.info("[mapProbe] {}: {} s, {} ms a frame, map {} ms a frame (worst {}), cores busy:{}", spot, String.format("%.1f", seconds),
                String.format("%.1f", seconds * 1000 / Math.max(1, frames)), String.format("%.2f", drawing / 1e6 / Math.max(1, frames)),
                String.format("%.1f", worstDraw / 1e6), cores);
    }

    private static Map<Long, Long> cpu() {
        Map<Long, Long> out = new HashMap<>();
        for (long id : THREADS.getAllThreadIds()) out.put(id, THREADS.getThreadCpuTime(id));
        return out;
    }
}
