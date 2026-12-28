package com.killclaude.world;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Game-bus listeners that keep the arena stash consistent and the arena safe. */
final class ArenaEvents {
    private ArenaEvents() {}

    /** Players who "died" this tick; reset at the end of the tick, outside the damage call stack. */
    private static final Set<UUID> PENDING_RESET = new HashSet<>();

    static void register(IEventBus gameBus) {
        // LOWEST: after the combat core has removed its max-health modifier (it listens at default priority).
        gameBus.addListener(EventPriority.LOWEST, ArenaEvents::onChangedDimension);
        gameBus.addListener(EventPriority.LOWEST, ArenaEvents::onLoggedIn);
        gameBus.addListener(ArenaEvents::onLoggedOut);
        gameBus.addListener(EventPriority.LOWEST, ArenaEvents::onRespawn);
        gameBus.addListener(ArenaEvents::onDeath);
        gameBus.addListener(ArenaEvents::onToss);
        gameBus.addListener(ArenaEvents::onEntityJoin);
        gameBus.addListener(ArenaEvents::onPlayerTick);
        gameBus.addListener(ArenaEvents::onServerTick);
    }

    /** Left the arena some other way (operator /tp, /execute in, a portal, another mod). */
    private static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (ArenaSession.holdsRunState(event.getTo()) || ArenaSession.isRestoring(player)) return;
        if (ArenaSession.hasStash(player)) ArenaSession.restore(player);
    }

    /** Crash recovery: the last save happened while the player was inside. */
    private static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (ArenaSession.hasStash(player)) {
            KillClaude.LOGGER.info("Restoring arena stash for {} on login", player.getGameProfile().getName());
            ArenaSession.restore(player);
        }
    }

    /** Runs before the player file is written, so the on-disk player is as they were before the arena. */
    private static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (ArenaSession.hasStash(player)) ArenaSession.restore(player);
    }

    /** Only reachable if something else let the player really die inside (the stash is copied on death). */
    private static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (ArenaSession.hasStash(player) && !ArenaSession.holdsRunState(player.level())) ArenaSession.restore(player);
    }

    /** Design call 6: lethal damage in the arena resets the player instead of killing them. */
    private static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!ArenaLayout.isArena(player.level()) && !Playground.isPlayground(player.level())) return;
        event.setCanceled(true);
        player.setHealth(player.getMaxHealth());
        PENDING_RESET.add(player.getUUID());
    }

    /** No tossing in the arena: the stack goes straight back, so kit items can't be lost or handed around. */
    private static void onToss(ItemTossEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        if (!ArenaLayout.isArena(player.level())) return;
        event.setCanceled(true);
        ItemStack stack = event.getEntity().getItem();
        player.getInventory().add(stack);
        player.inventoryMenu.sendAllDataToRemote();
    }

    /** Kit items never exist as item entities in the arena, whatever dropped them. */
    private static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !ArenaLayout.isArena(event.getLevel())) return;
        if (event.getEntity() instanceof ItemEntity item && ArenaStash.isKitItem(item.getItem())) {
            event.setCanceled(true);
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (ArenaLayout.isArena(player.level())) {
            // Fell off or got launched out: put them back before the void can matter.
            if (!player.isSpectator() && !ArenaLayout.inBounds(player.getX(), player.getY(), player.getZ())) {
                ArenaSession.teleportToArenaSpawn(player, player.serverLevel());
            }
        } else if (player.tickCount % 20 == 0 && !ArenaSession.holdsRunState(player.level()) && ArenaSession.hasStash(player) && !ArenaSession.isRestoring(player)) {
            // Safety net for any exit route that fired no event we listen to.
            ArenaSession.restore(player);
        }
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        ArenaSession.applyPendingHealth(server);
        if (PENDING_RESET.isEmpty()) return;
        Set<ServerLevel> cleared = new HashSet<>();
        for (UUID id : PENDING_RESET) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null) continue;
            ServerLevel level = player.serverLevel();
            boolean playground = Playground.isPlayground(level);
            if (!playground && !ArenaLayout.isArena(level)) continue;
            // In the playground somebody else may still be fighting them.
            boolean goesOn = playground && level.players().stream().anyMatch(p -> p != player && !p.isSpectator() && !PENDING_RESET.contains(p.getUUID()) && ArenaLayout.inBounds(p.getX(), p.getY(), p.getZ()));
            if (!goesOn && cleared.add(level)) ArenaSpawner.clear(level);
            player.removeAllEffects();
            player.setHealth(player.getMaxHealth());
            player.getFoodData().setFoodLevel(20);
            if (playground) Playground.teleportToSpawn(player, level);
            else ArenaSession.teleportToArenaSpawn(player, level);
            player.sendSystemMessage(Component.translatable(goesOn ? "killclaude.arena.death.on" : "killclaude.arena.death"));
        }
        PENDING_RESET.clear();
    }
}
