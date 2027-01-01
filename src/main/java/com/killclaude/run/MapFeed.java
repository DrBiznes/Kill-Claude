package com.killclaude.run;

import com.killclaude.combat.CombatZones;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.MapViewPayload;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Tells each player's map how to look at where they are (HUD_AND_UI §3): the level they are in decides
 * ({@link Site#mapInside}), and is as far as the big map goes. Server thread only.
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
            MapViewPayload payload = payload(player, run);
            if (!payload.equals(SENT.put(player.getUUID(), payload))) KcNetwork.sendToPlayer(player, payload);
        }
    }

    /** The level a player is in: all of the world their map may show. */
    public static @Nullable Site site(ServerPlayer player, @Nullable Run run) {
        LiveSite live = run == null ? null : run.siteOf(player);
        if (live != null) return live.site;
        return standIn != null ? standIn : Levels.at(player.level().dimension(), player.position());
    }

    public static MapViewPayload payload(ServerPlayer player, @Nullable Run run) {
        View view = view(player, run);
        Site site = view == View.NONE ? null : site(player, run);
        if (site == null) return new MapViewPayload(view.ordinal(), runs, null, List.of());
        return new MapViewPayload(view.ordinal(), runs, site.zone(), site.places.stream().map(place ->
                new MapViewPayload.Place(site.world(place.pos()), Component.translatable("killclaude.hub.place." + place.id()), place.icon())).toList());
    }

    public static View view(ServerPlayer player, @Nullable Run run) {
        if (!CombatZones.isCombatZone(player)) return View.NONE;
        Site site = site(player, run);
        if (site == null) return extraInside ? View.INSIDE : View.OPEN;
        Vec3 feet = player.position().subtract(Vec3.atLowerCornerOf(site.origin));
        if (site.mapHidden(feet)) return View.NONE;
        return site.mapInside(feet) ? View.INSIDE : View.OPEN;
    }
}
