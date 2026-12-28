package com.killclaude.dev;

import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.watch.Watchers;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Somebody to watch when you are alone (the playground's WATCHING board): a player without a client, who starts a practice run and
 * is taken from place to place in it. Gone once nobody watches.
 */
public final class StandIn {
    private StandIn() {}

    /** Long enough to look around at each place. */
    private static final int STAY = 20 * 12;

    private static @Nullable ServerPlayer player;
    private static @Nullable EmbeddedChannel line;
    private static UUID watcher;
    private static int since, stop;
    private static boolean seen;

    public static void init() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> tick());
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent event) -> remove());
    }

    /** @return a problem to show, or null if it is on its way */
    public static @Nullable Component play(ServerPlayer forWhom) {
        if (RunManager.busy() || player != null) return Component.translatable("killclaude.run.error.busy");
        MinecraftServer server = forWhom.server;
        GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes("kc-stand-in".getBytes(java.nio.charset.StandardCharsets.UTF_8)), "StandIn");
        ServerPlayer fresh = new ServerPlayer(server, forWhom.serverLevel(), profile, ClientInformation.createDefault());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        line = new EmbeddedChannel(connection);
        net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection);
        server.getPlayerList().placeNewPlayer(connection, fresh, CommonListenerCookie.createInitial(profile, false));
        player = fresh;
        watcher = forWhom.getUUID();
        since = stop = 0;
        seen = false;
        Watchers.choose(fresh, false);
        if (!Watchers.chose(watcher)) Watchers.choose(forWhom, true);
        // Practice, so that a run that was left stays.
        Component problem = RunManager.startTrial(server, List.of(fresh), "terraces", null, Run.Trial.MOVES);
        if (problem != null) remove();
        return problem;
    }

    private static void tick() {
        if (player == null) return;
        // Nobody reads what is sent to it.
        line.releaseOutbound();
        Run run = RunManager.current();
        if (run == null || !run.has(player)) {
            if (!RunManager.busy()) remove();
            return;
        }
        player.setHealth(player.getMaxHealth());
        ServerPlayer who = player.server.getPlayerList().getPlayer(watcher);
        boolean watched = who != null && Watchers.isWatching(who);
        seen |= watched;
        if (seen && !watched) {
            RunManager.quit();
            return;
        }
        if (++since % STAY != 0) return;
        List<Site.Arrival> places = List.copyOf(run.hub().site.arrivals.values());
        Site.Arrival next = places.get(++stop % places.size());
        run.teleport(player, run.hub().site.world(next.pos()), next.yaw());
    }

    private static void remove() {
        ServerPlayer gone = player;
        player = null;
        if (gone == null) return;
        ServerPlayer who = gone.server.getPlayerList().getPlayer(watcher);
        if (who != null) Watchers.choose(who, false);
        gone.server.getPlayerList().remove(gone);
        line.releaseOutbound();
        line = null;
    }
}
