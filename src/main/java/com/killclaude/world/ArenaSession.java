package com.killclaude.world;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * Entering and leaving the arena, and the stash that makes it undoable.
 *
 * Invariant: a player has a stash attachment exactly while their inventory is "arena state".
 * Every path out goes through {@link #restore}; it removes the stash only after the survival
 * state is back, and it never drops or keeps arena items. See docs/m1/arena.md for the path table.
 */
public final class ArenaSession {
    private ArenaSession() {}

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, KillClaude.MODID);

    public static final Supplier<AttachmentType<ArenaStash>> STASH = ATTACHMENTS.register("arena_stash",
            () -> AttachmentType.builder(() -> new ArenaStash(new CompoundTag()))
                    .serialize(ArenaStash.CODEC)
                    .copyOnDeath()
                    .build());

    /** Players whose restore is currently teleporting them; the dimension-change listener skips them. */
    private static final Set<UUID> RESTORING = new HashSet<>();
    /** Saved health to re-apply one tick after a restore, in case another module touched max health late. */
    private static final Map<UUID, Float> PENDING_HEALTH = new HashMap<>();

    public enum EnterResult { ENTERED, ALREADY_INSIDE, NO_DIMENSION, FAILED }

    public enum LeaveResult { LEFT, NOT_INSIDE, FAILED }

    static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }

    public static boolean hasStash(ServerPlayer player) {
        return player.hasData(STASH.get());
    }

    public static boolean isRestoring(ServerPlayer player) {
        return RESTORING.contains(player.getUUID());
    }

    public static EnterResult enter(ServerPlayer player) {
        return enter(player, null);
    }

    /**
     * @param kit hotbar items in order, slot 0 first; null for the M1 kit (Blade)
     */
    public static EnterResult enter(ServerPlayer player, @Nullable List<ItemStack> kit) {
        ServerLevel arena = player.server.getLevel(KcIds.ARENA);
        if (arena == null) return EnterResult.NO_DIMENSION;
        ArenaBuilder.ensureBuilt(arena);
        return enter(player, kit, arena, ArenaLayout.playerSpawn(), ArenaLayout.SPAWN_YAW);
    }

    /** The dimensions whose inventory is run state: a player in one has a stash, and leaving restores it. */
    public static boolean holdsRunState(net.minecraft.world.level.Level level) {
        return level != null && holdsRunState(level.dimension());
    }

    public static boolean holdsRunState(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension) {
        return dimension == KcIds.ARENA || dimension == KcIds.RUN;
    }

    /** Stashes the player's inventory and state and puts them at a spot in the arena or the run dimension. */
    public static EnterResult enter(ServerPlayer player, @Nullable List<ItemStack> kit, ServerLevel arena, Vec3 spawn, float yaw) {
        if (!player.isAlive()) return EnterResult.FAILED;

        if (hasStash(player)) {
            // Never overwrite a stash: it holds what the player really owns.
            if (holdsRunState(player.level())) return EnterResult.ALREADY_INSIDE;
            restore(player);
            if (hasStash(player)) return EnterResult.FAILED;
        }

        player.stopRiding();
        if (player.isSleeping()) player.stopSleepInBed(true, true);
        // Returns the cursor stack and crafting grid to the inventory so the snapshot holds them.
        com.killclaude.world.hub.opening.Practice.stop(player);
        player.closeContainer();

        ArenaStash stash = ArenaStash.capture(player);
        player.setData(STASH.get(), stash);

        Inventory inv = player.getInventory();
        inv.clearContent();
        player.removeAllEffects();
        player.experienceProgress = 0;
        player.totalExperience = 0;
        player.setExperienceLevels(0);
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(5.0f);
        player.setAbsorptionAmount(0);
        player.clearFire();
        player.fallDistance = 0;
        player.setGameMode(GameType.ADVENTURE);

        player.teleportTo(arena, spawn.x, spawn.y, spawn.z, Set.of(), yaw, 0.0f);
        if (player.level() != arena) {
            // Something vetoed the dimension change: undo everything.
            stash.apply(player);
            player.removeData(STASH.get());
            return EnterResult.FAILED;
        }

        if (kit != null) giveKit(player, kit);
        else giveKit(player);
        return EnterResult.ENTERED;
    }

    /**
     * Swaps the kit of a player already in the arena or the playground (class switch): the whole
     * inventory is replaced, armour and offhand included. Items there are disposable, so nothing is kept.
     *
     * @return false if the player is in neither
     */
    public static boolean rekit(ServerPlayer player, List<ItemStack> kit) {
        if (!holdsRunState(player.level()) && !Playground.isPlayground(player.level()) && !com.killclaude.world.hub.Hub.isHub(player.level())) return false;
        com.killclaude.world.hub.opening.Practice.stop(player);
        player.containerMenu.setCarried(ItemStack.EMPTY);
        // Only a chest or the like. Closing closes whatever screen the client has open, the lobby's too, and that puts
        // the mouse back in the middle.
        if (player.containerMenu != player.inventoryMenu) player.closeContainer();
        player.inventoryMenu.getCraftSlots().clearContent();
        player.getInventory().clearContent();
        giveKit(player, kit);
        return true;
    }

    /** Adds items to a player in the arena; anything that doesn't fit drops at their feet. */
    public static int give(ServerPlayer player, List<ItemStack> items) {
        int given = 0;
        for (ItemStack stack : items) {
            if (stack.isEmpty()) continue;
            player.getInventory().placeItemBackInInventory(stack.copy());
            given++;
        }
        player.inventoryMenu.broadcastChanges();
        return given;
    }

    public static LeaveResult leave(ServerPlayer player) {
        if (hasStash(player)) {
            return restore(player) ? LeaveResult.LEFT : LeaveResult.FAILED;
        }
        if (!holdsRunState(player.level())) return LeaveResult.NOT_INSIDE;
        // In the arena without a stash (teleported in by an operator): just show them out.
        ArenaStash.stripKit(player);
        teleportToWorldSpawn(player);
        return holdsRunState(player.level()) ? LeaveResult.FAILED : LeaveResult.LEFT;
    }

    /**
     * Restores the stashed state and deletes the stash. Teleports back to the saved
     * position if the player is still in the arena; otherwise leaves them where they are.
     *
     * @return false if there was nothing to restore, or the player could not be moved out (stash kept)
     */
    public static boolean restore(ServerPlayer player) {
        ArenaStash stash = player.getExistingDataOrNull(STASH.get());
        if (stash == null) return false;

        // Arena-side items are disposable; wipe them first so none can be dropped or carried out.
        player.containerMenu.setCarried(ItemStack.EMPTY);
        player.inventoryMenu.setCarried(ItemStack.EMPTY);
        player.inventoryMenu.getCraftSlots().clearContent();
        player.getInventory().clearContent();
        player.closeContainer();

        if (holdsRunState(player.level())) {
            UUID id = player.getUUID();
            RESTORING.add(id);
            try {
                teleportToReturn(player, stash);
            } finally {
                RESTORING.remove(id);
            }
            if (holdsRunState(player.level())) {
                KillClaude.LOGGER.error("Could not move {} out of the arena; keeping their stash", player.getGameProfile().getName());
                giveKit(player);
                return false;
            }
        }

        stash.apply(player);
        player.removeData(STASH.get());
        player.fallDistance = 0;
        PENDING_HEALTH.put(player.getUUID(), stash.health());
        return true;
    }

    /** Called at the end of each server tick. */
    static void applyPendingHealth(MinecraftServer server) {
        if (PENDING_HEALTH.isEmpty()) return;
        for (Map.Entry<UUID, Float> entry : PENDING_HEALTH.entrySet()) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player != null && player.isAlive() && !hasStash(player)) {
                player.setHealth(ArenaStash.clampHealth(player, entry.getValue()));
            }
        }
        PENDING_HEALTH.clear();
    }

    /** The M1 kit: Blade in slot 1. */
    public static void giveKit(ServerPlayer player) {
        Inventory inv = player.getInventory();
        setKitSlot(player, 0, KcIds.BLADE);
        inv.selected = 0;
        player.connection.send(new ClientboundSetCarriedItemPacket(0));
        player.inventoryMenu.broadcastChanges();
    }

    /** Hotbar items in order from slot 1; ammo and passives go to the pack (PackRules), as does what doesn't fit. Selects slot 1. */
    public static void giveKit(ServerPlayer player, List<ItemStack> kit) {
        Inventory inv = player.getInventory();
        for (ItemStack stack : kit) if (!stack.isEmpty()) inv.placeItemBackInInventory(stack.copy());
        inv.selected = 0;
        player.connection.send(new ClientboundSetCarriedItemPacket(0));
        player.inventoryMenu.broadcastChanges();
    }

    private static void setKitSlot(ServerPlayer player, int slot, ResourceLocation itemId) {
        Item item = BuiltInRegistries.ITEM.getOptional(itemId).orElse(null);
        if (item == null) {
            KillClaude.LOGGER.warn("Arena kit item {} is not registered; skipping", itemId);
            return;
        }
        player.getInventory().setItem(slot, new ItemStack(item));
    }

    public static void teleportToArenaSpawn(ServerPlayer player, ServerLevel arena) {
        Vec3 spawn = ArenaLayout.playerSpawn();
        player.teleportTo(arena, spawn.x, spawn.y, spawn.z, Set.of(), ArenaLayout.SPAWN_YAW, 0.0f);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.fallDistance = 0;
        player.clearFire();
    }

    private static void teleportToReturn(ServerPlayer player, ArenaStash stash) {
        ServerLevel dest = player.server.getLevel(stash.returnDimension());
        if (dest == null || holdsRunState(dest)) {
            teleportToWorldSpawn(player);
            return;
        }
        Vec3 pos = stash.returnPos();
        player.teleportTo(dest, pos.x, pos.y, pos.z, Set.of(), stash.returnYaw(), stash.returnPitch());
    }

    private static void teleportToWorldSpawn(ServerPlayer player) {
        ServerLevel overworld = player.server.overworld();
        BlockPos spawn = overworld.getSharedSpawnPos();
        player.teleportTo(overworld, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, Set.of(), overworld.getSharedSpawnAngle(), 0.0f);
    }
}
