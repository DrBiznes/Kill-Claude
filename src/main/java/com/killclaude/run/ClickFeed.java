package com.killclaude.run;

import com.killclaude.net.ClickSpotsPayload;
import com.killclaude.net.KcNetwork;
import com.killclaude.rooms.level.LiveSite;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Tells each player's client which blocks of their level take a click, whatever block it is. There the use button belongs to the block
 * and not to the weapon in hand ({@code client/ClickClient}). Server thread only.
 */
final class ClickFeed {
    private ClickFeed() {}

    private static final int INTERVAL = 5;
    private static final Map<UUID, Set<BlockPos>> SENT = new HashMap<>();

    static void init() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> SENT.remove(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> SENT.clear());
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % INTERVAL != 0) return;
        Run run = RunManager.current();
        Map<LiveSite, Set<BlockPos>> found = new HashMap<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            LiveSite site = run == null ? null : run.siteOf(player);
            Set<BlockPos> spots = site == null ? Set.of() : found.computeIfAbsent(site, LiveSite::clickable);
            Set<BlockPos> before = SENT.put(player.getUUID(), spots);
            if (!spots.equals(before == null ? Set.of() : before)) KcNetwork.sendToPlayer(player, new ClickSpotsPayload(spots));
        }
    }
}
