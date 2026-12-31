package com.killclaude.combat.weapon;

import com.killclaude.net.KcNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Player kit wiring: weapon items, bolt entity, input handling, double jump, movement upgrades. OWNER: player-kit agent. */
public final class KitModule {
    private KitModule() {}

    /** Gives the air jumps back in mid-air, and tells their client, which counts its own. */
    public static void refillAirJumps(ServerPlayer player) {
        KitServer.refillAirJumps(player);
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, com.killclaude.net.AirJumpRefillPayload.INSTANCE);
    }

    public static void init(IEventBus modBus) {
        KitRegistry.init(modBus);

        KcNetwork.onActionInput = KitServer::onActionInput;
        KcNetwork.onAirJump = KitServer::onAirJump;
        KcNetwork.onMove = MoveServer::onMove;

        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                KitServer.tick(player);
                MoveServer.tick(player);
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingFallEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                KitServer.onLanded(player);
                MoveServer.onLanded(player);
            }
        });
        // The client never sends vanilla attacks while a weapon is held in a zone; refuse them anyway.
        NeoForge.EVENT_BUS.addListener((AttackEntityEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && KitServer.ownsAttackInput(player)) event.setCanceled(true);
        });

        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            forget(event);
            if (event.getEntity() instanceof ServerPlayer player) MoveServer.forget(player);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> {
            forget(event);
            if (event.getEntity() instanceof ServerPlayer player) MoveServer.forget(player);
        });
        // Extra air jumps survive a death inside the run; the new player entity needs its stat modifier again.
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent event) -> {
            forget(event);
            if (event.getEntity() instanceof ServerPlayer player) MoveServer.onRespawn(player);
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            KitServer.clear();
            MoveServer.clear();
        });
    }

    private static void forget(PlayerEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) KitServer.forget(player);
    }

    /** The Blade's rising slash is ready at once (sudo). */
    public static void readyRising(net.minecraft.server.level.ServerPlayer player) {
        KitServer.readyRising(player);
    }
}
