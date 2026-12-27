package com.killclaude.world.hub;

import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubStorage;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** The way into the storage hall from the playground. What hangs in it is each player's own game's business (meta/unlock/client). */
public final class StorageHall {
    private StorageHall() {}

    private static final Set<UUID> EXPECTED = new HashSet<>();

    static void init(IEventBus bus) {
        bus.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player && HubLayout.of(player.level()) == HubLayout.LAND && EXPECTED.remove(player.getUUID())) go(player);
        });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> EXPECTED.remove(event.getEntity().getUUID()));
        bus.addListener((ServerStoppedEvent event) -> EXPECTED.clear());
    }

    /** From anywhere, to just inside its door. The land may have to be built first. */
    public static void visit(ServerPlayer player) {
        EXPECTED.add(player.getUUID());
        LandWalk.enter(player, true);
    }

    private static void go(ServerPlayer player) {
        Vec3 at = HubLayout.LAND.world(HubStorage.ARRIVE);
        player.teleportTo(player.serverLevel(), at.x, at.y, at.z, Set.of(), HubStorage.ARRIVE_YAW, 0);
    }
}
