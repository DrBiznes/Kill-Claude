package com.killclaude.run;

import com.killclaude.combat.CombatZones;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.MapViewPayload;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Tells each player's minimap how to look at where they are (HUD_AND_UI §3): the level they are in decides
 * ({@link Site#mapInside}). Server thread only.
 */
public final class MapFeed {
    private MapFeed() {}

    /** The ordinal goes over the wire; append only. */
    public enum View {
        /** No map. */
        NONE,
        /** From the sky. */
        OPEN,
        /** Cut off just above the player's head, and only what they have seen. */
        INSIDE
    }

    private static final int INTERVAL = 5;
    private static final Map<UUID, MapViewPayload> SENT = new HashMap<>();
    /** Counts up with every run. Not a hash: two runs in a row must differ. */
    private static int runs;
    private static @Nullable Run last;
    /** The level a photo or a test stands in while there is no run. */
    public static @Nullable Site standIn;

    /** Every player's map starts blank, as it does with each run. */
    public static void forget() {
        runs++;
    }

    /** The playground's switch: the map looks inside wherever there is no level. */
    public static boolean extraInside;

    public static void init() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> SENT.remove(event.getEntity().getUUID()));
        // The client forgets it when it changes level.
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> SENT.remove(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent event) -> SENT.remove(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            SENT.clear();
            last = null;
            standIn = null;
            extraInside = false;
        });
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % INTERVAL != 0) return;
        Run run = RunManager.current();
        if (run != last) {
            last = run;
            if (run != null) forget();
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            MapViewPayload payload = new MapViewPayload(view(player, run).ordinal(), runs);
            if (!payload.equals(SENT.put(player.getUUID(), payload))) KcNetwork.sendToPlayer(player, payload);
        }
    }

    public static View view(ServerPlayer player, @Nullable Run run) {
        if (!CombatZones.isCombatZone(player)) return View.NONE;
        LiveSite live = run == null ? null : run.siteOf(player);
        Site site = live != null ? live.site : standIn;
        if (site == null) return extraInside ? View.INSIDE : View.OPEN;
        return site.mapInside(player.position().subtract(Vec3.atLowerCornerOf(site.origin))) ? View.INSIDE : View.OPEN;
    }
}
