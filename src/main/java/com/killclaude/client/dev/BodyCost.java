package com.killclaude.client.dev;

import com.killclaude.KillClaude;
import com.killclaude.dev.PlaygroundSelfTest;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.common.NeoForge;

/** What drawing a player costs on the processor, with and without a player pack: logged every 10 seconds of a self-test as {@code [bodycost]}. */
public final class BodyCost {
    private BodyCost() {}

    private static final Map<String, long[]> SPENT = new TreeMap<>();
    private static long playerFrom, livingFrom;
    private static int ticks;

    public static void init() {
        if (!PlaygroundSelfTest.ENABLED) return;
        NeoForge.EVENT_BUS.addListener((RenderPlayerEvent.Pre event) -> playerFrom = System.nanoTime());
        NeoForge.EVENT_BUS.addListener((RenderPlayerEvent.Post event) -> add("player", playerFrom));
        NeoForge.EVENT_BUS.addListener((RenderLivingEvent.Pre<?, ?> event) -> livingFrom = System.nanoTime());
        NeoForge.EVENT_BUS.addListener((RenderLivingEvent.Post<?, ?> event) -> {
            if (!(event.getEntity() instanceof Player)) add(event.getEntity().getType().toShortString(), livingFrom);
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            if (++ticks % 200 != 0) return;
            SPENT.forEach((what, sum) -> KillClaude.LOGGER.info("[bodycost] {}: {} microseconds, drawn {} times", what, sum[0] / sum[1] / 1000, sum[1]));
            SPENT.clear();
        });
    }

    private static void add(String what, long from) {
        long[] sum = SPENT.computeIfAbsent(what, w -> new long[2]);
        sum[0] += System.nanoTime() - from;
        sum[1]++;
    }
}
