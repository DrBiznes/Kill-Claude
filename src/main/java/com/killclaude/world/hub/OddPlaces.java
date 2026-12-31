package com.killclaude.world.hub;

import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** From the playground straight to the Old Town, the ranch and the hub's small finds. */
public final class OddPlaces {
    private OddPlaces() {}

    private record Going(boolean after, String arrival, Consumer<ServerPlayer> then) {}

    private static final Map<UUID, Going> GOING = new HashMap<>();

    static void init(IEventBus bus) {
        bus.addListener((PlayerTickEvent.Post event) -> {
            if (!GOING.isEmpty() && event.getEntity() instanceof ServerPlayer player) arrive(player);
        });
        bus.addListener((ServerStoppedEvent event) -> GOING.clear());
    }

    /** @param arrival one of the level's arrivals */
    public static void visit(ServerPlayer player, String arrival, boolean after) {
        visit(player, arrival, after, there -> {});
    }

    /** @param then once they stand there */
    public static void visit(ServerPlayer player, String arrival, boolean after, Consumer<ServerPlayer> then) {
        GOING.put(player.getUUID(), new Going(after, arrival, then));
        Hub.toLand(player, after);
    }

    private static void arrive(ServerPlayer player) {
        Going going = GOING.get(player.getUUID());
        if (going == null || player.level().dimension() != HubLayout.LAND.dimension(going.after())) return;
        GOING.remove(player.getUUID());
        Site site = Levels.get(HubLayout.LAND.id(going.after())).join();
        Site.Arrival to = site.arrivals.get(going.arrival());
        Vec3 at = site.world(to.pos());
        player.teleportTo(player.serverLevel(), at.x, at.y, at.z, Set.of(), to.yaw(), 0);
        going.then().accept(player);
    }
}
