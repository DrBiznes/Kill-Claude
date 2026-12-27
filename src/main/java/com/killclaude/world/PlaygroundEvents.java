package com.killclaude.world;

import com.killclaude.KillClaude;
import com.killclaude.playground.PlaygroundBuilder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.PrimaryLevelData;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** Playground dev mode ({@link Playground#DEV_MODE}): everyone who logs in lands in the playground. */
final class PlaygroundEvents {
    private PlaygroundEvents() {}

    static void register(IEventBus gameBus) {
        if (!Playground.DEV_MODE) return;
        gameBus.addListener(PlaygroundEvents::onServerStarted);
        // LOWEST, and registered after ArenaEvents: an arena stash is restored before we move anyone.
        gameBus.addListener(EventPriority.LOWEST, PlaygroundEvents::onLoggedIn);
    }

    /** Our datapack dimensions make vanilla ask "experimental settings, proceed?" on every open; answer once, for good. */
    private static void onServerStarted(ServerStartedEvent event) {
        if (event.getServer().getWorldData() instanceof PrimaryLevelData data) data.withConfirmedWarning(true);
        KillClaude.LOGGER.info("Playground dev mode: players are sent to {} on login", com.killclaude.KcIds.PLAYGROUND.location());
    }

    private static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (Playground.isPlayground(player.level())) {
            PlaygroundBuilder.ensureBuilt(player.serverLevel());
            return;
        }
        if (!Playground.enter(player)) {
            KillClaude.LOGGER.warn("Playground dev mode is on but {} could not be moved to the playground", player.getGameProfile().getName());
        }
    }
}
