package com.killclaude.run;

import com.killclaude.combat.Move;
import com.killclaude.combat.weapon.MoveServer;
import com.killclaude.items.RunItems;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;

/**
 * Everything one player has in a run, as plain data: a copy that outlives the player object. Not where they are or whether
 * they are a ghost, which {@link Run} decides when they come back. Server thread only.
 */
public record RunPack(ListTag inventory, int selected, RunItems.Kept items, Set<Move> moves, float health) {
    /** Copies, and takes nothing away. */
    public static RunPack of(ServerPlayer player) {
        Set<Move> moves = EnumSet.noneOf(Move.class);
        for (Move move : Move.values()) if (MoveServer.has(player, move)) moves.add(move);
        Inventory inventory = player.getInventory();
        return new RunPack(inventory.save(new ListTag()), inventory.selected, RunItems.keep(player), moves, player.getHealth());
    }

    public RunPack paid(int tokens) {
        return new RunPack(inventory, selected, items.paid(tokens), moves, health);
    }

    /** The same with full health. */
    RunPack healed() {
        return new RunPack(inventory, selected, items, moves, 1e6f);
    }

    /** Replaces what the player has. They must be in the run's dimension already, or moves and tools don't take. */
    public void giveTo(ServerPlayer player) {
        RunItems.reset(player);
        player.getInventory().load(inventory);
        player.getInventory().selected = selected;
        player.connection.send(new ClientboundSetCarriedItemPacket(selected));
        RunItems.giveBack(player, items);
        moves.forEach(move -> MoveServer.grant(player, move));
        player.setHealth(Math.clamp(health, 1, player.getMaxHealth()));
        player.inventoryMenu.broadcastChanges();
    }
}
