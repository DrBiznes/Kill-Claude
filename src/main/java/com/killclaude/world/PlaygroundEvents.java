package com.killclaude.world;

import com.killclaude.KillClaude;
import com.killclaude.playground.PlaygroundBuilder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.PrimaryLevelData;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** The playground's own save ({@link Playground#owns}): everyone who logs in lands in the playground. */
final class PlaygroundEvents {
    private PlaygroundEvents() {}

    static void register(IEventBus gameBus) {
        gameBus.addListener(PlaygroundEvents::onServerStarted);
        // Also Minecraft's own switch, F3 + F4. A run takes the mode away before it takes the player.
        gameBus.addListener((PlayerEvent.PlayerChangeGameModeEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && Playground.isPlayground(player.level()) && !ArenaSession.hasStash(player)) Playground.MODES.put(player.getUUID(), event.getNewGameMode());
        });
        gameBus.addListener((ServerStoppedEvent event) -> Playground.MODES.clear());
        // LOWEST, and registered after ArenaEvents: an arena stash is restored before we move anyone.
        gameBus.addListener(EventPriority.LOWEST, PlaygroundEvents::onLoggedIn);
    }

    /** Our datapack dimensions make vanilla ask "experimental settings, proceed?" on every open; answer once, for good. */
    private static void onServerStarted(ServerStartedEvent event) {
        if (!Playground.owns(event.getServer())) return;
        if (event.getServer().getWorldData() instanceof PrimaryLevelData data) data.withConfirmedWarning(true);
        event.getServer().getPlayerList().setAllowCommandsForAllPlayers(true);
        KillClaude.LOGGER.info("The playground's save: players are sent to {} on login", com.killclaude.KcIds.PLAYGROUND.location());
    }

    private static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !Playground.owns(player.server)) return;
        // Everybody may use every command here, friends too. Again on each login, as opening a world to friends sets it anew.
        player.server.getPlayerList().setAllowCommandsForAllPlayers(true);
        player.server.getPlayerList().sendPlayerPermissionLevel(player);
        if (Playground.isPlayground(player.level())) {
            PlaygroundBuilder.ensureBuilt(player.serverLevel());
            player.setGameMode(Playground.mode(player));
            return;
        }
        if (!Playground.enter(player)) {
            KillClaude.LOGGER.warn("{} could not be moved to the playground", player.getGameProfile().getName());
        }
    }
}
