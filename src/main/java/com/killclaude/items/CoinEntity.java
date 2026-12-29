package com.killclaude.items;

import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/**
 * One player's coin (docs/LOOT.md §4): an item on the ground that only they are told about, so only they see it and only they
 * can collect it ({@link Tokens#collectNear}). To every client it is a plain item. It is never saved: if its chunk goes, it pays.
 */
final class CoinEntity extends ItemEntity {
    final UUID whose;

    CoinEntity(ServerLevel level, double x, double y, double z, ItemStack stack, double dx, double dy, double dz, UUID whose) {
        super(level, x, y, z, stack, dx, dy, dz);
        this.whose = whose;
        // Collected by Tokens.collectNear, never into the inventory, and never merged with a friend's.
        setNeverPickUp();
    }

    @Override
    public boolean broadcastToPlayer(ServerPlayer player) {
        return player.getUUID().equals(whose);
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void remove(RemovalReason reason) {
        // Left behind where nobody is any more: it would be gone for good, so it reaches them from here.
        if (reason == RemovalReason.UNLOADED_TO_CHUNK && isAlive() && level() instanceof ServerLevel level
                && level.getServer().getPlayerList().getPlayer(whose) instanceof ServerPlayer player) Tokens.add(player, getItem().getCount(), "coins");
        super.remove(reason);
    }
}
